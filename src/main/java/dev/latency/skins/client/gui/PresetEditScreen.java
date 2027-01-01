package dev.latency.skins.client.gui;

import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.carousels.CarouselScreen;
import dev.latency.skins.client.gui.renderer.SkinPreviewRenderer;
import dev.latency.skins.client.gui.widgets.presets.PresetWidget;
import dev.latency.skins.client.preset.SkinPreset;
import dev.latency.skins.client.util.KeybindManager;
import dev.latency.skins.client.util.SkinLoader;
import dev.latency.skins.client.util.ValidationUtils;
import dev.latency.skins.util.ToastHelper;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

public class PresetEditScreen extends Screen {
    private static final int HEADER_HEIGHT = 32;
    private static final int FOOTER_HEIGHT = 34;
    private static final int MAX_KEYBIND_ID = 9;
    private static final int BORDER_COLOR = 0xFF3A3A3A;
    private static final int PANEL_BG = 0x45000000;
    private static final int DIVIDER_COLOR = 0x2EFFFFFF;

    private final CarouselScreen parent;
    private final SkinPreset originalPreset;
    private final SkinPreset preset;
    @Nullable
    private final PresetWidget<?> presetWidget;
    private final SkinPreviewRenderer previewRenderer;

    private EditBox nameField;
    private CycleButton<String> modelButton;
    private CycleButton<Integer> hotkeyButton;
    private CycleButton<SkinLoader.SourceType> sourceButton;
    private EditBox sourceField;
    private Button loadButton;
    private Button saveButton;

    private SkinLoader.SourceType sourceType = SkinLoader.SourceType.UNCHANGED;
    private Component errorText = Component.empty();
    private boolean loading = false;
    private boolean inputValid = true;

    private int previewX;
    private int previewY;
    private int previewW;
    private int previewH;
    private int formX;
    private int formW;
    private int halfW;
    private int labelNameY;
    private int labelRowY;
    private int labelSourceY;
    private int errorY;

    public PresetEditScreen(@Nullable PresetWidget<?> presetWidget, CarouselScreen parent, SkinPreset preset) {
        super(Component.translatable("skins.edit.title"));
        this.presetWidget = presetWidget;
        this.preset = preset.copy();
        this.originalPreset = preset;
        this.parent = parent;
        this.previewRenderer = new SkinPreviewRenderer(Minecraft.getInstance());
    }

