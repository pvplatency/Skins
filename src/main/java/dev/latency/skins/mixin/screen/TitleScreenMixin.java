package dev.latency.skins.mixin.screen;

import dev.latency.skins.MixinStatics;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.GeneratedScreens;
import dev.latency.skins.client.gui.TitleScreenRowHelper;
import dev.latency.skins.util.NetworkingUtil;
import dev.latency.skins.util.ToastHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

@Mixin(TitleScreen.class)
public class TitleScreenMixin extends Screen implements TitleScreenRowHelper.ScreenWidgetAdder {
    @Unique
    private ArrayList<AbstractWidget> openCarouselWidgets;

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Override
    public <T extends AbstractWidget> T skins$addRenderableWidget(T widget) {
        return this.addRenderableWidget(widget);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    public void refreshConfig(CallbackInfo ci) {
        if (!MixinStatics.APPLIED_SKIN_MANAGER_CONFIGURATION) {
            MixinStatics.APPLIED_SKIN_MANAGER_CONFIGURATION = true;
            SkinPresetManager.apply();

            if (!NetworkingUtil.isLoggedIn()) {
                ToastHelper.showOfflineModeToast();
            }
        }
    }

    @Override
    public void onClose() {
        this.openCarouselWidgets = null;
        super.onClose();
    }

    @Inject(method = "added", at = @At("TAIL"), cancellable = false)
    public void updateVisibility(CallbackInfo ci) {
        if (!SkinsConfig.get().displayInTitleScreen && this.openCarouselWidgets != null) {
            for (AbstractWidget openCarouselWidget : this.openCarouselWidgets) {
                this.removeWidget(openCarouselWidget);
            }
            this.openCarouselWidgets = null;
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    public void addButton(CallbackInfo ci) {
        if (SkinsConfig.get().displayInTitleScreen) {
            this.openCarouselWidgets = GeneratedScreens.createCarouselWidgets(this);

            for (AbstractWidget carouselWidget : this.openCarouselWidgets) {
                this.addRenderableWidget(carouselWidget);
            }
        }
    }
}
