package dev.latency.skins;

import com.mojang.authlib.GameProfile;
import dev.latency.skins.api.MojangSkinAPI;
import dev.latency.skins.compat.api.CompatLoader;
import dev.latency.skins.networking.*;
import dev.latency.skins.util.SkinCacheRegistry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import dev.latency.skins.gametest.SkinsGameTests;
import dev.latency.skins.gametest.fabric.FabricGameTestRegistration;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class Skins implements ModInitializer {
    public static final String MOD_ID = "skins";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final Path DATA_DIR = FabricLoader.getInstance().getConfigDir().resolve("skins");
    public static final AttachmentType<ClientAsset.DownloadedTexture> CAPE_ATTACHMENT = AttachmentRegistry.create(Skins.id("cape"), builder ->
            builder.syncWith(StreamCodec.ofMember(
                    (value, buf) -> {
                            buf.writeIdentifier(value.texturePath());
                            buf.writeUtf(value.url());
                    },
                    buf -> new ClientAsset.DownloadedTexture(buf.readIdentifier(), buf.readUtf())
            ), AttachmentSyncPredicate.all()));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(
                SkinRefreshPayload.PACKET_ID,
                SkinRefreshPayload.PACKET_CODEC
        );
        PayloadTypeRegistry.serverboundPlay().register(
                SetCapePayload.PACKET_ID,
                SetCapePayload.PACKET_CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                HandshakePayload.PACKET_ID,
                HandshakePayload.PACKET_CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                RefreshPlayerListEntryPayload.PACKET_ID,
                RefreshPlayerListEntryPayload.PACKET_CODEC
        );
        if (SkinsGameTests.enabled()) {
            FabricGameTestRegistration.register();
        }

        ensureDataDir();
        SkinCacheRegistry.initialize();
        ServerSkinHandling.init();
        CompatLoader.init();

        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            MixinStatics.INITIAL_SKIN_TEXTURES = CompletableFuture.supplyAsync(this::getInitialSkinTextures);
        }
    }

    private CompletableFuture<Optional<PlayerSkin>> getInitialSkinTextures() {
        while (Minecraft.getInstance() == null) {
            Thread.onSpinWait();
        }
        while (Minecraft.getInstance().getSkinManager() == null) {
            Thread.onSpinWait();
        }

        Minecraft client = Minecraft.getInstance();

        return client.getSkinManager().get(client.getGameProfile());
    }

    private void ensureDataDir() {
        if (!DATA_DIR.toFile().exists()) {
            try {
                Files.createDirectories(DATA_DIR);
            } catch (IOException e) {
                throw new RuntimeException("Failed to create " + DATA_DIR, e);
            }
        }
    }
}
