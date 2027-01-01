package dev.latency.skins.util;

import com.google.common.hash.Hashing;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.latency.skins.Skins;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class SkinCacheRegistry {
    private static final Path CACHE_FILE = Skins.DATA_DIR.resolve("skin-caches.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final HashMap<String, Path> DOWNLOADED_SKIN_CACHES = new HashMap<>();
    private static final HashMap<String, String> UPLOADED_SKIN_CACHES = new HashMap<>();

    private static synchronized void saveCache() {
        try {
            JsonObject object = new JsonObject();
            JsonObject uploaded = new JsonObject();
            JsonObject downloaded = new JsonObject();

            for (Map.Entry<String, Path> entry : DOWNLOADED_SKIN_CACHES.entrySet()) {
                downloaded.addProperty(entry.getKey(), entry.getValue().toString());
            }

            for (Map.Entry<String, String> entry : UPLOADED_SKIN_CACHES.entrySet()) {
                uploaded.addProperty(entry.getKey(), entry.getValue());
            }

            object.add("uploaded", uploaded);
            object.add("downloaded", downloaded);

            String jsonString = GSON.toJson(object);
            Files.writeString(CACHE_FILE, jsonString);
        } catch (Exception e) {
            throw new RuntimeException("Failed to save SkinCacheRegistry to file.", e);
        }
    }


    public static void initialize() {
        try {
            if (!CACHE_FILE.toFile().exists()) saveCache();

            String jsonString = java.nio.file.Files.readString(CACHE_FILE);
            JsonObject jsonObject = GSON.fromJson(jsonString, JsonObject.class);
            if (jsonObject == null || !jsonObject.has("uploaded") || !jsonObject.has("downloaded")) {
                Skins.LOGGER.warn("Skin cache file was invalid, recreating.");
                DOWNLOADED_SKIN_CACHES.clear();
                UPLOADED_SKIN_CACHES.clear();
                saveCache();
                return;
            }

            JsonObject uploadedCaches = jsonObject.getAsJsonObject("uploaded");
            JsonObject downloadedCaches = jsonObject.getAsJsonObject("downloaded");

            for (Map.Entry<String, JsonElement> entry : uploadedCaches.entrySet()) {
                String hash = entry.getKey();
                String url = entry.getValue().getAsString();
                UPLOADED_SKIN_CACHES.put(hash, url);
            }

            for (Map.Entry<String, JsonElement> entry : downloadedCaches.entrySet()) {
                String hash = entry.getKey();
                Path path = Path.of(entry.getValue().getAsString());
                DOWNLOADED_SKIN_CACHES.put(hash, path);
            }

            validateCaches();
        } catch (Exception e) {
            Skins.LOGGER.warn("Failed to initialize SkinCacheRegistry, resetting cache", e);
            DOWNLOADED_SKIN_CACHES.clear();
            UPLOADED_SKIN_CACHES.clear();
            saveCache();
        }
    }

    public static synchronized @Nullable String getCachedUploadedSkin(File skinTexture) throws IOException {
        String hash = getFileHash(skinTexture);
        return UPLOADED_SKIN_CACHES.get(hash);
    }

    public static synchronized void saveUploadedSkin(File skinTexture, String url) throws IOException {
        String hash = getFileHash(skinTexture);
        UPLOADED_SKIN_CACHES.put(hash, url);
        saveCache();
    }

    public static String getFileHash(File skinTexture) throws IOException {
        return getHash(Files.readAllBytes(skinTexture.toPath()));
    }

    public static String getHash(byte[] skinTexture) {
        return Hashing.sha256().hashBytes(skinTexture).toString();
    }

    /**
     * Remove any invalid cache entries.
     */
    public static synchronized void validateCaches() {
        ArrayList<String> hashesToInvalidate = new ArrayList<>();

        for (Map.Entry<String, Path> entry : DOWNLOADED_SKIN_CACHES.entrySet()) {
            String hash = entry.getKey();
            Path path = entry.getValue();
            if (!path.toFile().exists()) hashesToInvalidate.add(hash);
        }

        if (!hashesToInvalidate.isEmpty()) {
            hashesToInvalidate.forEach(DOWNLOADED_SKIN_CACHES::remove);
            saveCache();
        }
    }
}
