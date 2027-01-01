package dev.latency.skins.client.config;

import com.google.gson.*;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import dev.latency.skins.Skins;
import dev.latency.skins.api.MojangSkinAPI;
import dev.latency.skins.api.SkinProxyAPI;
import dev.latency.skins.api.data.SkinQueryResult;
import dev.latency.skins.client.preset.SkinPreset;
import dev.latency.skins.client.skin.ConfigSkin;
import dev.latency.skins.client.skin.Skin;
import dev.latency.skins.client.skin.UrlSkin;
import dev.latency.skins.networking.ClientSkinHandling;
import dev.latency.skins.util.NetworkingUtil;
import dev.latency.skins.util.SkinCacheRegistry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeoutException;
import net.minecraft.core.ClientAsset;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

public class SkinPresetManager {
    public static final Path PERSISTENT_SKINS_DIR = Skins.DATA_DIR.resolve("skins");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<SkinPreset> loadedPresets = new ArrayList<>();
    private static final long ACCOUNT_SKIN_CHECK_COOLDOWN_MS = 15_000L;
    private static final long UPLOAD_GRACE_MS = 90_000L;
    public static boolean LOADING_LOCK = false;
    private static Path PRESETS = Skins.DATA_DIR.resolve("presets.json");
    private static volatile SkinPreset chosenPreset = null;
    private static volatile @Nullable SkinPreset apiPreset = null;
    private static volatile @Nullable SkinPreset matchedAccountPreset = null;
    private static volatile @Nullable String accountSkinUrl = null;
    private static volatile @Nullable String accountSkinHash = null;
    private static volatile long lastAccountSkinCheckMs = 0L;
    private static volatile long lastUploadConfirmedMs = 0L;
    private static volatile boolean accountSkinCheckInFlight = false;
    private static boolean chosenPresetFromAccount = false;
    private static SkinProxyAPI SKIN_PROXY_API;
    private static final ExecutorService SKIN_WORK = Executors.newSingleThreadExecutor(Thread.ofPlatform().name("Skins Worker").daemon().factory());

    public static List<SkinPreset> getLoadedPresets() {
        return Collections.unmodifiableList(loadedPresets);
    }

    public static SkinPreset getChosenPreset() {
        if (chosenPreset == null) {
            if (!loadedPresets.isEmpty()) {
                chosenPreset = loadedPresets.get(0);
            } else {
                chosenPreset = SkinPreset.generateDefaultPreset();
                chosenPresetFromAccount = true;
                loadedPresets.add(chosenPreset);
            }
            savePresets();
        }
        return chosenPreset;
    }

    public static SkinPreset getApiPreset() {
        return apiPreset;
    }

    public static void setApiPreset(SkinPreset preset) {
        apiPreset = preset;
    }

    public static boolean isChosenPresetFromAccount() {
        return chosenPresetFromAccount;
    }

    public static boolean isUploaded(SkinPreset preset) {
        if (preset == null) return false;
        if (apiPreset != null && apiPreset.equals(preset)) return true;
        if (matchedAccountPreset != null && matchedAccountPreset.equals(preset)) return true;
        return chosenPresetFromAccount && preset.equals(chosenPreset) && !SkinsConfig.get().disableAPIUpload;
    }

    private static @Nullable String normalizeTextureUrl(@Nullable String url) {
        if (url == null || url.isBlank()) return null;
        String trimmed = url.trim().toLowerCase(Locale.ROOT);
        if (trimmed.startsWith("https://")) {
            return trimmed.substring("https://".length());
        }
        if (trimmed.startsWith("http://")) {
            return trimmed.substring("http://".length());
        }
        return trimmed;
    }

