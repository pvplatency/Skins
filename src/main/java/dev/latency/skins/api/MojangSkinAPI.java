package dev.latency.skins.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.authlib.minecraft.UserApiService;
import dev.latency.skins.Skins;
import dev.latency.skins.api.data.SkinQueryResult;
import dev.latency.skins.mixin.accessor.MinecraftClientAccessor;
import dev.latency.skins.mixin.accessor.MinecraftClientAuthAccessor;
import dev.latency.skins.mixin.accessor.YggdrasilUserApiServiceAccessor;
import dev.latency.skins.util.NetworkingUtil;
import dev.latency.skins.util.SkinCacheRegistry;
import kong.unirest.HttpResponse;
import kong.unirest.Config;
import kong.unirest.UnirestInstance;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

public class MojangSkinAPI {
    public static final UnirestInstance HTTP = new UnirestInstance(new Config().connectTimeout(10_000).socketTimeout(20_000));
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static String normalizeVariant(String model) {
        if (model == null) return "classic";
        return model.equalsIgnoreCase("slim") ? "slim" : "classic";
    }

    private static String normalizeSkinUrl(String skinURL) {
        if (skinURL != null && skinURL.startsWith("http://textures.minecraft.net/")) {
            return "https://" + skinURL.substring("http://".length());
        }
        return skinURL;
    }

    /**
     * Set the player's skin texture from a URL.
     *
     * @param skinURL The URL of the skin texture.
     * @param model   The skin model type.
     */
    public static boolean setSkinTexture(String skinURL, String model) {
        UserApiService service = ((MinecraftClientAccessor) Minecraft.getInstance()).getUserApiService();
        String variant = normalizeVariant(model);
        String requestUrl = normalizeSkinUrl(skinURL);

        if (service instanceof YggdrasilUserApiServiceAccessor apiService) {
            try {
                com.mojang.authlib.minecraft.client.MinecraftClient client = apiService.getMinecraftClient();
                String token = ((MinecraftClientAuthAccessor) client).getAccessToken();

                JsonObject obj = new JsonObject();
                obj.addProperty("variant", variant);
                obj.addProperty("url", requestUrl);
                HttpResponse<String> response = HTTP.post("https://api.minecraftservices.com/minecraft/profile/skins")
                        .body(GSON.toJson(obj))
                        .contentType("application/json")
                        .header("Authorization", "Bearer " + token).asString();

                if (!response.isSuccess()) {
                    Skins.LOGGER.error("Could not set player skin to {} - Mojang API responded with {}: {}", requestUrl, response.getStatus(), response.getBody());
                    return false;
                }

                Skins.LOGGER.info("Set player skin: {}", requestUrl);
            } catch (Exception e) {
                Skins.LOGGER.error("Cannot connect to Mojang API.", e);
                return false;
            }
        } else {
            Skins.LOGGER.error("Cannot connect to Mojang API - offline mode is active.");
            return false;
        }

        return true;
    }

