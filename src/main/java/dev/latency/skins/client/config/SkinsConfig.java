package dev.latency.skins.client.config;

import com.google.gson.GsonBuilder;
import dev.latency.skins.Skins;
import dev.isxander.yacl3.api.*;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.FloatSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import static net.minecraft.network.chat.Component.translatable;

public class SkinsConfig {
    private static final Path CONFIG_FILE_PATH = Skins.DATA_DIR.resolve("config.json");
    private static final ConfigClassHandler<SkinsConfig> HANDLER = ConfigClassHandler.
            createBuilder(SkinsConfig.class)
            .id(Identifier.fromNamespaceAndPath("skins", "skins"))
            .serializer(config -> GsonConfigSerializerBuilder.create(config)
                    .setPath(CONFIG_FILE_PATH)
                    .appendGsonBuilder(GsonBuilder::setPrettyPrinting)
                    .build())
            .build();
    @SerialEntry
    public boolean enableMultiAccountSupport = false;
    @SerialEntry
    public boolean disableReconnectToast = false;
    @SerialEntry
    public boolean disableOfflineToast = false;
    @SerialEntry
    public boolean disableAPIUpload = false;
    @SerialEntry
    public boolean displayInPauseMenu = true;
    @SerialEntry
    public boolean displayInTitleScreen = true;
    @SerialEntry
    public boolean showSkinPreview = true;
    @SerialEntry
    public boolean showPreviewButton = true;
    @SerialEntry
    public boolean showTitleIconButton = true;
    @SerialEntry
    public boolean editNewSkinOnCreate = true;
    @SerialEntry
    public float carouselScrollSensitivity = 1.0f;
    @SerialEntry
    public boolean invertCarouselScroll = false;
    @SerialEntry
    public boolean invertCarouselHorizontalScroll = false;
    @SerialEntry
    public SkinRenderStyle widgetSkinRenderStyle = SkinRenderStyle.CURSOR;
    @SerialEntry
    public SkinRenderStyle carouselSkinRenderStyle = SkinRenderStyle.ROTATION;
    @SerialEntry
    public SkinRenderStyle presetEditScreenRenderStyle = SkinRenderStyle.ROTATION;
    @SerialEntry
    public float rotationMultiplier = 1.0f;
    @SerialEntry
    public boolean showCapeInPreview = false;
    @SerialEntry
    public CarouselView carouselView = CarouselView.COMPACT;
    @SerialEntry
    public boolean welcomeGuideShown = false;
    @SerialEntry
    // uses the imb11 proxy for mojang skin uploads and server hot-swaps, not just client-side
    public String mineskinProxyDomain = "skinshuffle.imb11.dev";
    @SerialEntry
    public boolean playKeybindSoundEffect = true;

    public static SkinsConfig get() {
        return HANDLER.instance();
    }

    public static void save() {
        HANDLER.save();
    }

    public static void load() {
        HANDLER.load();
    }