    public static void refreshAccountSkinStatus() {
        if (!NetworkingUtil.isLoggedIn() || accountSkinCheckInFlight) return;
        long now = System.currentTimeMillis();
        if (now - lastAccountSkinCheckMs < ACCOUNT_SKIN_CHECK_COOLDOWN_MS) return;

        Minecraft client = Minecraft.getInstance();
        UUID uuid = client.getUser().getProfileId();
        if (uuid == null) return;

        accountSkinCheckInFlight = true;
        lastAccountSkinCheckMs = now;
        long checkStartedAt = now;
        List<SkinPreset> snapshot = List.copyOf(loadedPresets);

        enqueue(() -> {
            try {
                String liveUrl = MojangSkinAPI.getActiveAccountSkinUrl();
                if (liveUrl == null) {
                    SkinQueryResult query = MojangSkinAPI.getPlayerSkinTexture(uuid.toString());
                    if (query.usesDefaultSkin() || query.skinURL() == null) {
                        return;
                    }
                    liveUrl = query.skinURL();
                }

                String normalizedLiveUrl = normalizeTextureUrl(liveUrl);
                String liveHash = null;
                try {
                    var resp = MojangSkinAPI.HTTP.get(liveUrl).asBytes();
                    if (resp.isSuccess() && resp.getBody() != null) {
                        liveHash = SkinCacheRegistry.getHash(resp.getBody());
                    }
                } catch (Exception e) {
                    Skins.LOGGER.warn("Failed to download current account skin for verification", e);
                }

                SkinPreset matched = null;
                for (SkinPreset preset : snapshot) {
                    Skin skin = preset.getSkin();
                    if (skin instanceof ConfigSkin configSkin && configSkin.fileExists()) {
                        try {
                            String cachedUrl = SkinCacheRegistry.getCachedUploadedSkin(configSkin.getFile().toFile());
                            if (normalizedLiveUrl != null && normalizedLiveUrl.equals(normalizeTextureUrl(cachedUrl))) {
                                matched = preset;
                                break;
                            }
                            if (liveHash != null && liveHash.equals(SkinCacheRegistry.getFileHash(configSkin.getFile().toFile()))) {
                                SkinCacheRegistry.saveUploadedSkin(configSkin.getFile().toFile(), liveUrl);
                                matched = preset;
                                break;
                            }
                        } catch (Exception ignored) {
                        }
                    } else if (skin instanceof UrlSkin urlSkin) {
                        if (normalizedLiveUrl != null && normalizedLiveUrl.equals(normalizeTextureUrl(urlSkin.getUrl()))) {
                            matched = preset;
                            break;
                        }
                    }
                }

                String resolvedUrl = liveUrl;
                String resolvedHash = liveHash;
                SkinPreset resolved = matched;
                client.execute(() -> {
                    if (lastUploadConfirmedMs > checkStartedAt) {
                        return;
                    }
                    accountSkinUrl = resolvedUrl;
                    accountSkinHash = resolvedHash;
                    matchedAccountPreset = resolved;
                    boolean graceActive = System.currentTimeMillis() - lastUploadConfirmedMs < UPLOAD_GRACE_MS;
                    if (resolved != null) {
                        if (apiPreset != resolved) {
                            apiPreset = resolved;
                            savePresets();
                        }
                    } else if (!graceActive && apiPreset != null) {
                        apiPreset = null;
                        savePresets();
                    }
                });
            } finally {
                accountSkinCheckInFlight = false;
            }
        });
    }

    /**
     * Gets a preset by its keybind ID.
     *
     * @param keybindId The keybind ID to look for
     * @return Optional containing the preset if found, empty otherwise
     */
    public static Optional<SkinPreset> getPresetByKeybindId(int keybindId) {
        if (keybindId < 0) return Optional.empty();

        return loadedPresets.stream()
                .filter(preset -> preset.getKeybindId() == keybindId)
                .findFirst();
    }

    /**
     * Apply a skin preset by keybind ID. Used when hotkeys are pressed.
     *
     * @param keybindId The keybind ID of the preset to apply
     * @return true if a preset was found and applied, false otherwise
     */
    public static boolean applyPresetByKeybindId(int keybindId) {
        Optional<SkinPreset> preset = getPresetByKeybindId(keybindId);
        if (preset.isPresent()) {
            setChosenPreset(preset.get(), true);
            return true;
        }
        return false;
    }

    public static void swapPresets(int index1, int index2) {
        if (index1 < 0 || index2 < 0 || index1 >= loadedPresets.size() || index2 >= loadedPresets.size()) {
            return;
        }
        Collections.swap(loadedPresets, index1, index2);
        savePresets();
    }

    public static void setChosenPreset(SkinPreset preset, boolean ignoreMatch) {
        boolean needsUpload = !isUploaded(preset) && !SkinsConfig.get().disableAPIUpload && NetworkingUtil.isLoggedIn();
        if (chosenPreset == preset && !ignoreMatch && !needsUpload) return;
        boolean sameAccountPreset = chosenPreset == preset && chosenPresetFromAccount;
        chosenPreset = preset;
        if (!sameAccountPreset) {
            chosenPresetFromAccount = false;
        }
        savePresets();
        apply();
    }

