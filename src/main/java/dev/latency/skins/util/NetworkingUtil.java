package dev.latency.skins.util;

import dev.latency.skins.mixin.accessor.MinecraftClientAccessor;
import dev.latency.skins.mixin.accessor.YggdrasilUserApiServiceAccessor;
import dev.latency.skins.networking.ClientSkinHandling;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.quickplay.QuickPlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

public class NetworkingUtil {
    public static boolean isLoggedIn() {
        Minecraft client = Minecraft.getInstance();
        return ((MinecraftClientAccessor) client).getUserApiService() instanceof YggdrasilUserApiServiceAccessor;
    }

    public static void handleReconnect(Minecraft client) {
        ClientSkinHandling.setReconnectRequired(false);

        boolean isSingleplayer = client.isLocalServer();
        String folderName, serverAddress;

        if (isSingleplayer) {
            if (client.getSingleplayerServer() == null) return;
            serverAddress = null;
            folderName = client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toFile().getName();
            client.disconnect(new GenericMessageScreen(Component.translatable("skins.reconnect.rejoining")), false);
        } else {
            folderName = null;
            var connection = client.getConnection();
            if (connection == null || connection.getConnection().isMemoryConnection() || connection.getServerData() == null) {
                return;
            }
            serverAddress = connection.getServerData().ip;
            client.disconnect(new GenericMessageScreen(Component.translatable("skins.reconnect.reconnecting")), false);
        }


        Executor rejoin = CompletableFuture.delayedExecutor(250, TimeUnit.MILLISECONDS, client);
        if (isSingleplayer) {
            rejoin.execute(() -> QuickPlay.joinSingleplayerWorld(client, folderName));
        } else {
            rejoin.execute(() -> QuickPlay.joinMultiplayerWorld(client, serverAddress));
        }
    }
}