    public static YetAnotherConfigLib getInstance() {
        return YetAnotherConfigLib.create(HANDLER,
                (defaults, config, builder) -> {
                    var titleIcon = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.ui.title_icon.name"))
                            .description(OptionDescription.of(translatable("skins.config.ui.title_icon.description")))
                            .binding(defaults.showTitleIconButton, () -> config.showTitleIconButton, val -> config.showTitleIconButton = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var titleWidget = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.ui.title_widget.name"))
                            .description(OptionDescription.of(translatable("skins.config.ui.title_widget.description")))
                            .binding(defaults.displayInTitleScreen, () -> config.displayInTitleScreen, val -> config.displayInTitleScreen = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var pauseWidget = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.ui.pause_widget.name"))
                            .description(OptionDescription.of(translatable("skins.config.ui.pause_widget.description")))
                            .binding(defaults.displayInPauseMenu, () -> config.displayInPauseMenu, val -> config.displayInPauseMenu = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var playerPreview = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.ui.player_preview.name"))
                            .description(OptionDescription.of(translatable("skins.config.ui.player_preview.description")))
                            .binding(defaults.showSkinPreview, () -> config.showSkinPreview, val -> config.showSkinPreview = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var editNewSkin = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.ui.edit_new_skin.name"))
                            .description(OptionDescription.of(translatable("skins.config.ui.edit_new_skin.description")))
                            .binding(defaults.editNewSkinOnCreate, () -> config.editNewSkinOnCreate, val -> config.editNewSkinOnCreate = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var previewButton = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.ui.preview_button.name"))
                            .description(OptionDescription.of(translatable("skins.config.ui.preview_button.description")))
                            .binding(defaults.showPreviewButton, () -> config.showPreviewButton, val -> config.showPreviewButton = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var scrollSpeed = Option.<Float>createBuilder()
                            .name(translatable("skins.config.controls.scroll_speed.name"))
                            .description(OptionDescription.of(translatable("skins.config.controls.scroll_speed.description")))
                            .binding(defaults.carouselScrollSensitivity, () -> config.carouselScrollSensitivity, val -> config.carouselScrollSensitivity = val)
                            .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0.1f, 5f).step(0.1f))
                            .build();

                    var reverseScroll = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.controls.reverse_scroll.name"))
                            .description(OptionDescription.of(translatable("skins.config.controls.reverse_scroll.description")))
                            .binding(defaults.invertCarouselScroll, () -> config.invertCarouselScroll, val -> config.invertCarouselScroll = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var reverseSideScroll = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.controls.reverse_side_scroll.name"))
                            .description(OptionDescription.of(translatable("skins.config.controls.reverse_side_scroll.description")))
                            .binding(defaults.invertCarouselHorizontalScroll, () -> config.invertCarouselHorizontalScroll, val -> config.invertCarouselHorizontalScroll = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var hotkeySound = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.controls.hotkey_sound.name"))
                            .description(OptionDescription.of(translatable("skins.config.controls.hotkey_sound.description")))
                            .binding(defaults.playKeybindSoundEffect, () -> config.playKeybindSoundEffect, val -> config.playKeybindSoundEffect = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var widgetStyle = Option.<SkinRenderStyle>createBuilder()
                            .name(translatable("skins.config.previews.widget_style.name"))
                            .description(OptionDescription.createBuilder()
                                    .text(translatable("skins.config.previews.widget_style.description"), translatable("skins.config.previews.style_help"))
                                    .build())
                            .binding(defaults.widgetSkinRenderStyle, () -> config.widgetSkinRenderStyle, val -> config.widgetSkinRenderStyle = val)
                            .controller(opt -> EnumControllerBuilder.create(opt)
                                    .enumClass(SkinRenderStyle.class)
                                    .valueFormatter(style -> Component.translatable("skins.config.previews.style." + style.name().toLowerCase())))
                            .build();

                    var browserStyle = Option.<SkinRenderStyle>createBuilder()
                            .name(translatable("skins.config.previews.browser_style.name"))
                            .description(OptionDescription.createBuilder()
                                    .text(translatable("skins.config.previews.browser_style.description"), translatable("skins.config.previews.style_help"))
                                    .build())
                            .binding(defaults.carouselSkinRenderStyle, () -> config.carouselSkinRenderStyle, val -> config.carouselSkinRenderStyle = val)
                            .controller(opt -> EnumControllerBuilder.create(opt)
                                    .enumClass(SkinRenderStyle.class)
                                    .valueFormatter(style -> Component.translatable("skins.config.previews.style." + style.name().toLowerCase())))
                            .build();

                    var editorStyle = Option.<SkinRenderStyle>createBuilder()
                            .name(translatable("skins.config.previews.editor_style.name"))
                            .description(OptionDescription.createBuilder()
                                    .text(translatable("skins.config.previews.editor_style.description"), translatable("skins.config.previews.style_help"))
                                    .build())
                            .binding(defaults.presetEditScreenRenderStyle, () -> config.presetEditScreenRenderStyle, val -> config.presetEditScreenRenderStyle = val)
                            .controller(opt -> EnumControllerBuilder.create(opt)
                                    .enumClass(SkinRenderStyle.class)
                                    .valueFormatter(style -> Component.translatable("skins.config.previews.style." + style.name().toLowerCase())))
                            .build();

                    var spinSpeed = Option.<Float>createBuilder()
                            .name(translatable("skins.config.previews.spin_speed.name"))
                            .description(OptionDescription.of(translatable("skins.config.previews.spin_speed.description")))
                            .binding(defaults.rotationMultiplier, () -> config.rotationMultiplier, val -> config.rotationMultiplier = val)
                            .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0f, 5f).step(0.5f))
                            .build();

                    var previewCape = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.previews.preview_cape.name"))
                            .description(OptionDescription.of(translatable("skins.config.previews.preview_cape.description")))
                            .binding(defaults.showCapeInPreview, () -> config.showCapeInPreview, val -> config.showCapeInPreview = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var perAccount = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.system.per_account.name"))
                            .description(OptionDescription.of(translatable("skins.config.system.per_account.description")))
                            .binding(defaults.enableMultiAccountSupport, () -> config.enableMultiAccountSupport, val -> config.enableMultiAccountSupport = val)
                            .flag(OptionFlag.GAME_RESTART)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var localOnly = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.system.local_only.name"))
                            .description(OptionDescription.of(translatable("skins.config.system.local_only.description")))
                            .binding(defaults.disableAPIUpload, () -> config.disableAPIUpload, val -> config.disableAPIUpload = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var hideRejoin = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.system.hide_rejoin.name"))
                            .description(OptionDescription.of(translatable("skins.config.system.hide_rejoin.description")))
                            .binding(defaults.disableReconnectToast, () -> config.disableReconnectToast, val -> config.disableReconnectToast = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    var hideOffline = Option.<Boolean>createBuilder()
                            .name(translatable("skins.config.system.hide_offline.name"))
                            .description(OptionDescription.of(translatable("skins.config.system.hide_offline.description")))
                            .binding(defaults.disableOfflineToast, () -> config.disableOfflineToast, val -> config.disableOfflineToast = val)
                            .controller(TickBoxControllerBuilder::create)
                            .build();

                    return builder
                            .title(translatable("skins.config.title"))
                            .category(ConfigCategory.createBuilder()
                                    .name(translatable("skins.config.ui.title"))
                                    .tooltip(translatable("skins.config.ui.description"))
                                    .group(OptionGroup.createBuilder()
                                            .name(translatable("skins.config.ui.menus.title"))
                                            .options(List.of(titleIcon, titleWidget, pauseWidget, editNewSkin))
                                            .build())
                                    .group(OptionGroup.createBuilder()
                                            .name(translatable("skins.config.ui.widget_parts.title"))
                                            .options(List.of(playerPreview, previewButton))
                                            .build())
                                    .build())
                            .category(ConfigCategory.createBuilder()
                                    .name(translatable("skins.config.controls.title"))
                                    .tooltip(translatable("skins.config.controls.description"))
                                    .group(OptionGroup.createBuilder()
                                            .name(translatable("skins.config.controls.scrolling.title"))
                                            .options(List.of(scrollSpeed, reverseScroll, reverseSideScroll))
                                            .build())
                                    .group(OptionGroup.createBuilder()
                                            .name(translatable("skins.config.controls.audio.title"))
                                            .options(List.of(hotkeySound))
                                            .build())
                                    .build())
                            .category(ConfigCategory.createBuilder()
                                    .name(translatable("skins.config.previews.title"))
                                    .tooltip(translatable("skins.config.previews.description"))
                                    .group(OptionGroup.createBuilder()
                                            .name(translatable("skins.config.previews.motion.title"))
                                            .options(List.of(widgetStyle, browserStyle, editorStyle, spinSpeed))
                                            .build())
                                    .group(OptionGroup.createBuilder()
                                            .name(translatable("skins.config.previews.extras.title"))
                                            .options(List.of(previewCape))
                                            .build())
                                    .build())
                            .category(ConfigCategory.createBuilder()
                                    .name(translatable("skins.config.system.title"))
                                    .tooltip(translatable("skins.config.system.description"))
                                    .group(OptionGroup.createBuilder()
                                            .name(translatable("skins.config.system.storage.title"))
                                            .options(List.of(perAccount, localOnly))
                                            .build())
                                    .group(OptionGroup.createBuilder()
                                            .name(translatable("skins.config.system.alerts.title"))
                                            .options(List.of(hideRejoin, hideOffline))
                                            .build())
                                    .build())
                            .save(() -> {
                                HANDLER.save();

                                if (HANDLER.instance().enableMultiAccountSupport) {
                                    var path = SkinPresetManager.getAccountPresetsPath(Minecraft.getInstance().getGameProfile().name());
                                    if (!Files.exists(path)) {
                                        try {
                                            Files.copy(SkinPresetManager.getGlobalPresetsPath(), path);
                                        } catch (IOException e) {
                                            Skins.LOGGER.info("Failed to copy existing presets to the new account presets file.");
                                        }
                                    }
                                }
                            });
                }
        );
    }

    public enum SkinRenderStyle {
        ROTATION,
        CURSOR
    }
}