    public static void savePresets() {
        JsonObject presetFile = new JsonObject();
        presetFile.addProperty("chosenPreset", loadedPresets.indexOf(chosenPreset));
        presetFile.addProperty("apiPreset", apiPreset == null ? -1 : loadedPresets.indexOf(apiPreset));
        presetFile.addProperty("chosenPresetFromAccount", chosenPresetFromAccount);

        JsonArray array = new JsonArray();
        for (SkinPreset loadedPreset : loadedPresets) {
            DataResult<JsonElement> dataResult = SkinPreset.CODEC.encodeStart(JsonOps.INSTANCE, loadedPreset);
            array.add(dataResult.result().orElseThrow(() -> new RuntimeException("Failed to encode skin preset.")));
        }
        presetFile.add("loadedPresets", array);

        String jsonString = GSON.toJson(presetFile);
        try {
            Files.writeString(PRESETS, jsonString, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean hasLoadedPresets() {
        return chosenPreset != null;
    }

    public static Path getAccountPresetsPath(String username) {
        return Skins.DATA_DIR.resolve("presets-" + username + ".json");
    }

    public static Path getGlobalPresetsPath() {
        return Skins.DATA_DIR.resolve("presets.json");
    }

    public static void loadPresets() {
        if (LOADING_LOCK) return;
        LOADING_LOCK = true;

        SKIN_PROXY_API = new SkinProxyAPI(SkinsConfig.get().mineskinProxyDomain);

        if (SkinsConfig.get().enableMultiAccountSupport) {
            var username = Minecraft.getInstance().getGameProfile().name();
            PRESETS = getAccountPresetsPath(username);
        } else {
            PRESETS = getGlobalPresetsPath();
        }

        if (!Files.exists(PRESETS)) {
            if (chosenPreset == null) {
                chosenPreset = SkinPreset.generateDefaultPreset();
                chosenPresetFromAccount = true;
                apiPreset = chosenPreset;
                loadedPresets.add(chosenPreset);
            }
            savePresets();
            LOADING_LOCK = false;
            return;
        }

        loadedPresets.clear();
        chosenPreset = null;

        try {
            String jsonString = Files.readString(PRESETS);
            JsonObject presetFile = GSON.fromJson(jsonString, JsonObject.class);
            int chosenPresetIndex = presetFile.get("chosenPreset").getAsInt();
            int apiPresetIndex = presetFile.has("apiPreset") ? presetFile.get("apiPreset").getAsInt() : -1;
            chosenPresetFromAccount = presetFile.has("chosenPresetFromAccount") && presetFile.get("chosenPresetFromAccount").getAsBoolean();

            JsonArray array = presetFile.get("loadedPresets").getAsJsonArray();
            for (JsonElement jsonElement : array) {
                DataResult<Pair<SkinPreset, JsonElement>> dataResult = SkinPreset.CODEC.decode(JsonOps.INSTANCE, jsonElement);
                Pair<SkinPreset, JsonElement> pair = dataResult.result().orElseThrow(() -> new RuntimeException("Failed to decode skin preset."));
                SkinPreset preset = pair.getFirst();
                loadedPresets.add(preset);
            }

            // Validate keybind IDs for uniqueness
            validateAndFixKeybindIds();

            if (loadedPresets.isEmpty()) {
                chosenPreset = SkinPreset.generateDefaultPreset();
                chosenPresetFromAccount = true;
                apiPreset = chosenPreset;
                loadedPresets.add(chosenPreset);
                savePresets();
            } else {
                chosenPreset = (chosenPresetIndex >= 0 && chosenPresetIndex < loadedPresets.size())
                        ? loadedPresets.get(chosenPresetIndex)
                        : loadedPresets.getFirst();
                apiPreset = (apiPresetIndex >= 0 && apiPresetIndex < loadedPresets.size())
                        ? loadedPresets.get(apiPresetIndex)
                        : null;
            }
            matchedAccountPreset = null;
        } catch (Exception e) {
            Skins.LOGGER.error("Failed to load presets, resetting!");
            if (chosenPreset == null) {
                chosenPreset = SkinPreset.generateDefaultPreset();
                chosenPresetFromAccount = true;
                apiPreset = chosenPreset;
                loadedPresets.add(chosenPreset);
            }
            savePresets();
        } finally {
            LOADING_LOCK = false;
        }
        refreshAccountSkinStatus();
    }

    /**
     * Validates that all keybind IDs are unique (except for -1 which means "no keybind")
     * and fixes any duplicates by resetting them to -1.
     */
    private static void validateAndFixKeybindIds() {
        // Skip validation if there are no presets
        if (loadedPresets.isEmpty()) return;

        // Track used keybind IDs
        List<Integer> usedKeybindIds = new ArrayList<>();
        boolean hasChanges = false;

        for (SkinPreset preset : loadedPresets) {
            int keybindId = preset.getKeybindId();

            // Skip -1 (no keybind) values
            if (keybindId == -1) continue;

            // If this keybind ID is already used, reset it to -1
            if (usedKeybindIds.contains(keybindId)) {
                Skins.LOGGER.warn("Duplicate keybind ID detected: " + keybindId + ". Resetting to -1 for preset: " + preset.getName());
                preset.setKeybindId(-1);
                hasChanges = true;
            } else {
                usedKeybindIds.add(keybindId);
            }
        }

        // Save changes if any duplicates were fixed
        if (hasChanges) {
            savePresets();
        }
    }

    public static void setup() {
        try {
            if (!Files.exists(PERSISTENT_SKINS_DIR)) Files.createDirectories(PERSISTENT_SKINS_DIR);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void addPreset(SkinPreset preset) {
        loadedPresets.add(preset);
        savePresets();
    }

    public static void deletePreset(SkinPreset skinPreset) {
        loadedPresets.remove(skinPreset);
        if (apiPreset == skinPreset) {
            apiPreset = null;
        }
        if (matchedAccountPreset == skinPreset) {
            matchedAccountPreset = null;
        }
        if (chosenPreset == skinPreset) {
            if (!loadedPresets.isEmpty()) {
                chosenPreset = loadedPresets.getFirst();
            } else {
                chosenPreset = null;
            }
            chosenPresetFromAccount = false;
        }
        savePresets();
    }

    public static void enqueue(Runnable task) {
        SKIN_WORK.execute(() -> {
            try {
                task.run();
            } catch (Exception e) {
                Skins.LOGGER.error("Skin task failed.", e);
            }
        });
    }

    public static void saveSkinToConfig(SkinPreset preset) {
        Skin skin = preset.getSkin();
        if (skin instanceof ConfigSkin) return;

        Minecraft client = Minecraft.getInstance();
        enqueue(() -> {
            ConfigSkin configSkin;
            try {
                configSkin = skin.saveToConfig();
            } catch (Exception e) {
                return;
            }

            client.execute(() -> {
                if (preset.getSkin() != skin) return;
                preset.setSkin(configSkin);
                savePresets();
            });
        });
    }

    public static void apply() {
        Minecraft client = Minecraft.getInstance();
        SkinPreset preset = getChosenPreset();

        if (chosenPresetFromAccount) {
            Skins.LOGGER.info("Skipping skin preset application as the chosen preset was generated from the account's current skin.");
            return;
        }

        if (SkinsConfig.get().disableAPIUpload) {
            Skins.LOGGER.info("Skipping skin preset application due to user preference.");
            return;
        }

        if (!NetworkingUtil.isLoggedIn()) {
            Skins.LOGGER.warn("Skipping skin preset application due to offline mode being active.");
            return;
        }

        ClientSkinHandling.onSkinChanged();
        SkinProxyAPI api = SKIN_PROXY_API;
        savePresets();
        enqueue(() -> upload(client, preset, api));
    }

    private static void upload(Minecraft client, SkinPreset preset, SkinProxyAPI api) {
        if (preset != chosenPreset) return;

        Skin skin = preset.getSkin();
        ConfigSkin configSkin;
        try {
            configSkin = skin.saveToConfig();
        } catch (Exception e) {
            Skins.LOGGER.info("Skipping skin preset application due to skin not being fully loaded. If this is first startup, please ignore this message.");
            return;
        }

        boolean successful = configSkin.fileExists()
                ? MojangSkinAPI.setSkinTexture(configSkin.getFile().toFile(), configSkin.getModel())
                : (skin instanceof UrlSkin urlSkin && MojangSkinAPI.setSkinTexture(urlSkin.getUrl(), urlSkin.getModel()));
        if (!successful) return;

        String uploadedUrl = skin instanceof UrlSkin urlSkin ? urlSkin.getUrl() : null;
        String uploadedHash = null;
        try {
            if (uploadedUrl == null) {
                uploadedUrl = SkinCacheRegistry.getCachedUploadedSkin(configSkin.getFile().toFile());
            }
            uploadedHash = SkinCacheRegistry.getFileHash(configSkin.getFile().toFile());
        } catch (Exception ignored) {
        }

        String finalUrl = uploadedUrl;
        String finalHash = uploadedHash;
        lastUploadConfirmedMs = System.currentTimeMillis();
        client.execute(() -> {
            setApiPreset(preset);
            matchedAccountPreset = preset;
            accountSkinUrl = finalUrl;
            accountSkinHash = finalHash;
            savePresets();
        });

        try {
            String cachedURL = SkinCacheRegistry.getCachedUploadedSkin(configSkin.getFile().toFile());
            SkinQueryResult result = cachedURL != null
                    ? api.uploadUrlSkin(cachedURL, skin.getModel())
                    : api.uploadFileSkin(configSkin.getFile(), skin.getModel());

            if (result == null) {
                throw new Exception("Failed to upload skin to MineSkin proxy.");
            }

            client.execute(() -> {
                if (client.level != null && ClientSkinHandling.isInstalledOnServer()) {
                    ClientAsset.DownloadedTexture cape = configSkin.getSkinTextures().cape() instanceof ClientAsset.DownloadedTexture downloaded ? downloaded : null;
                    ClientSkinHandling.sendRefresh(result, Optional.ofNullable(cape));
                }
            });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (TimeoutException e) {
            Skins.LOGGER.warn("Timed out waiting for the MineSkin proxy.");
        } catch (Exception e) {
            Skins.LOGGER.error("Failed to apply skin preset due to {}", e.toString());
        }
    }
}