package dev.latency.skins.client.skin;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.latency.skins.Skins;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import dev.latency.skins.api.MojangSkinAPI;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

public class UrlSkin extends FileBackedSkin {
    public static final Int2ObjectMap<String> MODEL_CACHE = new Int2ObjectOpenHashMap<>();

    public static final Identifier SERIALIZATION_ID = Skins.id("url");

    public static final MapCodec<UrlSkin> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("url").forGetter(skin -> skin.url),
            Codec.STRING.optionalFieldOf("model").forGetter(skin -> Optional.ofNullable(skin.model))
    ).apply(instance, UrlSkin::new));

    protected String url;
    protected String model;

    public UrlSkin(String url, String model) {
        this.url = url;
        this.model = model;
    }

    private UrlSkin(String url, Optional<String> model) {
        this.url = url;
        this.model = model.orElse(null);
    }

    protected UrlSkin(@Nullable String model) {
        this.model = model;
    }

    @Override
    public String getModel() {
        if (model == null) {
            tryLoadModelFromCache();
        }

        return model == null ? "classic" : model;
    }

    @Override
    public void setModel(String value) {
        this.model = value;
    }

    @Override
    public Identifier getSerializationId() {
        return SERIALIZATION_ID;
    }

    @Override
    protected Object getTextureUniqueness() {
        return url;
    }

    @Override
    public ConfigSkin saveToConfig() {
        try {
            if (model == null) {
                throw new RuntimeException("Model is not loaded yet");
            }

            var textureName = String.valueOf(getTextureUniqueness().hashCode() & Integer.MAX_VALUE);
            var configSkin = new ConfigSkin(textureName, getModel());

            download(configSkin.getFile());

            return configSkin;
        } catch (Exception e) {
            throw new RuntimeException("Failed to save skin to config", e);
        }
    }

    private void download(Path target) throws IOException {
        var response = MojangSkinAPI.HTTP.get(this.url).asBytes();
        if (!response.isSuccess()) {
            throw new IOException("HTTP " + response.getStatus() + " from " + this.url);
        }

        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(target, response.getBody());
    }

    @Override
    protected @Nullable NativeImage loadImage() {
        try {
            Path cacheFolder = Skins.DATA_DIR.resolve("skins/downloaded");
            if (!cacheFolder.toFile().exists()) {
                Files.createDirectories(cacheFolder);
            }

            download(getFile());

            return super.loadImage();
        } catch (Exception e) {
            Skins.LOGGER.warn("Failed to load skin from URL: {}", url, e);
            return null;
        }
    }

    @Override
    protected Path getFile() {
        return Skins.DATA_DIR.resolve("skins/downloaded").resolve((getTextureUniqueness().hashCode() & Integer.MAX_VALUE) + ".png");
    }

    public String getUrl() {
        return url;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        UrlSkin urlSkin = (UrlSkin) o;

        if (!Objects.equals(url, urlSkin.url)) return false;
        return Objects.equals(model, urlSkin.model);
    }

    @Override
    public int hashCode() {
        int result = url != null ? url.hashCode() : 0;
        result = 31 * result + (model != null ? model.hashCode() : 0);
        return result;
    }

    protected void cacheModel() {
        Object uniqueness = getTextureUniqueness();
        if (uniqueness == null) return;
        synchronized (MODEL_CACHE) {
            MODEL_CACHE.put(uniqueness.hashCode(), getModel());
        }
    }

    protected void tryLoadModelFromCache() {
        Object uniqueness = getTextureUniqueness();
        if (uniqueness == null) return;
        String cached;
        synchronized (MODEL_CACHE) {
            cached = MODEL_CACHE.get(uniqueness.hashCode());
        }
        if (cached != null) {
            setModel(cached);
        }
    }
}
