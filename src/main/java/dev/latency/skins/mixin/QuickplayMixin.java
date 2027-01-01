package dev.latency.skins.mixin;

import dev.latency.skins.MixinStatics;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.util.NetworkingUtil;
import dev.latency.skins.util.ToastHelper;
import net.minecraft.client.quickplay.QuickPlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(QuickPlay.class)
public class QuickplayMixin {
    @Inject(method = "connect", at = @At("HEAD"), cancellable = false)
    private static void quickplaySupport(CallbackInfo ci) {
        if (!MixinStatics.APPLIED_SKIN_MANAGER_CONFIGURATION) {
            MixinStatics.APPLIED_SKIN_MANAGER_CONFIGURATION = true;

            SkinPresetManager.apply();

            if (!NetworkingUtil.isLoggedIn()) {
                ToastHelper.showOfflineModeToast();
            }
        }
    }
}
