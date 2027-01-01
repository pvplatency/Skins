package dev.latency.skins;

import dev.latency.skins.networking.RefreshPlayerListEntryPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;

public class Platform {

	public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> packetId) {
		return ServerPlayNetworking.canSend(player, packetId);
	}

	public static void send(ServerPlayer player, CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}

	public static void setCape(ServerPlayer player, ClientAsset.DownloadedTexture cape) {
		player.setAttached(Skins.CAPE_ATTACHMENT, cape);
	}

	@Nullable
	public static ClientAsset.DownloadedTexture getCape(Player player) {
		return player.getAttached(Skins.CAPE_ATTACHMENT);
	}
}
