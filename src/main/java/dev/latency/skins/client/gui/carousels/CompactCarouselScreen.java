package dev.latency.skins.client.gui.carousels;

import com.mojang.blaze3d.platform.InputConstants;
import dev.latency.skins.client.config.CarouselView;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.widgets.presets.AbstractCardWidget;
import dev.latency.skins.client.gui.widgets.presets.AddCardWidget;
import dev.latency.skins.client.gui.widgets.presets.CompactPresetWidget;
import dev.latency.skins.client.gui.widgets.presets.PresetWidget;
import dev.latency.skins.client.preset.SkinPreset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class CompactCarouselScreen extends CarouselScreen {
    private static final int SEARCH_HEIGHT = 18;
    private static final int SEARCH_GAP = 6;

    private boolean arrangeMode;
    private Button arrangeButton;
    private Button applyButton;
    private Button editButton;
    private Button copyButton;
    private Button deleteButton;
    private Button doneButton;
    private EditBox searchBox;
    private static double savedScrollY = 0;
    private static String savedSearchQuery = "";

    private String searchQuery = savedSearchQuery;

    private double scrollY = savedScrollY;
    private double maxScrollY = 0;
    private boolean draggingScrollbar = false;
    private double scrollbarGrabOffset = 0;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    private int gridX;
    private int gridY;
    private int gridW;
    private int gridH;
    private int searchY;
    private int tileW = 84;
    private int tileH = 92;
    private int cols = 2;
    private int actionReserve = 104;
    private int actionBtnH = 20;
    private int actionBtnGap = 4;

    public CompactCarouselScreen(Screen parent) {
        super(parent, CarouselView.COMPACT, CarouselView.LARGE);
    }

    @Override
    protected void init() {
        computeLayout();
        super.init();

        int right = this.viewButton.getX() - 4;
        int headerY = (HEADER_HEIGHT - 20) / 2;
        Component arrangeLabel = arrangeLabel();
        int arrangeW = Math.max(buttonWidthFor(Component.translatable("skins.carousel.arrange"), 54),
                buttonWidthFor(Component.translatable("skins.carousel.arrange.active"), 54));
        this.arrangeButton = addRenderableWidget(Button.builder(arrangeLabel, btn -> setArrangeMode(!arrangeMode))
                .bounds(right - arrangeW, headerY, arrangeW, 20)
                .build());

        this.searchBox = addRenderableWidget(new EditBox(this.font, gridX, searchY, gridW, SEARCH_HEIGHT,
                Component.translatable("skins.carousel.search")));
        this.searchBox.setHint(Component.translatable("skins.carousel.search").withStyle(ChatFormatting.GRAY));
        this.searchBox.setMaxLength(128);
        this.searchBox.setValue(this.searchQuery);
        this.searchBox.setResponder(val -> {
            this.searchQuery = val != null ? val : "";
            savedSearchQuery = this.searchQuery;
            this.scrollY = 0;
            savedScrollY = 0;
        });

        int innerX = panelX + 6;
        int innerW = panelW - 12;
        int halfW = (innerW - 4) / 2;
        int btnY = panelY + panelH - 6 - actionBtnH;

        this.copyButton = addRenderableWidget(Button.builder(Component.translatable("skins.carousel.action.copy"),
                btn -> copySelectedPreset()).bounds(innerX, btnY, halfW, actionBtnH).build());
        this.deleteButton = addRenderableWidget(Button.builder(
                Component.translatable("skins.carousel.action.delete").withStyle(ChatFormatting.RED),
                btn -> deleteSelectedPreset()).bounds(innerX + halfW + 4, btnY, innerW - halfW - 4, actionBtnH).build());

        btnY -= actionBtnH + actionBtnGap;
        this.editButton = addRenderableWidget(Button.builder(Component.translatable("skins.carousel.action.edit"),
                btn -> editSelectedPreset()).bounds(innerX, btnY, innerW, actionBtnH).build());

        btnY -= actionBtnH + actionBtnGap;
        this.applyButton = addRenderableWidget(Button.builder(Component.translatable("skins.carousel.action.apply"),
                btn -> applySelectedPreset()).bounds(innerX, btnY, innerW, actionBtnH).build());

        this.doneButton = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE,
                btn -> handleCloseBehaviour()).bounds(this.width / 2 - 54, this.height - FOOTER_HEIGHT + 6, 108, 20).build());

        this.arrangeMode = false;
        updateActionButtons();
    }

    private Component arrangeLabel() {
        return Component.translatable(arrangeMode ? "skins.carousel.arrange.active" : "skins.carousel.arrange");
    }

    private void computeLayout() {
        int bodyTop = HEADER_HEIGHT + 6;
        int bodyBottom = this.height - FOOTER_HEIGHT - 6;
        int bodyH = Math.max(100, bodyBottom - bodyTop);
        boolean compact = this.height < 260 || this.width < 420;

        this.actionBtnH = 20;
        this.actionBtnGap = compact ? 2 : 4;
        this.actionReserve = 6 + actionBtnH * 3 + actionBtnGap * 2 + this.font.lineHeight * 2 + 12;

        this.panelW = Math.clamp(this.width / 3, 108, 176);
        this.panelX = OUTER_PAD;
        this.panelY = bodyTop;
        this.panelH = bodyH;

        this.gridX = panelX + panelW + (compact ? 8 : 12);
        this.gridW = Math.max(96, this.width - gridX - OUTER_PAD);
        this.searchY = bodyTop;
        this.gridY = bodyTop + SEARCH_HEIGHT + SEARCH_GAP;
        this.gridH = Math.max(60, bodyBottom - this.gridY);

        int gap = compact ? 5 : getCardGap();
        int usableW = Math.max(56, gridW - 8);
        int targetW = compact ? 70 : 84;
        this.cols = Math.max(1, Math.min(5, (usableW + gap) / (targetW + gap)));
        this.tileW = Math.clamp((usableW - (cols - 1) * gap) / cols, 56, 98);
        this.tileH = Math.clamp((int) (tileW * 1.08f), 68, 106);
    }

    @Override
    public boolean isPointInClip(double x, double y) {
        return x >= gridX && x < gridX + gridW && y >= gridY && y < gridY + gridH;
    }

    private boolean isFiltering() {
        return this.searchQuery != null && !this.searchQuery.trim().isEmpty();
    }

    private List<AbstractCardWidget<?>> getVisibleWidgets() {
        String filter = this.searchQuery != null ? this.searchQuery.trim().toLowerCase(Locale.ROOT) : "";
        List<AbstractCardWidget<?>> visible = new ArrayList<>();
        for (AbstractCardWidget<?> widget : carouselWidgets) {
            if (widget instanceof AddCardWidget) {
                visible.add(widget);
                continue;
            }
            if (filter.isEmpty()) {
                visible.add(widget);
                continue;
            }
            if (widget instanceof PresetWidget<?> presetWidget) {
                String name = presetWidget.getPreset().getName();
                if (name != null && name.toLowerCase(Locale.ROOT).contains(filter)) {
                    visible.add(widget);
                }
            }
        }
        return visible;
    }

    private void setArrangeMode(boolean enabled) {
        this.arrangeMode = enabled;
        this.arrangeButton.setMessage(arrangeLabel());
    }

    public boolean isEditMode() {
        return arrangeMode && !isFiltering();
    }

    @Override
    protected void onSelectionChanged() {
        updateActionButtons();
    }

    private void updateActionButtons() {
        boolean hasSelection = getSelectedPreset().isPresent();
        boolean canDelete = hasSelection && SkinPresetManager.getLoadedPresets().size() >= 2;
        if (applyButton != null) applyButton.active = hasSelection;
        if (editButton != null) editButton.active = hasSelection;
        if (copyButton != null) copyButton.active = hasSelection;
        if (deleteButton != null) deleteButton.active = canDelete;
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
        computeLayout();
        if (this.searchBox != null) {
            this.searchBox.setPosition(gridX, searchY);
            this.searchBox.setWidth(gridW);
        }

        List<AbstractCardWidget<?>> visibleWidgets = getVisibleWidgets();
        int gap = getCardGap();
        int visibleCount = visibleWidgets.size();
        int totalRows = (visibleCount + cols - 1) / cols;
        int contentH = totalRows > 0 ? totalRows * tileH + (totalRows - 1) * gap : 0;
        this.maxScrollY = Math.max(0, contentH - gridH);
        this.scrollY = Math.clamp(scrollY, 0.0, maxScrollY);
        if (visibleCount > 0) {
            savedScrollY = this.scrollY;
        }

        renderChrome(graphics);
        int panelMouseX = isContextMenuOpen() ? -1 : mouseX;
        int panelMouseY = isContextMenuOpen() ? -1 : mouseY;
        renderSpotlightPanel(graphics, panelMouseX, panelMouseY);

        for (AbstractCardWidget<?> widget : carouselWidgets) {
            //? if >=26.4 {
            widget.setVisible(false);
            //?} else {
            /*widget.visible = false;
            *///?}
        }

        int draggingFullIndex = -1;
        int hoveredFullIndex = -1;
        boolean inGrid = isPointInClip(mouseX, mouseY);

        for (int vi = 0; vi < visibleCount; vi++) {
            AbstractCardWidget<?> widget = visibleWidgets.get(vi);
            int fullIndex = carouselWidgets.indexOf(widget);
            //? if >=26.4 {
            widget.setVisible(true);
            //?} else {
            /*widget.visible = true;
            *///?}
            widget.setSize(tileW, tileH);
            int col = vi % cols;
            int row = vi / cols;
            int tx = gridX + col * (tileW + gap);
            int ty = gridY + row * (tileH + gap) - (int) scrollY;

            if (supportsDragging() && inGrid && widget.isMovable()) {
                if (mouseX >= tx && mouseX < tx + tileW && mouseY >= ty && mouseY < ty + tileH) {
                    hoveredFullIndex = fullIndex;
                }
            }

            if (supportsDragging() && widget.isCardDragging() && widget.isMovable()) {
                widget.place(mouseX - (int) widget.getDragStartX(), mouseY - (int) widget.getDragStartY(), 0);
                draggingFullIndex = fullIndex;
            } else {
                widget.place(tx, ty, 0);
            }

            widget.setActive(fullIndex == selectedIndex);
            widget.updateVisibility(fullIndex);
        }

        if (draggingFullIndex != -1 && hoveredFullIndex != -1 && draggingFullIndex != hoveredFullIndex) {
            swapPresets(draggingFullIndex, hoveredFullIndex);
        }

        graphics.enableScissor(gridX - 1, gridY - 1, gridX + gridW + 1, gridY + gridH + 1);
        for (AbstractCardWidget<?> widget : visibleWidgets) {
            if (widget.isCardDragging()) continue;
            if (widget.getY() + widget.getHeight() < gridY - 2 || widget.getY() > gridY + gridH + 2) continue;
            //? if >=26.4 {
            widget.extractRenderState(graphics);
            //?} else {
            /*widget.extractRenderState(graphics, mouseX, mouseY, delta);
            *///?}
        }
        if (isFiltering() && visibleCount == 1 && visibleWidgets.getFirst() instanceof AddCardWidget) {
            graphics.centeredText(this.font, Component.translatable("skins.carousel.no_results"),
                    gridX + gridW / 2, gridY + gridH / 2 - this.font.lineHeight / 2, 0xFF9A9A9A);
        }
        graphics.disableScissor();

        if (draggingFullIndex != -1) {
            AbstractCardWidget<?> dragged = carouselWidgets.get(draggingFullIndex);
            //? if >=26.4 {
            dragged.extractRenderState(graphics);
            //?} else {
            /*dragged.extractRenderState(graphics, mouseX, mouseY, delta);
            *///?}
        }

        renderScrollbar(graphics);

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

        getSelectedPreset().ifPresent(preset ->
                renderUploadStatus(graphics, preset, panelX + panelW - STATUS_ICON_SIZE - 6, panelY + 6, mouseX, mouseY));

        renderContextMenu(graphics, mouseX, mouseY);
    }

    private void renderSpotlightPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL_BG);
        graphics.outline(panelX, panelY, panelW, panelH, BORDER_IDLE);

        var selectedOpt = getSelectedPreset();
        if (selectedOpt.isEmpty()) return;
        SkinPreset preset = selectedOpt.get();

        int previewTop = panelY + 6;
        int previewBottom = panelY + panelH - actionReserve;
        int previewH = previewBottom - previewTop;
        if (previewH > 20) {
            int previewSpanW = Math.min(panelW - 12, previewH);
            int previewCenterX = panelX + panelW / 2;
            previewRenderer.renderSkinPreview(
                    graphics,
                    preset,
                    mouseX, mouseY,
                    previewCenterX - previewSpanW / 2, previewTop,
                    previewCenterX + previewSpanW / 2, previewBottom,
                    0.50f,
                    SkinsConfig.get().carouselSkinRenderStyle,
                    false
            );
        }

        int centerX = panelX + panelW / 2;
        int nameY = previewBottom + 4;
        String name = trimText(preset.getName(), panelW - 16);
        graphics.centeredText(this.font, name, centerX, nameY, 0xFFFFFFFF);
        graphics.centeredText(this.font, presetModelLabel(preset), centerX, nameY + this.font.lineHeight + 2, 0xFFAAAAAA);
    }

    private void renderScrollbar(GuiGraphicsExtractor graphics) {
        if (maxScrollY <= 0) return;
        int barX = gridX + gridW - 4;
        graphics.fill(barX, gridY, barX + 4, gridY + gridH, 0x33FFFFFF);
        int thumbH = Math.max(20, (int) (gridH * (gridH / (gridH + maxScrollY))));
        int thumbY = gridY + (int) ((gridH - thumbH) * (scrollY / maxScrollY));
        graphics.fill(barX, thumbY, barX + 4, thumbY + thumbH, draggingScrollbar ? 0xFFFFFFFF : 0xAAFFFFFF);
    }

    private int scrollbarThumbHeight() {
        if (maxScrollY <= 0) return gridH;
        return Math.max(20, (int) (gridH * (gridH / (gridH + maxScrollY))));
    }

    private int scrollbarThumbY(int thumbH) {
        if (maxScrollY <= 0) return gridY;
        return gridY + (int) ((gridH - thumbH) * (scrollY / maxScrollY));
    }

    private void setScrollFromThumbY(double thumbTopY, int thumbH) {
        int track = Math.max(1, gridH - thumbH);
        double ratio = Math.clamp((thumbTopY - gridY) / track, 0.0, 1.0);
        this.scrollY = ratio * this.maxScrollY;
        savedScrollY = this.scrollY;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!isContextMenuOpen() && maxScrollY > 0 && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            int barX = gridX + gridW - 6;
            if (event.x() >= barX && event.x() <= gridX + gridW && event.y() >= gridY && event.y() < gridY + gridH) {
                int thumbH = scrollbarThumbHeight();
                int thumbY = scrollbarThumbY(thumbH);
                this.draggingScrollbar = true;
                if (event.y() >= thumbY && event.y() < thumbY + thumbH) {
                    this.scrollbarGrabOffset = event.y() - thumbY;
                } else {
                    this.scrollbarGrabOffset = thumbH / 2.0;
                    setScrollFromThumbY(event.y() - this.scrollbarGrabOffset, thumbH);
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.draggingScrollbar && maxScrollY > 0) {
            int thumbH = scrollbarThumbHeight();
            setScrollFromThumbY(event.y() - this.scrollbarGrabOffset, thumbH);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.draggingScrollbar = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) {
            return true;
        }
        if (this.searchBox != null && this.searchBox.isFocused()) {
            return false;
        }
        int key = event.key();
        if (key == InputConstants.KEY_LEFT) {
            scrollCarousel(-1, false);
            return true;
        }
        if (key == InputConstants.KEY_RIGHT) {
            scrollCarousel(1, false);
            return true;
        }
        if (key == InputConstants.KEY_UP) {
            scrollCarousel(-cols, false);
            return true;
        }
        if (key == InputConstants.KEY_DOWN) {
            scrollCarousel(cols, false);
            return true;
        }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            applySelectedPreset();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double hozAmount, double verticalAmount) {
        closeContextMenu();
        double sign = SkinsConfig.get().invertCarouselScroll ? -1 : 1;
        double delta = -verticalAmount * 24.0 * SkinsConfig.get().carouselScrollSensitivity * sign;
        this.scrollY = Math.clamp(this.scrollY + delta, 0.0, this.maxScrollY);
        savedScrollY = this.scrollY;
        return true;
    }

    @Override
    public int getCardWidth() {
        return tileW;
    }

    @Override
    public int getCardHeight() {
        return tileH;
    }

    @Override
    protected boolean supportsDragging() {
        return arrangeMode && !isFiltering();
    }

    @Override
    protected AbstractCardWidget<?> widgetFromPreset(SkinPreset preset) {
        return new CompactPresetWidget(this, preset);
    }
}
