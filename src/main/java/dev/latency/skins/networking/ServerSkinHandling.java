package dev.latency.skins.networking;

import com.google.common.collect.HashMultimap;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import dev.latency.skins.Platform;
import dev.latency.skins.Skins;
import dev.latency.skins.mixin.accessor.GameProfileAccessor;
import dev.latency.skins.util.SkinsPlayer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class ServerSkinHandling {

    private static void handleSkinRefresh(MinecraftServer server, ServerPlayer player, Property skinData) {
        Skins.LOGGER.info("Received skin refresh packet from: " + player.getName().getString());

        server.execute(() -> {
            var properties = HashMultimap.create(player.getGameProfile().properties());
            try {
                properties.removeAll("textures");
            } catch (Exception ignored) {
            }

            try {
                properties.put("textures", skinData);
            } catch (Error e) {
                Skins.LOGGER.error("Failed to refresh GameProfile for " + player.getName() + "\n" + e.getMessage());
            }

            var access = (GameProfileAccessor) (Object) player.getGameProfile();
            access.setProperties(new PropertyMap(properties));

            SkinsPlayer skinsPlayer = (SkinsPlayer) player;
            skinsPlayer.skins$refreshSkin();
        });
    }

    /**
     * Attempt to refresh the player list entry for a player.
     *
     * @param player   The player to refresh the entry for.
     * @param entityID The entity ID of the player.
     * @return Whether the refresh was successful.
     */
    public static boolean attemptPlayerListEntryRefresh(ServerPlayer player, int entityID) {
        if (Platform.canSend(player, RefreshPlayerListEntryPayload.PACKET_ID)) {
            Platform.send(player, new RefreshPlayerListEntryPayload(entityID));
            return true;
        }
        return false;
    }

    public static void init() {
        // Send handshake packet to client.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            handleHandshakePacket(handler.getPlayer());
        });

        ServerPlayNetworking.registerGlobalReceiver(SkinRefreshPayload.PACKET_ID, (payload, context) -> handleSkinRefreshPacket(payload, context.server(), context.player()));
        ServerPlayNetworking.registerGlobalReceiver(SetCapePayload.PACKET_ID, ((payload, context) -> Platform.setCape(context.player(), payload.cape())));
    }

    public static void handleSkinRefreshPacket(SkinRefreshPayload payload, MinecraftServer context, ServerPlayer player) {
        try {
            ServerSkinHandling.handleSkinRefresh(context, player, payload.textureProperty());
        } catch (Exception e) {
            Skins.LOGGER.error("Failed to handle skin refresh packet from " + player.getName().getString() + "\n" + e.getMessage());
        }
    }

    public static void handleHandshakePacket(ServerPlayer player) {
        if (Platform.canSend(player, HandshakePayload.PACKET_ID)) {
            Platform.send(player, new HandshakePayload());
        }
    }
}
