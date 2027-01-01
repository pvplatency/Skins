package dev.latency.skins.client.gui.carousels;

import com.mojang.blaze3d.platform.InputConstants;
import dev.latency.skins.client.config.CarouselView;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.widgets.presets.AbstractCardWidget;
import dev.latency.skins.client.gui.widgets.presets.LargePresetWidget;
import dev.latency.skins.client.preset.SkinPreset;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class LargeCarouselScreen extends CarouselScreen {
    private static final int THUMB_GAP = 6;
    private int thumbSize = 48;

    private boolean arrangeMode;
    private Button arrangeButton;
    private Button prevButton;
    private Button nextButton;
    private Button editButton;
    private Button copyButton;
    private Button deleteButton;
    private Button closeButton;
    private Button applyButton;
    private static double savedStripScrollX = 0;

    private double stripScrollX = savedStripScrollX;
    private boolean ensureSelectedVisible = false;
    private int stripY;

    public LargeCarouselScreen(Screen parent) {
        super(parent, CarouselView.LARGE, CarouselView.COMPACT);
    }

    @Override
    protected void init() {
        super.init();

        int right = this.viewButton.getX() - 4;
        int headerY = (HEADER_HEIGHT - 20) / 2;
        Component arrangeLabel = arrangeLabel();
        int arrangeW = Math.max(buttonWidthFor(Component.translatable("skins.carousel.arrange"), 54),
                buttonWidthFor(Component.translatable("skins.carousel.arrange.active"), 54));
        this.arrangeButton = addRenderableWidget(Button.builder(arrangeLabel, btn -> setArrangeMode(!arrangeMode))
                .bounds(right - arrangeW, headerY, arrangeW, 20)
                .build());

        this.thumbSize = this.height < 260 ? 36 : 48;
        int centerX = this.width / 2;
        int stageMidY = HEADER_HEIGHT + (this.height - HEADER_HEIGHT - FOOTER_HEIGHT - thumbSize - 52) / 2;

        this.prevButton = addRenderableWidget(Button.builder(Component.literal("<"),
                btn -> scrollCarousel(-1, true)).bounds(centerX - 110, stageMidY - 12, 24, 24).build());
        this.nextButton = addRenderableWidget(Button.builder(Component.literal(">"),
                btn -> scrollCarousel(1, true)).bounds(centerX + 86, stageMidY - 12, 24, 24).build());

        int actionY = this.height - FOOTER_HEIGHT - thumbSize - 34;
        int actionW = 58;
        int totalActionW = actionW * 3 + 8;
        int actionX = centerX - totalActionW / 2;

        this.editButton = addRenderableWidget(Button.builder(Component.translatable("skins.carousel.action.edit"),
                btn -> editSelectedPreset()).bounds(actionX, actionY, actionW, 20).build());
        this.copyButton = addRenderableWidget(Button.builder(Component.translatable("skins.carousel.action.copy"),
                btn -> copySelectedPreset()).bounds(actionX + actionW + 4, actionY, actionW, 20).build());
        this.deleteButton = addRenderableWidget(Button.builder(
                Component.translatable("skins.carousel.action.delete").withStyle(ChatFormatting.RED),
                btn -> deleteSelectedPreset()).bounds(actionX + (actionW + 4) * 2, actionY, actionW, 20).build());

        int footerY = this.height - FOOTER_HEIGHT + 6;
        this.closeButton = addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL,
                btn -> onClose()).bounds(centerX - 104, footerY, 100, 20).build());
        this.applyButton = addRenderableWidget(Button.builder(Component.translatable("skins.carousel.action.apply"),
                btn -> applySelectedPreset()).bounds(centerX + 4, footerY, 100, 20).build());

        this.arrangeMode = false;
        this.stripY = this.height - FOOTER_HEIGHT - thumbSize - 8;
        updateControls();
    }

    private Component arrangeLabel() {
        return Component.translatable(arrangeMode ? "skins.carousel.arrange.active" : "skins.carousel.arrange");
    }

    private void setArrangeMode(boolean enabled) {
        this.arrangeMode = enabled;
        if (this.arrangeButton != null) {
            this.arrangeButton.setMessage(arrangeLabel());
        }
    }

    public boolean isEditMode() {
        return arrangeMode;
    }

    @Override
    public boolean isPointInClip(double x, double y) {
        return x >= OUTER_PAD && x < this.width - OUTER_PAD && y >= stripY && y < stripY + thumbSize;
    }

    @Override
    protected void onSelectionChanged() {
        this.ensureSelectedVisible = true;
        updateControls();
    }

    private void updateControls() {
        int count = presetCount();
        boolean hasSelection = getSelectedPreset().isPresent();
        if (prevButton != null) prevButton.active = count > 1;
        if (nextButton != null) nextButton.active = count > 1;
        if (editButton != null) editButton.active = hasSelection;
        if (copyButton != null) copyButton.active = hasSelection;
        if (deleteButton != null) deleteButton.active = hasSelection && SkinPresetManager.getLoadedPresets().size() >= 2;
        if (applyButton != null) applyButton.active = hasSelection;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) {
            return true;
        }
        if (event.key() == InputConstants.KEY_LEFT) {
            scrollCarousel(-1, true);
            return true;
        }
        if (event.key() == InputConstants.KEY_RIGHT) {
            scrollCarousel(1, true);
            return true;
        }
        if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
            applySelectedPreset();
            return true;
        }
        return false;
    }

    //? if >=26.4 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float delta = graphics.partialTicks();
    //?} else {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
    *///?}
        renderChrome(graphics);

        this.thumbSize = this.height < 260 ? 36 : 48;
        int centerX = this.width / 2;
        this.stripY = this.height - FOOTER_HEIGHT - thumbSize - 8;
        int actionY = stripY - 26;
        int metaY = actionY - this.font.lineHeight - 4;
        int nameY = metaY - this.font.lineHeight - 2;

        var selectedOpt = getSelectedPreset();
        int previewMouseX = isContextMenuOpen() ? -1 : mouseX;
        int previewMouseY = isContextMenuOpen() ? -1 : mouseY;
        if (selectedOpt.isPresent()) {
            SkinPreset preset = selectedOpt.get();
            int previewTop = HEADER_HEIGHT + 8;
            int previewBottom = nameY - 6;
            if (previewBottom > previewTop + 28) {
                previewRenderer.renderSkinPreview(
                        graphics,
                        preset,
                        previewMouseX, previewMouseY,
                        centerX - 72, previewTop,
                        centerX + 72, previewBottom,
                        0.48f,
                        SkinsConfig.get().carouselSkinRenderStyle,
                        false
                );
            }

            graphics.centeredText(this.font, trimText(preset.getName(), 220), centerX, nameY, 0xFFFFFFFF);
            graphics.centeredText(this.font, presetModelLabel(preset), centerX, metaY, 0xFFAAAAAA);
        }

        int count = carouselWidgets.size();
        int stripW = count * thumbSize + Math.max(0, count - 1) * THUMB_GAP;
        int viewW = this.width - OUTER_PAD * 2;
        double maxScrollX = Math.max(0, stripW - viewW);
        if (this.ensureSelectedVisible && stripW > viewW && selectedIndex >= 0 && selectedIndex < count) {
            int itemLeft = selectedIndex * (thumbSize + THUMB_GAP);
            int itemRight = itemLeft + thumbSize;
            if (itemLeft < stripScrollX) {
                stripScrollX = itemLeft;
            } else if (itemRight > stripScrollX + viewW) {
                stripScrollX = itemRight - viewW;
            }
            this.ensureSelectedVisible = false;
        }
        stripScrollX = Math.clamp(stripScrollX, 0.0, maxScrollX);
        if (count > 0) {
            savedStripScrollX = stripScrollX;
        }

        int startX = stripW <= viewW
                ? centerX - stripW / 2
                : OUTER_PAD - (int) stripScrollX;

        int draggingIndex = -1;
        int hoveredIndex = -1;
        boolean inStrip = isPointInClip(mouseX, mouseY);

        for (int i = 0; i < count; i++) {
            AbstractCardWidget<?> widget = carouselWidgets.get(i);
            int tx = startX + i * (thumbSize + THUMB_GAP);
            widget.setSize(thumbSize, thumbSize);

            if (supportsDragging() && inStrip && widget.isMovable()) {
                if (mouseX >= tx && mouseX < tx + thumbSize && mouseY >= stripY && mouseY < stripY + thumbSize) {
                    hoveredIndex = i;
                }
            }

            if (supportsDragging() && widget.isCardDragging() && widget.isMovable()) {
                widget.place(mouseX - (int) widget.getDragStartX(), mouseY - (int) widget.getDragStartY(), 0);
                draggingIndex = i;
            } else {
                widget.place(tx, stripY, 0);
            }

            widget.setActive(i == selectedIndex);
            widget.updateVisibility(i);
        }

        if (draggingIndex != -1 && hoveredIndex != -1 && draggingIndex != hoveredIndex) {
            swapPresets(draggingIndex, hoveredIndex);
        }

        graphics.enableScissor(OUTER_PAD - 1, stripY - 1, this.width - OUTER_PAD + 1, stripY + thumbSize + 1);
        for (AbstractCardWidget<?> widget : carouselWidgets) {
            if (widget.isCardDragging()) continue;
            //? if >=26.4 {
            widget.extractRenderState(graphics);
            //?} else {
            /*widget.extractRenderState(graphics, mouseX, mouseY, delta);
            *///?}
        }
        graphics.disableScissor();

        if (draggingIndex != -1) {
            AbstractCardWidget<?> dragged = carouselWidgets.get(draggingIndex);
            //? if >=26.4 {
            dragged.extractRenderState(graphics);
            //?} else {
            /*dragged.extractRenderState(graphics, mouseX, mouseY, delta);
            *///?}
        }

        for (var child : this.children()) {
            if (child instanceof AbstractCardWidget<?>) continue;
            if (child instanceof Renderable renderable) {
                //? if >=26.4 {
                renderable.extractRenderState(graphics);
                //?} else {
                /*renderable.extractRenderState(graphics, mouseX, mouseY, delta);
                *///?}
            }
        }

        selectedOpt.ifPresent(preset ->
                renderUploadStatus(graphics, preset, centerX + 76, HEADER_HEIGHT + 10, mouseX, mouseY));

        renderContextMenu(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double hozAmount, double verticalAmount) {
        closeContextMenu();
        double sign = SkinsConfig.get().invertCarouselScroll ? -1 : 1;
        double hSign = SkinsConfig.get().invertCarouselHorizontalScroll ? -1 : 1;
        double delta = (-verticalAmount - hozAmount * hSign) * 28.0 * SkinsConfig.get().carouselScrollSensitivity * sign;
        int count = carouselWidgets.size();
        int stripW = count * thumbSize + Math.max(0, count - 1) * THUMB_GAP;
        double maxScrollX = Math.max(0, stripW - (this.width - OUTER_PAD * 2));
        if (maxScrollX > 0) {
            this.stripScrollX = Math.clamp(this.stripScrollX + delta, 0.0, maxScrollX);
            savedStripScrollX = this.stripScrollX;
        } else {
            scrollCarousel(verticalAmount < 0 ? 1 : -1, true);
        }
        return true;
    }

    @Override
    public int getCardWidth() {
        return thumbSize;
    }

    @Override
    public int getCardHeight() {
        return thumbSize;
    }

    @Override
    protected boolean supportsDragging() {
        return arrangeMode;
    }

    @Override
    protected AbstractCardWidget<?> widgetFromPreset(SkinPreset preset) {
        return new LargePresetWidget(this, preset);
    }
}
