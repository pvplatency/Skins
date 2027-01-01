package dev.latency.skins.client.skin;

import com.mojang.blaze3d.platform.NativeImage;
import dev.latency.skins.Skins;
import dev.latency.skins.util.SkinTextureSafetyUtil;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public abstract class FileBackedSkin extends BackedSkin {
    private long lastModifiedTime = -1;

    @Override
    protected Object getTextureUniqueness() {
        try {
            // Check if the file exists and get its last modified time
            if (Files.exists(getFile())) {
                lastModifiedTime = Files.getLastModifiedTime(getFile()).toMillis();
            }
            // Return a combination of file path and last modified time
            return getFile().toString() + "_" + lastModifiedTime;
        } catch (IOException e) {
            Skins.LOGGER.warn("Failed to get last modified time for file: " + getFile(), e);
            // Fall back to just the file path if we can't get the modified time
            return getFile();
        }
    }

    @Override
    protected @Nullable NativeImage loadImage() {
        try (var inputStream = Files.newInputStream(getFile())) {
            //? if >=26.3 {
            var image = SkinTextureSafetyUtil.processTexture(NativeImage.read(inputStream));
            //?} else {
            /*var image = SkinTextureSafetyUtil.processTexture(NativeImage.read(NativeImage.Format.RGBA, inputStream));
            *///?}

            if (image == null) throw new RuntimeException("Texture is null!");

            return image;
        } catch (Exception e) {
            Skins.LOGGER.warn("Failed to load skin from file: " + getFile(), e);
            return null;
        }
    }

    public void delete() {
        if (fileExists()) {
            try {
                Files.delete(getFile());
                setTexture(null);
            } catch (Exception e) {
                Skins.LOGGER.warn("Failed to delete skin file: {}", getFile(), e);
            }
        }
    }

    public boolean fileExists() {
        return Files.isReadable(getFile());
    }

    protected abstract Path getFile();

    @Override
    public ConfigSkin saveToConfig() {
        try {
            var textureName = String.valueOf(getTextureUniqueness().hashCode() & Integer.MAX_VALUE);
            var configSkin = new ConfigSkin(textureName, getModel());
            Path parent = configSkin.getFile().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            Files.copy(getFile(), configSkin.getFile(), StandardCopyOption.REPLACE_EXISTING);

            return configSkin;
        } catch (Exception e) {
            throw new RuntimeException("Failed to save skin to config", e);
        }
    }
}