    public static @Nullable String getActiveAccountSkinUrl() {
        UserApiService service = ((MinecraftClientAccessor) Minecraft.getInstance()).getUserApiService();
        if (!(service instanceof YggdrasilUserApiServiceAccessor apiService)) {
            return null;
        }
        try {
            com.mojang.authlib.minecraft.client.MinecraftClient client = apiService.getMinecraftClient();
            String token = ((MinecraftClientAuthAccessor) client).getAccessToken();
            HttpResponse<String> response = HTTP.get("https://api.minecraftservices.com/minecraft/profile")
                    .header("Authorization", "Bearer " + token)
                    .asString();
            String body = response.getBody();
            if (!response.isSuccess() || body == null || body.isBlank()) {
                return null;
            }
            JsonObject obj = GSON.fromJson(body, JsonObject.class);
            if (obj == null || !obj.has("skins") || !obj.get("skins").isJsonArray()) {
                return null;
            }
            for (JsonElement elem : obj.get("skins").getAsJsonArray()) {
                if (!elem.isJsonObject()) continue;
                JsonObject skin = elem.getAsJsonObject();
                if (skin.has("state") && "ACTIVE".equalsIgnoreCase(skin.get("state").getAsString()) && skin.has("url")) {
                    return skin.get("url").getAsString();
                }
            }
            return null;
        } catch (Exception e) {
            Skins.LOGGER.warn("Could not fetch active Mojang profile skin: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Get the player's skin texture.
     *
     * @param uuid
     * @return Is a default skin? Skin URL, Model Type
     */
    public static SkinQueryResult getPlayerSkinTexture(String uuid) {
        try {
            HttpResponse<String> httpResponse = HTTP.get("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid + "?unsigned=false")
                    .asString();
            String jsonResponse = httpResponse.getBody();

            if (!httpResponse.isSuccess() || jsonResponse == null || jsonResponse.isBlank()) {
                throw new IOException("Invalid response from Mojang API: " + httpResponse.getStatus());
            }

            JsonObject object = GSON.fromJson(jsonResponse, JsonObject.class);
            if (object == null || !object.has("properties") || !object.get("properties").isJsonArray()) {
                return SkinQueryResult.EMPTY_RESULT;
            }
            JsonObject textureJSON = new JsonObject();
            textureJSON.addProperty("invalid", true);

            @Nullable String textureSignature = null;
            @Nullable String textureValue = null;

            for (JsonElement properties : object.get("properties").getAsJsonArray()) {
                if (properties.getAsJsonObject().get("name").getAsString().equals("textures")) {
                    try {
                        textureSignature = properties.getAsJsonObject().get("signature").getAsString();
                        textureValue = properties.getAsJsonObject().get("value").getAsString();

                        if (textureValue != null) {
                            String jsonContent = new String(Base64.getDecoder().decode(textureValue), StandardCharsets.UTF_8);
                            textureJSON = GSON.fromJson(jsonContent, JsonObject.class);
                        } else {
                            Skins.LOGGER.warn("Received null texture value from Mojang API");
                        }
                    } catch (Exception e) {
                        Skins.LOGGER.error("Failed to decode texture data", e);
                    }
                    break;
                }
            }

            if (textureJSON.has("invalid")) {
                return SkinQueryResult.EMPTY_RESULT;
            }

            if (!textureJSON
                    .get("textures").getAsJsonObject()
                    .has("SKIN")
            ) {
                return SkinQueryResult.EMPTY_RESULT;
            }

            var skin = textureJSON
                    .get("textures").getAsJsonObject()
                    .get("SKIN").getAsJsonObject();

            if (skin.get("url").getAsString().equals("Steve?") || skin.get("url").getAsString().equals("Alex?")) {
                return SkinQueryResult.EMPTY_RESULT;
            }

            String skinURL = skin.get("url").getAsString();
            String modelType = "classic";

            try {
                modelType = skin
                        .get("metadata").getAsJsonObject()
                        .get("model").getAsString();
            } catch (Exception ignored) {
            }

            String capeURL = null;

            try {
                var cape = textureJSON
                        .get("textures").getAsJsonObject().get("CAPE").getAsJsonObject();
                capeURL = cape.get("url").getAsString();
            } catch (Exception ignored) {
            }

            return new SkinQueryResult(false, skinURL, modelType, textureSignature, textureValue, capeURL);
        } catch (Exception e) {
            Skins.LOGGER.error("Could not get player skin texture - {}", e.getMessage());
            return SkinQueryResult.EMPTY_RESULT;
        }
    }

    /**
     * Get the player's uuid using their username.
     *
     * @param username
     * @return An Optional containing the UUID of the provided username, or an empty Optional if the username is invalid.
     */
    public static Optional<UUID> getUUIDFromUsername(String username) {
        try {
            HttpResponse<String> httpResponse = HTTP.get("https://api.mojang.com/users/profiles/minecraft/" + username)
                    .asString();
            String jsonResponse = httpResponse.getBody();
            if (!httpResponse.isSuccess() || jsonResponse == null || jsonResponse.isBlank()) {
                return Optional.empty();
            }

            JsonObject object = GSON.fromJson(jsonResponse, JsonObject.class);
            if (object == null) {
                return Optional.empty();
            }

            if (object.has("error")) {
                throw new RuntimeException(object.get("errorMessage").getAsString());
            }
            if (!object.has("id")) {
                return Optional.empty();
            }

            var idString = object.get("id").getAsString();

            return Optional.of(UUID.fromString(idString.replaceFirst(
                    "(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)", "$1-$2-$3-$4-$5"
            )));
        } catch (Exception e) {
            Skins.LOGGER.error("Could not get UUID from username {} due to {}", username, e.toString());
            return Optional.empty();
        }
    }

    /**
     * Set a skin texture from a file via multipart upload, caching the resulting Mojang texture URL.
     *
     * @param skinFile The file to upload.
     * @param model    The type of skin model.
     */
    public static boolean setSkinTexture(File skinFile, String model) {
        UserApiService service = ((MinecraftClientAccessor) Minecraft.getInstance()).getUserApiService();
        String variant = normalizeVariant(model);

        if (NetworkingUtil.isLoggedIn()) {
            try {
                com.mojang.authlib.minecraft.client.MinecraftClient client = ((YggdrasilUserApiServiceAccessor) service).getMinecraftClient();
                String token = ((MinecraftClientAuthAccessor) client).getAccessToken();

                HttpResponse<String> response = HTTP.post("https://api.minecraftservices.com/minecraft/profile/skins")
                        .header("Authorization", "Bearer " + token)
                        .field("variant", variant)
                        .field("file", skinFile)
                        .asString();

                if (!response.isSuccess()) {
                    Skins.LOGGER.error("Could not upload skin file {} - Mojang API responded with {}: {}", skinFile, response.getStatus(), response.getBody());
                    return false;
                }

                JsonObject responseObject = GSON.fromJson(response.getBody(), JsonObject.class);

                String skinURL = responseObject
                        .get("skins").getAsJsonArray()
                        .get(0).getAsJsonObject()
                        .get("url").getAsString();

                SkinCacheRegistry.saveUploadedSkin(skinFile, skinURL);

				Skins.LOGGER.info("Uploaded texture: {}", skinURL);
                Skins.LOGGER.info("Set player skin: " + skinURL);
                return true;
            } catch (Exception e) {
                Skins.LOGGER.error("Could not set skin texture due to {}", e.toString());
                return false;
            }
        } else {
            Skins.LOGGER.error("Cannot connect to Mojang API.");
            return false;
        }
    }
}
