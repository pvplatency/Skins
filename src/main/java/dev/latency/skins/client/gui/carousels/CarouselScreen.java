package dev.latency.skins.client.gui.carousels;

import dev.latency.skins.Skins;
import dev.latency.skins.client.config.CarouselView;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.GeneratedScreens;
import dev.latency.skins.client.gui.PresetEditScreen;
import dev.latency.skins.client.gui.renderer.SkinPreviewRenderer;
import dev.latency.skins.client.gui.widgets.presets.AbstractCardWidget;
import dev.latency.skins.client.gui.widgets.presets.AddCardWidget;
import dev.latency.skins.client.gui.widgets.presets.PresetWidget;
import dev.latency.skins.client.preset.SkinPreset;
import dev.latency.skins.client.skin.FileSkin;
import dev.latency.skins.client.skin.Skin;
import dev.latency.skins.client.util.ValidationUtils;
import dev.latency.skins.networking.ClientSkinHandling;
import dev.latency.skins.util.ToastHelper;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public abstract class CarouselScreen extends Screen {
    public static final double scaleFactor = 1.0D;
    protected static final int HEADER_HEIGHT = 32;
    protected static final int FOOTER_HEIGHT = 32;
    protected static final int OUTER_PAD = 14;
    protected static final int BORDER_IDLE = 0xFF3A3A3A;
    protected static final int BORDER_EQUIPPED = 0xFFD4A017;
    protected static final int PANEL_BG = 0x45000000;
    protected static final int DIVIDER_COLOR = 0x2EFFFFFF;
    protected static final int STATUS_ICON_SIZE = 10;
    protected static final Identifier STATUS_UPLOADED_SPRITE = Skins.id("status/uploaded");
    protected static final Identifier STATUS_LOCAL_SPRITE = Skins.id("status/local");

    public final Screen parent;
    public final CarouselView viewType;
    public final CarouselView nextViewType;
    public boolean hasEditedPreset = false;
    public ArrayList<AbstractCardWidget<?>> carouselWidgets = new ArrayList<>();

    protected final SkinPreviewRenderer previewRenderer;
    protected AddCardWidget addCardWidget;
    protected Button viewButton;
    protected Button settingsButton;
    protected int selectedIndex = -1;

    private static SkinPreset savedSelectedPreset;
    private static SkinPreset lastKnownChosenPreset;

    private SkinPreset contextMenuPreset;
    private int contextMenuX;
    private int contextMenuY;
    private static final int MENU_WIDTH = 76;
    private static final int MENU_ITEM_HEIGHT = 16;
    private static final int MENU_PAD = 2;
    private static final int MENU_ITEM_COUNT = 4;

    public CarouselScreen(Screen parent, CarouselView viewType, CarouselView nextViewType) {
        super(Component.translatable("skins.carousel.title"));
        this.parent = parent;
        this.viewType = viewType;
        this.nextViewType = nextViewType;
        this.previewRenderer = new SkinPreviewRenderer(Minecraft.getInstance());
    }

    @Override
    protected void init() {
        super.init();
        carouselWidgets.clear();

        var loadedPresets = SkinPresetManager.getLoadedPresets();
        for (SkinPreset preset : loadedPresets) {
            carouselWidgets.add(widgetFromPreset(preset));
        }

        this.addCardWidget = new AddCardWidget(this, getCardWidth(), getCardHeight());
        this.addCardWidget.setCallback(this::createNewPreset);
        carouselWidgets.add(this.addCardWidget);

        if (!loadedPresets.isEmpty()) {
            SkinPreset currentChosen = SkinPresetManager.getChosenPreset();
            if (currentChosen != lastKnownChosenPreset) {
                savedSelectedPreset = currentChosen;
                lastKnownChosenPreset = currentChosen;
            }
            if (selectedIndex < 0 || selectedIndex >= loadedPresets.size()) {
                int targetIdx = findPresetIndex(loadedPresets, savedSelectedPreset);
                if (targetIdx < 0) {
                    targetIdx = findPresetIndex(loadedPresets, currentChosen);
                }
                selectedIndex = Math.max(0, targetIdx);
            }
            savedSelectedPreset = loadedPresets.get(selectedIndex);
        } else {
            selectedIndex = 0;
            savedSelectedPreset = null;
        }

        for (AbstractCardWidget<?> card : carouselWidgets) {
            addRenderableWidget(card);
        }

        initHeaderButtons();
        refreshPresetState();
        SkinPresetManager.refreshAccountSkinStatus();
    }

    protected int initHeaderButtons() {
        int y = (HEADER_HEIGHT - 20) / 2;
        int right = this.width - OUTER_PAD;

        Component settingsLabel = Component.translatable("skins.carousel.settings");
        int settingsW = buttonWidthFor(settingsLabel, 56);
        right -= settingsW;
        this.settingsButton = addRenderableWidget(Button.builder(settingsLabel,
                btn -> this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/GeneratedScreens.getConfigScreen(this)))
                .bounds(right, y, settingsW, 20)
                .build());
        right -= 4;

        Component viewLabel = Component.translatable(
                nextViewType == CarouselView.LARGE ? "skins.carousel.view.focus" : "skins.carousel.view.grid"
        );
        int viewW = buttonWidthFor(viewLabel, 44);
        right -= viewW;
        this.viewButton = addRenderableWidget(Button.builder(viewLabel, btn -> {
            SkinsConfig.get().carouselView = nextViewType;
            SkinsConfig.save();
            this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/nextViewType.factory.apply(this.parent));
        }).bounds(right, y, viewW, 20).build());

        return right;
    }

    protected int buttonWidthFor(Component text, int minWidth) {
        return Math.max(minWidth, this.font.width(text) + 14);
    }

    protected int presetCount() {
        return SkinPresetManager.getLoadedPresets().size();
    }

    protected void createNewPreset() {
        SkinPreset created = new SkinPreset(Skin.randomDefaultSkin());
        SkinPresetManager.addPreset(created);
        this.selectedIndex = Math.max(0, SkinPresetManager.getLoadedPresets().size() - 1);
        if (SkinsConfig.get().editNewSkinOnCreate) {
            this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/new PresetEditScreen(null, this, created));
            return;
        }
        refresh();
    }

    private static int findPresetIndex(List<SkinPreset> presets, SkinPreset target) {
        if (target == null) return -1;
        for (int i = 0; i < presets.size(); i++) {
            if (presets.get(i) == target) return i;
        }
        return presets.indexOf(target);
    }

    public void selectIndex(int index) {
        int count = presetCount();
        if (count == 0) {
            this.selectedIndex = 0;
            savedSelectedPreset = null;
            return;
        }
        this.selectedIndex = Math.clamp(index, 0, count - 1);
        savedSelectedPreset = SkinPresetManager.getLoadedPresets().get(this.selectedIndex);
        onSelectionChanged();
    }

    public void setCardIndex(double index) {
        selectIndex((int) Math.round(index));
    }

    protected void onSelectionChanged() {
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public Optional<SkinPreset> getSelectedPreset() {
        return getPresetWidget(selectedIndex).map(PresetWidget::getPreset);
    }

    public void applySelectedPreset() {
        getSelectedPreset().ifPresent(preset -> {
            SkinPresetManager.setChosenPreset(preset, this.hasEditedPreset);
            SkinPresetManager.savePresets();
            handleCloseBehaviour();
        });
    }

    public void applyPreset(SkinPreset preset) {
        SkinPresetManager.setChosenPreset(preset, this.hasEditedPreset);
        SkinPresetManager.savePresets();
        handleCloseBehaviour();
    }

    public void editSelectedPreset() {
        getPresetWidget(selectedIndex).ifPresent(widget ->
                this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/new PresetEditScreen(widget, this, widget.getPreset()))
        );
    }

    public void copySelectedPreset() {
        getSelectedPreset().ifPresent(preset -> {
            SkinPreset copy = preset.copy();
            String baseName = preset.getName() != null ? preset.getName() : Component.translatable("skins.carousel.unnamed").getString();
            copy.setName(baseName + " (Copy)");
            SkinPresetManager.addPreset(copy);
            this.selectedIndex = Math.max(0, SkinPresetManager.getLoadedPresets().size() - 1);
            refresh();
        });
    }

    public void deleteSelectedPreset() {
        if (SkinPresetManager.getLoadedPresets().size() < 2) return;
        getSelectedPreset().ifPresent(preset -> {
            ConfirmScreen confirm = new ConfirmScreen(result -> {
                if (result) {
                    SkinPresetManager.deletePreset(preset);
                    int count = SkinPresetManager.getLoadedPresets().size();
                    this.selectedIndex = Math.max(0, Math.min(this.selectedIndex, count - 1));
                }
                refresh();
                this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/this);
            }, Component.translatable("skins.carousel.delete.title"),
                    Component.translatable("skins.carousel.delete.message",
                            preset.getName() != null ? preset.getName() : Component.translatable("skins.carousel.unnamed").getString()));
            this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/confirm);
        });
    }

    public void handleCloseBehaviour() {
        if (ClientSkinHandling.consumeReconnectPrompt()) {
            this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/GeneratedScreens.getReconnectScreen(this.parent));
        } else {
            this.onClose();
        }
    }

    @Override
    public void onClose() {
        this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/parent);
        SkinPresetManager.getLoadedPresets().forEach(SkinPresetManager::saveSkinToConfig);
        SkinPresetManager.savePresets();
    }

    protected void renderChrome(GuiGraphicsExtractor graphics) {
        graphics.fill(0, HEADER_HEIGHT, this.width, HEADER_HEIGHT + 1, DIVIDER_COLOR);
        graphics.fill(0, this.height - FOOTER_HEIGHT, this.width, this.height - FOOTER_HEIGHT + 1, DIVIDER_COLOR);
        int titleY = (HEADER_HEIGHT - this.font.lineHeight) / 2;
        graphics.text(this.font, this.getTitle(), OUTER_PAD, titleY, 0xFFFFFFFF);
    }

    protected String trimText(String text, int maxWidth) {
        if (text == null || text.isEmpty()) {
            return Component.translatable("skins.carousel.unnamed").getString();
        }
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        String suffix = "...";
        int available = Math.max(0, maxWidth - this.font.width(suffix));
        return this.font.plainSubstrByWidth(text, available) + suffix;
    }

    protected String presetModelLabel(SkinPreset preset) {
        return preset.getSkin().getModel().equalsIgnoreCase("slim")
                ? Component.translatable("skins.edit.customize.slim").getString()
                : Component.translatable("skins.edit.customize.default").getString();
    }

    public boolean isPointInClip(double x, double y) {
        return true;
    }

    protected void renderUploadStatus(GuiGraphicsExtractor graphics, SkinPreset preset, int x, int y, int mouseX, int mouseY) {
        if (preset == null || !preset.equals(SkinPresetManager.getChosenPreset())) {
            return;
        }
        boolean uploaded = SkinPresetManager.isUploaded(preset);
        Identifier sprite = uploaded ? STATUS_UPLOADED_SPRITE : STATUS_LOCAL_SPRITE;
        graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, STATUS_ICON_SIZE, STATUS_ICON_SIZE);

        if (mouseX >= x && mouseX < x + STATUS_ICON_SIZE && mouseY >= y && mouseY < y + STATUS_ICON_SIZE) {
            Component tip = Component.translatable(uploaded ? "skins.carousel.status.uploaded" : "skins.carousel.status.local");
            int tipW = this.font.width(tip) + 8;
            int tipH = this.font.lineHeight + 6;
            int tx = Math.clamp(mouseX + 8, 2, Math.max(2, this.width - tipW - 2));
            int ty = Math.clamp(mouseY - tipH - 2, 2, Math.max(2, this.height - tipH - 2));
            graphics.fill(tx, ty, tx + tipW, ty + tipH, 0xE6141414);
            graphics.outline(tx, ty, tipW, tipH, 0xFF666666);
            graphics.text(this.font, tip, tx + 4, ty + 3, 0xFFFFFFFF);
        }
    }

    public void openContextMenu(SkinPreset preset, double mouseX, double mouseY) {
        int menuH = MENU_ITEM_COUNT * MENU_ITEM_HEIGHT + MENU_PAD * 2;
        this.contextMenuPreset = preset;
        this.contextMenuX = Math.clamp((int) mouseX, 2, Math.max(2, this.width - MENU_WIDTH - 2));
        this.contextMenuY = Math.clamp((int) mouseY, 2, Math.max(2, this.height - menuH - 2));
    }

    public void closeContextMenu() {
        this.contextMenuPreset = null;
    }

    public boolean isContextMenuOpen() {
        return this.contextMenuPreset != null;
    }

    protected void renderContextMenu(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.contextMenuPreset == null) return;
        int menuH = MENU_ITEM_COUNT * MENU_ITEM_HEIGHT + MENU_PAD * 2;
        int x = this.contextMenuX;
        int y = this.contextMenuY;
        boolean canDelete = SkinPresetManager.getLoadedPresets().size() >= 2;

        graphics.fill(x, y, x + MENU_WIDTH, y + menuH, 0xE6141414);
        graphics.outline(x, y, MENU_WIDTH, menuH, 0xFF666666);

        Component[] labels = {
                Component.translatable("skins.carousel.action.apply"),
                Component.translatable("skins.carousel.action.edit"),
                Component.translatable("skins.carousel.action.copy"),
                Component.translatable("skins.carousel.action.delete")
        };

        for (int i = 0; i < MENU_ITEM_COUNT; i++) {
            int iy = y + MENU_PAD + i * MENU_ITEM_HEIGHT;
            boolean enabled = i != 3 || canDelete;
            boolean hovered = enabled && mouseX >= x + 1 && mouseX < x + MENU_WIDTH - 1 && mouseY >= iy && mouseY < iy + MENU_ITEM_HEIGHT;
            if (hovered) {
                graphics.fill(x + 1, iy, x + MENU_WIDTH - 1, iy + MENU_ITEM_HEIGHT, 0x2EFFFFFF);
            }
            int color;
            if (!enabled) {
                color = 0xFF666666;
            } else if (i == 3) {
                color = 0xFFE57373;
            } else {
                color = 0xFFFFFFFF;
            }
            graphics.text(this.font, labels[i], x + 7, iy + (MENU_ITEM_HEIGHT - this.font.lineHeight) / 2, color);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.contextMenuPreset != null) {
            int menuH = MENU_ITEM_COUNT * MENU_ITEM_HEIGHT + MENU_PAD * 2;
            double mx = event.x();
            double my = event.y();
            if (mx >= contextMenuX && mx < contextMenuX + MENU_WIDTH && my >= contextMenuY && my < contextMenuY + menuH) {
                int item = (int) ((my - contextMenuY - MENU_PAD) / MENU_ITEM_HEIGHT);
                SkinPreset target = this.contextMenuPreset;
                closeContextMenu();
                int idx = SkinPresetManager.getLoadedPresets().indexOf(target);
                if (idx >= 0) {
                    selectIndex(idx);
                }
                if (item == 0) {
                    applyPreset(target);
                } else if (item == 1) {
                    editSelectedPreset();
                } else if (item == 2) {
                    copySelectedPreset();
                } else if (item == 3 && SkinPresetManager.getLoadedPresets().size() >= 2) {
                    deleteSelectedPreset();
                }
                return true;
            }
            closeContextMenu();
            if (event.button() != InputConstants.MOUSE_BUTTON_RIGHT) {
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.contextMenuPreset != null && event.key() == InputConstants.KEY_ESCAPE) {
            closeContextMenu();
            return true;
        }
        return super.keyPressed(event);
    }

    private static String deriveSkinName(Path path) {
        String filename = path.getFileName() != null ? path.getFileName().toString() : "Unnamed Skin";
        int dot = filename.lastIndexOf('.');
        String base = dot > 0 ? filename.substring(0, dot) : filename;
        base = base.trim();
        return base.isEmpty() ? "Unnamed Skin" : base;
    }

    //? if <1.21.4 {
    /*@Override
    public void filesDragged(List<Path> paths) {
    *///?} else {
    @Override
    public void onFilesDrop(List<Path> paths) {
    //?}
        if (paths == null || paths.isEmpty()) return;
        int added = 0;
        SkinPreset lastCreated = null;
        for (Path path : paths) {
            if (path == null || !ValidationUtils.isValidPngFilePath(path.toString())) continue;
            SkinPreset created = new SkinPreset(new FileSkin(path, "classic"), deriveSkinName(path));
            SkinPresetManager.addPreset(created);
            SkinPresetManager.saveSkinToConfig(created);
            lastCreated = created;
            added++;
        }
        if (added == 0) {
            ToastHelper.showToast("skins.invalid_dropped_file");
            return;
        }
        this.selectedIndex = Math.max(0, SkinPresetManager.getLoadedPresets().size() - 1);
        SkinPresetManager.savePresets();
        if (added == 1 && SkinsConfig.get().editNewSkinOnCreate && lastCreated != null) {
            this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/new PresetEditScreen(null, this, lastCreated));
            return;
        }
        refresh();
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        carouselWidgets.forEach(widget -> widget.setCardDragging(false));
        return super.mouseReleased(event);
    }

    public abstract int getCardWidth();

    public abstract int getCardHeight();

    public int getCardGap() {
        return 8;
    }

    protected boolean supportsDragging() {
        return false;
    }

    protected abstract AbstractCardWidget<?> widgetFromPreset(SkinPreset preset);

    public AbstractCardWidget<?> loadPreset(SkinPreset preset) {
        var widget = widgetFromPreset(preset);
        int insertAt = Math.max(0, carouselWidgets.size() - 1);
        carouselWidgets.add(insertAt, widget);
        refreshPresetState();
        return widget;
    }

    public void swapPresets(int index1, int index2) {
        int count = presetCount();
        if (index1 < 0 || index2 < 0 || index1 >= count || index2 >= count) {
            return;
        }
        carouselWidgets.get(index1).refreshLastPosition();
        carouselWidgets.get(index2).refreshLastPosition();
        Collections.swap(carouselWidgets, index1, index2);
        SkinPresetManager.swapPresets(index1, index2);
        if (selectedIndex == index1) {
            selectedIndex = index2;
        } else if (selectedIndex == index2) {
            selectedIndex = index1;
        }
        refreshPresetState();
    }

    public Optional<PresetWidget<?>> getPresetWidget(int index) {
        if (index < 0 || index >= carouselWidgets.size()) {
            return Optional.empty();
        }
        return Optional.ofNullable(carouselWidgets.get(index))
                .filter(widget -> widget instanceof PresetWidget<?>)
                .map(widget -> (PresetWidget<?>) widget);
    }

    public void refreshPresetState() {
        carouselWidgets.forEach(AbstractCardWidget::refreshState);
    }

    public void scrollCarousel(double amount, boolean wrapAround) {
        int count = presetCount();
        if (count == 0) return;
        int next = selectedIndex + (int) Math.round(amount);
        if (wrapAround) {
            next = (next % count + count) % count;
        } else {
            next = Math.clamp(next, 0, count - 1);
        }
        selectIndex(next);
    }

    public void snapCarousel() {
        selectIndex(selectedIndex);
    }

    public void refresh() {
        this.clearWidgets();
        this.init();
        Minecraft.getInstance()/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/this);
    }
}
