package dev.latency.skins.mixin.screen;

import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.GeneratedScreens;
import dev.latency.skins.client.gui.TitleScreenRowHelper;
import dev.latency.skins.client.gui.widgets.buttons.WarningIndicatorButton;
import dev.latency.skins.networking.ClientSkinHandling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;

@Mixin(PauseScreen.class)
public abstract class GameMenuScreenMixin extends ScreenMixin implements TitleScreenRowHelper.ScreenWidgetAdder {
    @Unique
    private ArrayList<AbstractWidget> openCarouselWidgets;
    @Unique
    private WarningIndicatorButton warningIndicator;

    @Override
    public <T extends AbstractWidget> T skins$addRenderableWidget(T widget) {
        return this.addRenderableWidget(widget);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    //? if >=26.4 {
    public void render(GuiGraphicsExtractor context, CallbackInfo ci) {
        if (warningIndicator != null) {
            warningIndicator.setVisible(ClientSkinHandling.isReconnectRequired());
        }
    //?} else {
    /*public void render(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (warningIndicator != null) {
            warningIndicator.visible = ClientSkinHandling.isReconnectRequired();
        }
    *///?}
    }

    @Override
    public void closeHook(CallbackInfo ci) {
        this.openCarouselWidgets = null;
    }

    @Override
    public void onDisplayedHook(CallbackInfo ci) {
        if (!SkinsConfig.get().displayInPauseMenu && this.openCarouselWidgets != null) {
            for (AbstractWidget openCarouselWidget : this.openCarouselWidgets) {
                this.removeWidget(openCarouselWidget);
            }
            this.openCarouselWidgets = null;
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    public void addButton(CallbackInfo ci) {
        this.openCarouselWidgets = GeneratedScreens.createCarouselWidgets((Screen) (Object) this);

        for (AbstractWidget carouselWidget : this.openCarouselWidgets) {
            this.addRenderableWidget(carouselWidget);
            if (carouselWidget instanceof WarningIndicatorButton warningIndicatorButton) {
                this.warningIndicator = warningIndicatorButton;
            }
        }
    }
}
