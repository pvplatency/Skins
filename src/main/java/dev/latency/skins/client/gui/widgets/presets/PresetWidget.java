package dev.latency.skins.client.gui.widgets.presets;

import com.mojang.blaze3d.platform.InputConstants;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.PresetEditScreen;
import dev.latency.skins.client.gui.carousels.CarouselScreen;
import dev.latency.skins.client.gui.renderer.SkinPreviewRenderer;
import dev.latency.skins.client.preset.SkinPreset;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public abstract class PresetWidget<S extends CarouselScreen> extends AbstractCardWidget<S> {
    protected static final int FRAME_IDLE = 0xFF3A3A3A;
    protected static final int FRAME_HOVER = 0xFF9E9E9E;
    protected static final int FRAME_SELECTED = 0xFFFFFFFF;
    protected static final int FRAME_EQUIPPED = 0xFFD4A017;
    protected static final int BG_IDLE = 0x45000000;
    protected static final int BG_SELECTED = 0x6E000000;

    protected final SkinPreset skinPreset;
    private final SkinPreviewRenderer renderer;
    protected Button editButton;
    protected Button copyButton;
    protected Button deleteButton;
    protected double scaleFactor;
    private boolean selected;

    public PresetWidget(S parent, SkinPreset skinPreset) {
        this(parent, skinPreset, true);
    }

    public PresetWidget(S parent, SkinPreset skinPreset, boolean showButtons) {
        super(parent.getCardWidth(), parent.getCardHeight(), parent);
        this.skinPreset = skinPreset;
        this.skinPreset.getSkin().getTexture();
        this.renderer = new SkinPreviewRenderer(client);
        this.active = true;

        if (showButtons) {
            this.editButton = Button.builder(
                    Component.translatable("skins.carousel.action.edit"),
                    button -> client/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/new PresetEditScreen(this, this.parent, this.skinPreset))
            ).size(0, 0).build();

            this.copyButton = Button.builder(
                    Component.translatable("skins.carousel.action.copy"),
                    button -> {
                        SkinPreset presetCopy = this.skinPreset.copy();
                        String baseName = this.skinPreset.getName() != null ? this.skinPreset.getName() : "Skin";
                        presetCopy.setName(baseName + " (Copy)");
                        SkinPresetManager.addPreset(presetCopy);
                        this.parent.refresh();
                    }
            ).size(0, 0).build();

            this.deleteButton = Button.builder(
                    Component.translatable("skins.carousel.action.delete"),
                    button -> {
                        ConfirmScreen confirmScreen = new ConfirmScreen(result -> {
                            if (result) {
                                SkinPresetManager.deletePreset(this.skinPreset);
                            }
                            this.parent.refresh();
                            this.client/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/this.parent);
                        }, Component.translatable("skins.carousel.delete.title"),
                                Component.translatable("skins.carousel.delete.message",
                                        this.skinPreset.getName() != null ? this.skinPreset.getName() : Component.translatable("skins.carousel.unnamed").getString()));
                        this.client/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/confirmScreen);
                    }
            ).size(0, 0).build();

            if (SkinPresetManager.getLoadedPresets().size() < 2) {
                this.deleteButton.active = false;
            }

            addChild(deleteButton);
            addChild(editButton);
            addChild(copyButton);
        }
    }

    protected boolean isEquipped() {
        SkinPreset chosen = SkinPresetManager.getChosenPreset();
        return chosen != null && chosen.equals(this.skinPreset);
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        this.active = true;
    }

    @Override
    public void setActive(boolean active) {
        this.selected = active;
        this.active = true;
        for (AbstractWidget child : this.children()) {
            if (child.equals(this.deleteButton) && SkinPresetManager.getLoadedPresets().size() < 2) continue;
            child.active = active;
        }
    }

    @Override
    protected void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        boolean hovered = this.isMouseOver(mouseX, mouseY);
        boolean equipped = isEquipped();
        int border = this.selected ? FRAME_SELECTED : equipped ? FRAME_EQUIPPED : hovered ? FRAME_HOVER : FRAME_IDLE;
        int fill = this.selected ? BG_SELECTED : hovered ? 0x55000000 : BG_IDLE;

        graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), fill);
        graphics.outline(getX(), getY(), getWidth(), getHeight(), border);

        if (equipped) {
            graphics.fill(getX() + getWidth() - 7, getY() + 3, getX() + getWidth() - 3, getY() + 7, FRAME_EQUIPPED);
        }
    }

    @Override
    protected void extractCard(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractCard(graphics, mouseX, mouseY, delta);

        boolean inClip = this.parent.isPointInClip(mouseX, mouseY) && !this.parent.isContextMenuOpen();
        int px = inClip ? mouseX : -1;
        int py = inClip ? mouseY : -1;

        int[] bounds = getPreviewBounds();
        SkinsConfig.SkinRenderStyle renderStyle = SkinsConfig.get().carouselSkinRenderStyle;
        renderer.renderSkinPreview(
                graphics,
                this.skinPreset,
                px, py,
                bounds[0], bounds[1], bounds[2], bounds[3],
                getPreviewScaling(),
                renderStyle,
                false
        );

        renderLabel(graphics);
    }

    protected void renderLabel(GuiGraphicsExtractor graphics) {
        String raw = this.skinPreset.getName() != null && !this.skinPreset.getName().isEmpty()
                ? this.skinPreset.getName()
                : Component.translatable("skins.carousel.unnamed").getString();
        int maxW = Math.max(8, getWidth() - 8);
        String name = this.client.font.width(raw) <= maxW
                ? raw
                : this.client.font.plainSubstrByWidth(raw, Math.max(0, maxW - this.client.font.width("..."))) + "...";
        int textY = getY() + getHeight() - this.client.font.lineHeight - 4;
        graphics.centeredText(this.client.font, name, getX() + getWidth() / 2, textY,
                this.selected ? 0xFFFFFFFF : 0xFFCCCCCC);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!this.parent.isPointInClip(event.x(), event.y())) {
            return false;
        }
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && this.isMouseOver(event.x(), event.y())) {
            int idx = this.parent.carouselWidgets.indexOf(this);
            if (idx >= 0) {
                this.parent.selectIndex(idx);
            }
            this.parent.openContextMenu(this.skinPreset, event.x(), event.y());
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && this.isMouseOver(event.x(), event.y())) {
            int idx = this.parent.carouselWidgets.indexOf(this);
            if (idx >= 0) {
                this.parent.selectIndex(idx);
            }
            if (doubleClick) {
                this.parent.applyPreset(this.skinPreset);
            }
            return true;
        }
        return false;
    }

    protected abstract float getPreviewScaling();

    protected abstract int[] getPreviewBounds();

    public void setScaleFactor(double scaleFactor) {
        this.scaleFactor = scaleFactor;
    }

    public SkinPreset getPreset() {
        return this.skinPreset;
    }

    @Override
    public ScreenRectangle getRectangle() {
        return super.getRectangle();
    }

    @Override
    public void refreshState() {
        super.refreshState();
    }

    @Override
    public boolean isMovable() {
        return true;
    }
}
