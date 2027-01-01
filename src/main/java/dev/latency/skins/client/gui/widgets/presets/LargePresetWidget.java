package dev.latency.skins.client.gui.widgets.presets;

import com.mojang.blaze3d.platform.InputConstants;
import dev.latency.skins.client.gui.carousels.LargeCarouselScreen;
import dev.latency.skins.client.preset.SkinPreset;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

public class LargePresetWidget extends PresetWidget<LargeCarouselScreen> {
    public LargePresetWidget(LargeCarouselScreen parent, SkinPreset skinPreset) {
        super(parent, skinPreset, false);
    }

    @Override
    protected void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        if (parent.isEditMode() && isMovable()) {
            int tint = this.isCardDragging() ? 0xFFD4A017 : 0x80D4A017;
            graphics.outline(getX() + 1, getY() + 1, getWidth() - 2, getHeight() - 2, tint);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.parent.isPointInClip(event.x(), event.y())) {
            return false;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && this.isMouseOver(event.x(), event.y())) {
            int idx = this.parent.carouselWidgets.indexOf(this);
            if (idx >= 0) {
                this.parent.selectIndex(idx);
            }
            if (this.parent.isEditMode() && isMovable()) {
                this.setCardDragging(true);
                this.setDragStart(event.x() - getX(), event.y() - getY());
                return true;
            }
            if (doubleClick) {
                this.parent.applyPreset(this.skinPreset);
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected void renderLabel(GuiGraphicsExtractor graphics) {
    }

    @Override
    protected float getPreviewScaling() {
        return 0.52f;
    }

    @Override
    protected int[] getPreviewBounds() {
        int pad = 4;
        return new int[]{
                getX() + pad,
                getY() + pad,
                getX() + getWidth() - pad,
                getY() + getHeight() - pad
        };
    }
}
