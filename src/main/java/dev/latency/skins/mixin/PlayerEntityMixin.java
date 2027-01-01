package dev.latency.skins.mixin;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import dev.latency.skins.Platform;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.preset.SkinPreset;
import dev.latency.skins.compat.CapesCompat;
import dev.latency.skins.compat.MinecraftCapesCompat;
import dev.latency.skins.util.SkinsClientPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(AbstractClientPlayer.class)
public abstract class PlayerEntityMixin extends Player implements SkinsClientPlayer {
    @Shadow
    @Nullable
    private PlayerInfo playerInfo;

    private @Unique PlayerSkin prevTextures;

    public PlayerEntityMixin(Level world, GameProfile profile) {
        super(world, profile);
    }

    @Inject(method = "getSkin", at = @At("TAIL"), cancellable = true)
    private void modifySkinTextures(CallbackInfoReturnable<PlayerSkin> cir) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && client.player != null) {
            if (this.getUUID().equals(client.player.getUUID())) {
                SkinPreset currentPreset = SkinPresetManager.getChosenPreset();
                var textures = currentPreset.getSkin().getSkinTextures();

                if (CapesCompat.IS_INSTALLED) {
                    textures = CapesCompat.loadTextures(this.getGameProfile(), textures);
                } else if (MinecraftCapesCompat.IS_INSTALLED) {
                    textures = MinecraftCapesCompat.loadTextures(this.getGameProfile(), textures);
                }

                if (currentPreset.getSkin().isLoading()) {
                    if (prevTextures != null)
                        cir.setReturnValue(prevTextures);
                    return;
                }
                prevTextures = textures;
                cir.setReturnValue(textures);
            }
            else if (Platform.getCape(this) instanceof ClientAsset.DownloadedTexture texture) {
                var returned = cir.getReturnValue();
                var capeFuture = Minecraft.getInstance().getSkinManager().capeTextures.getOrLoad(new MinecraftProfileTexture(texture.url(), Map.of()));
                if (capeFuture.isDone()) {
                    var cape = capeFuture.getNow(null);
                    if (cape != null) {
                        cir.setReturnValue(new PlayerSkin(returned.body(), cape, returned.elytra(), returned.model(), returned.secure()));
                    }
                }
            }
        }
    }

    @Override
    public void skins$refreshPlayerListEntry() {
        this.playerInfo = null;
    }
}
