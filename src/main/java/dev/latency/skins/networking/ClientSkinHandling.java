package dev.latency.skins.networking;

import dev.latency.skins.api.data.SkinQueryResult;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.util.SkinsClientPlayer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.Entity;

import java.util.Optional;

public class ClientSkinHandling {
    private static boolean handshakeTakenPlace = false;

    private static ClientPacketListener reconnectRequiredOn = null;
    private static boolean reconnectPromptPending = false;

    public static boolean isReconnectRequired() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection != null && connection == reconnectRequiredOn && !handshakeTakenPlace;
    }

    public static void setReconnectRequired(boolean reconnectRequired) {
        reconnectRequiredOn = reconnectRequired ? Minecraft.getInstance().getConnection() : null;
        reconnectPromptPending = false;
    }

    public static void onSkinChanged() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || handshakeTakenPlace) return;
        reconnectRequiredOn = client.getConnection();
        reconnectPromptPending = true;
    }

    public static boolean consumeReconnectPrompt() {
        boolean prompt = reconnectPromptPending && isReconnectRequired();
        reconnectPromptPending = false;
        return prompt;
    }

    public static boolean isInstalledOnServer() {
        return handshakeTakenPlace;
    }

    public static void sendRefresh(SkinQueryResult result, Optional<ClientAsset.DownloadedTexture> cape) {
        ClientPlayNetworking.send(new SkinRefreshPayload(result.toProperty()));
        cape.ifPresent(texture -> ClientPlayNetworking.send(new SetCapePayload(texture)));
    }

    public static void init() {
        ClientPlayConnectionEvents.INIT.register(ClientSkinHandling::onPlayInit);

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> onPlayDisconnect());

        ClientPlayNetworking.registerGlobalReceiver(HandshakePayload.PACKET_ID, (payload, context) -> ClientSkinHandling.handshake());

        ClientPlayNetworking.registerGlobalReceiver(RefreshPlayerListEntryPayload.PACKET_ID, (payload, context) -> ClientSkinHandling.receive(payload));
    }

    public static void receive(RefreshPlayerListEntryPayload payload) {
        int id = payload.entityID();
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            ClientLevel world = client.level;
            if (world != null) {
                Entity entity = world.getEntity(id);
                if (entity instanceof AbstractClientPlayer player) {
                    ((SkinsClientPlayer) player).skins$refreshPlayerListEntry();
                }
            }
        });
    }

    public static void onPlayInit(ClientPacketListener handler, Minecraft client) {
        if (client.level == null) return;
        handshakeTakenPlace = false;
    }


    public static void onPlayDisconnect() {
        handshakeTakenPlace = false;
        setReconnectRequired(false);
    }

	public static void handshake() {
		handshakeTakenPlace = true;
        SkinPresetManager.apply();
	}
}
