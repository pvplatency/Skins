package dev.latency.skins.client.gui.widgets;

import dev.latency.skins.client.gui.GeneratedScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class OpenCarouselButton extends Button {
    public OpenCarouselButton(int x, int y, int width, int height) {
        super(x, y, width, height, Component.translatable("skins.button"), (btn) -> {
            var client = Minecraft.getInstance();
            client/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/GeneratedScreens.getCarouselScreen(client/*? if >=26.2 {*/ .gui.screen() /*?} else {*/ /*.screen*/ /*?}*/));
        }, textSupplier -> Component.empty());
    }

    //? if >=26.4 {
    @Override
    protected void extractContents(GuiGraphicsExtractor context) {
    //?} else {
    /*@Override
    protected void extractContents(GuiGraphicsExtractor context, int mouseX, int mouseY, float f) {
    *///?}
        this.extractDefaultSprite(context);
        this.extractDefaultLabel(context.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
    }
}