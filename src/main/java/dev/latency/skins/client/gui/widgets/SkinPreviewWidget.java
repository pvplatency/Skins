package dev.latency.skins.client.gui.widgets;

import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.renderer.SkinPreviewRenderer;
import dev.latency.skins.client.preset.SkinPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class SkinPreviewWidget extends AbstractWidget {
    private final SkinPreviewRenderer renderer;

    public SkinPreviewWidget(int x, int y, int width, int height) {
        super(x, y, width, height, Component.translatable("skins.button.preview"));
        this.active = false;
        this.renderer = new SkinPreviewRenderer(Minecraft.getInstance());
    }

    //? if >=26.4 {
    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
    //?} else {
    /*@Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
    *///?}
        SkinPreset selectedPreset = SkinPresetManager.getChosenPreset();
        if (selectedPreset == null) return;

        renderer.renderSkinPreview(
                context,
                selectedPreset,
                mouseX, mouseY,
                getX(), getY(), getRight(), getBottom(),
                0.8f,
                SkinsConfig.get().widgetSkinRenderStyle,
                false,
                this.alpha
        );
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
    }
}