    @Override
    protected void init() {
        super.init();

        int bodyTop = HEADER_HEIGHT + 12;
        int bodyBottom = this.height - FOOTER_HEIGHT - 10;
        int bodyH = Math.max(150, bodyBottom - bodyTop);

        int contentW = Math.min(this.width - 28, 430);
        int contentX = (this.width - contentW) / 2;

        this.previewW = Math.clamp(contentW / 3, 118, 150);
        this.previewX = contentX;
        this.previewY = bodyTop;
        this.previewH = Math.min(bodyH, 210);

        this.formX = previewX + previewW + 16;
        this.formW = Math.max(160, contentX + contentW - formX);
        this.halfW = (formW - 6) / 2;

        int formH = 122;
        int y = previewY + Math.max(0, (previewH - formH) / 2);

        this.labelNameY = y;
        y += this.font.lineHeight + 3;
        this.nameField = addRenderableWidget(new EditBox(this.font, formX, y, formW, 20, Component.translatable("skins.edit.name_label")));
        this.nameField.setMaxLength(128);
        this.nameField.setValue(this.preset.getName() != null ? this.preset.getName() : "");
        this.nameField.setResponder(val -> {
            this.preset.setName(val);
            updateSaveButton();
        });
        y += 28;

        this.labelRowY = y;
        y += this.font.lineHeight + 3;
        this.modelButton = addRenderableWidget(
                CycleButton.<String>builder(
                                val -> Component.translatable("slim".equalsIgnoreCase(val) ? "skins.edit.customize.slim" : "skins.edit.customize.default"),
                                () -> this.preset.getSkin().getModel())
                        .withValues("classic", "slim")
                        .displayOnlyValue()
                        .create(formX, y, halfW, 20, Component.translatable("skins.edit.source.skin_model"), (btn, val) -> {
                            this.preset.getSkin().setModel(val);
                            updateSaveButton();
                        })
        );

        List<Integer> availableIds = new ArrayList<>();
        availableIds.add(-1);
        List<Integer> usedIds = SkinPresetManager.getLoadedPresets().stream()
                .filter(p -> p != this.originalPreset && p != this.preset && p.getKeybindId() >= 0)
                .map(SkinPreset::getKeybindId)
                .toList();
        for (int i = 1; i <= MAX_KEYBIND_ID; i++) {
            if (!usedIds.contains(i)) {
                availableIds.add(i);
            }
        }
        if (this.preset.getKeybindId() > 0 && !availableIds.contains(this.preset.getKeybindId())) {
            availableIds.add(this.preset.getKeybindId());
        }
        availableIds.sort(Integer::compare);
        int currentId = availableIds.contains(this.preset.getKeybindId()) ? this.preset.getKeybindId() : -1;

        this.hotkeyButton = addRenderableWidget(
                CycleButton.<Integer>builder(this::formatHotkey, () -> currentId)
                        .withValues(availableIds)
                        .displayOnlyValue()
                        .create(formX + halfW + 6, y, formW - halfW - 6, 20, Component.translatable("skins.edit.customize.keybind_id"), (btn, val) -> {
                            this.preset.setKeybindId(val);
                            updateSaveButton();
                        })
        );
        y += 28;

        this.labelSourceY = y;
        y += this.font.lineHeight + 3;
        this.sourceButton = addRenderableWidget(
                CycleButton.<SkinLoader.SourceType>builder(
                                type -> Component.translatable(type.getTranslationKey()),
                                () -> this.sourceType)
                        .withValues(Arrays.stream(SkinLoader.SourceType.values()).toList())
                        .displayOnlyValue()
                        .create(formX, y, formW, 20, Component.translatable("skins.edit.source.cycle_prefix"), (btn, value) -> {
                            this.sourceType = value;
                            this.errorText = Component.empty();
                            validateSource();
                        })
        );
        y += 25;

        int loadW = Math.max(46, this.font.width(Component.translatable("skins.edit.source.load_skin")) + 14);
        this.sourceField = addRenderableWidget(new EditBox(this.font, formX, y, formW - loadW - 4, 20, Component.empty()));
        this.sourceField.setMaxLength(2048);
        this.sourceField.setResponder(str -> validateSource());

        this.loadButton = addRenderableWidget(Button.builder(
                        Component.translatable("skins.edit.source.load_skin"),
                        btn -> {
                            if (this.sourceType != SkinLoader.SourceType.UNCHANGED) {
                                loadSkin();
                            }
                        })
                .bounds(formX + formW - loadW, y, loadW, 20)
                .build());
        y += 24;
        this.errorY = y;

        int footerY = this.height - FOOTER_HEIGHT + 7;
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, btn -> onClose())
                .bounds(this.width / 2 - 104, footerY, 100, 20)
                .build());
        this.saveButton = addRenderableWidget(Button.builder(Component.translatable("skins.edit.save"), btn -> {
            saveChanges();
            parent.hasEditedPreset = true;
            onClose();
        }).bounds(this.width / 2 + 4, footerY, 100, 20).build());

        validateSource();
        updateSaveButton();
    }

    private Component formatHotkey(int keybindId) {
        if (keybindId < 1 || KeybindManager.presetKeybindings == null || keybindId > KeybindManager.presetKeybindings.length) {
            return Component.translatable("skins.edit.customize.keybind_id.none");
        }
        return Component.translatable("skins.edit.customize.keybind_id.bound",
                String.valueOf(keybindId),
                Component.keybind(KeybindManager.presetKeybindings[keybindId - 1].getName()));
    }

    private void validateSource() {
        boolean showInput = this.sourceType != SkinLoader.SourceType.UNCHANGED;
        boolean valid = true;

        if (showInput) {
            String input = this.sourceField.getValue();
            valid = switch (this.sourceType) {
                case URL -> ValidationUtils.isValidUrl(input);
                case FILE -> ValidationUtils.isValidPngFilePath(input);
                case RESOURCE_LOCATION -> ValidationUtils.isValidIdentifier(input, this.minecraft);
                case USERNAME -> ValidationUtils.isValidUsername(input);
                case UUID -> ValidationUtils.isValidUUID(input);
                default -> false;
            };
            this.errorText = valid ? Component.empty() : Component.translatable(this.sourceType.getInvalidInputTranslationKey());
        } else {
            this.errorText = Component.empty();
        }

        this.inputValid = valid;
        this.sourceField.setVisible(showInput);
        //? if >=26.4 {
        this.loadButton.setVisible(showInput);
        //?} else {
        /*this.loadButton.visible = showInput;
        *///?}
        this.loadButton.active = showInput && valid && !this.loading;
    }

    private void loadSkin() {
        this.loading = true;
        this.loadButton.active = false;
        String input = this.sourceField.getValue();
        String model = this.modelButton.getValue();
        CompletableFuture<Void> future = SkinLoader.loadSkin(this.sourceType, input, model, this.preset);
        future.whenComplete((v, e) -> {
            this.loading = false;
            if (this.minecraft != null) {
                this.minecraft.execute(() -> {
                    if (e != null) {
                        this.inputValid = false;
                        String msg = e.getCause() != null && e.getCause().getMessage() != null
                                ? e.getCause().getMessage()
                                : e.getMessage();
                        this.errorText = Component.literal(msg != null && !msg.isBlank() ? msg : "Failed to load skin");
                        if (this.loadButton != null) {
                            this.loadButton.active = true;
                        }
                    } else {
                        validateSource();
                    }
                    updateSaveButton();
                });
            }
        });
    }

    private void updateSaveButton() {
        if (this.saveButton != null) {
            this.saveButton.active = !this.preset.equals(this.originalPreset);
        }
    }

    private void saveChanges() {
        this.originalPreset.copyFrom(this.preset);
        SkinPresetManager.saveSkinToConfig(this.originalPreset);
        SkinPresetManager.savePresets();
    }

    //? if <1.21.4 {
    /*@Override
    public void filesDragged(List<Path> paths) {
    *///?} else {
    @Override
    public void onFilesDrop(List<Path> paths) {
        //?}
        if (paths.isEmpty()) return;
        Path first = paths.getFirst();
        if (ValidationUtils.isValidPngFilePath(first.toString())) {
            this.sourceType = SkinLoader.SourceType.FILE;
            this.sourceButton.setValue(this.sourceType);
            this.sourceField.setValue(first.toString());
            validateSource();
            loadSkin();
        } else {
            ToastHelper.showToast("skins.invalid_dropped_file");
        }
    }

    //? if >=26.4 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
    //?} else {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
    *///?}
        graphics.fill(0, HEADER_HEIGHT, this.width, HEADER_HEIGHT + 1, DIVIDER_COLOR);
        graphics.fill(0, this.height - FOOTER_HEIGHT, this.width, this.height - FOOTER_HEIGHT + 1, DIVIDER_COLOR);

        int titleY = (HEADER_HEIGHT - this.font.lineHeight) / 2;
        graphics.centeredText(this.font, this.getTitle(), this.width / 2, titleY, 0xFFFFFFFF);

        graphics.fill(previewX, previewY, previewX + previewW, previewY + previewH, PANEL_BG);
        graphics.outline(previewX, previewY, previewW, previewH, BORDER_COLOR);

        previewRenderer.renderSkinPreview(
                graphics,
                this.preset,
                mouseX, mouseY,
                previewX + 8, previewY + 8,
                previewX + previewW - 8, previewY + previewH - 8,
                0.56f,
                SkinsConfig.get().presetEditScreenRenderStyle,
                this.loading);

        Component dropHint = Component.translatable("skins.edit.drag_and_drop");
        int hintY = previewY + previewH + 6;
        if (hintY + this.font.lineHeight < this.height - FOOTER_HEIGHT) {
            graphics.centeredText(this.font, dropHint, previewX + previewW / 2, hintY, 0xFF9A9A9A);
        }

        graphics.text(this.font, Component.translatable("skins.edit.name_label"), formX, labelNameY, 0xFFDDDDDD);
        graphics.text(this.font, Component.translatable("skins.edit.source.skin_model"), formX, labelRowY, 0xFFDDDDDD);
        graphics.text(this.font, Component.translatable("skins.edit.customize.keybind_id"), formX + halfW + 6, labelRowY, 0xFFDDDDDD);
        graphics.text(this.font, Component.translatable("skins.edit.source.title"), formX, labelSourceY, 0xFFDDDDDD);

        if (!this.inputValid && !this.errorText.getString().isEmpty()) {
            int ey = errorY;
            for (FormattedCharSequence line : this.font.split(this.errorText, this.formW)) {
                graphics.text(this.font, line, formX, ey, 0xFFE57373);
                ey += this.font.lineHeight + 2;
            }
        }

        //? if >=26.4 {
        super.extractRenderState(graphics);
        //?} else {
        /*super.extractRenderState(graphics, mouseX, mouseY, delta);
        *///?}
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if ((event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER)
                && this.sourceField != null
                && this.sourceField.isFocused()
                && this.sourceType != SkinLoader.SourceType.UNCHANGED
                && this.inputValid
                && !this.loading) {
            loadSkin();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        parent.refresh();
        this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/parent);
    }
}
