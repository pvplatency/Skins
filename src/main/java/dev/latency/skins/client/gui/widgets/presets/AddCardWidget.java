package dev.latency.skins.client.gui.widgets.presets;

import com.mojang.blaze3d.platform.InputConstants;
import dev.latency.skins.client.gui.carousels.CarouselScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class AddCardWidget extends AbstractCardWidget<CarouselScreen> {
    private Runnable action;

    public AddCardWidget(CarouselScreen parent, int width, int height) {
        super(width, height, parent);
        this.active = true;
    }

    public void setCallback(@Nullable Runnable action) {
        this.action = action;
    }

    @Override
    public void setActive(boolean active) {
        this.active = true;
    }

    @Override
    protected void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        boolean hovered = this.isMouseOver(mouseX, mouseY);
        int border = hovered ? 0xFFBBBBBB : 0xFF3A3A3A;
        int fill = hovered ? 0x55000000 : 0x30000000;
        int plusColor = hovered ? 0xFFFFFFFF : 0xFFB0B0B0;

        graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), fill);
        graphics.outline(getX(), getY(), getWidth(), getHeight(), border);

        int cx = getX() + getWidth() / 2;
        int showLabel = getHeight() >= 70 ? 1 : 0;
        int cy = getY() + getHeight() / 2 - (showLabel * 6);
        int arm = Math.max(5, Math.min(10, Math.min(getWidth(), getHeight()) / 6));
        int t = 1;

        graphics.fill(cx - arm, cy - t, cx + arm + 1, cy + t, plusColor);
        graphics.fill(cx - t, cy - arm, cx + t, cy + arm + 1, plusColor);

        if (showLabel == 1) {
            Component label = Component.translatable("skins.carousel.new");
            graphics.centeredText(this.client.font, label, cx, getY() + getHeight() - this.client.font.lineHeight - 4,
                    hovered ? 0xFFFFFFFF : 0xFFCCCCCC);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.parent.isPointInClip(event.x(), event.y())) {
            return false;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && this.isMouseOver(event.x(), event.y())) {
            if (this.action != null) {
                this.action.run();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean isMovable() {
        return false;
    }
}
