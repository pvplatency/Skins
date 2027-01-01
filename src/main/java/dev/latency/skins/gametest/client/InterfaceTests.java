package dev.latency.skins.gametest.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.latency.skins.client.config.CarouselView;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.GeneratedScreens;
import dev.latency.skins.client.gui.PresetEditScreen;
import dev.latency.skins.client.gui.carousels.CarouselScreen;
import dev.latency.skins.client.gui.carousels.CompactCarouselScreen;
import dev.latency.skins.client.gui.carousels.LargeCarouselScreen;
import dev.latency.skins.client.preset.SkinPreset;
import dev.latency.skins.client.skin.ConfigSkin;
import dev.latency.skins.util.NetworkingUtil;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;

import java.nio.file.Files;
import java.util.List;

import static dev.latency.skins.gametest.client.ClientTestSupport.SETTLE_TICKS;
import static dev.latency.skins.gametest.client.ClientTestSupport.check;
import static dev.latency.skins.gametest.client.ClientTestSupport.clickButton;
import static dev.latency.skins.gametest.client.ClientTestSupport.clickEditBox;
import static dev.latency.skins.gametest.client.ClientTestSupport.clickPresetButton;
import static dev.latency.skins.gametest.client.ClientTestSupport.openCarousel;
import static dev.latency.skins.gametest.client.ClientTestSupport.readPresetFile;

class InterfaceTests {
    private static final String NAME_SUFFIX = " Test";

    static void run(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        offlineStartup(context);
        welcomeGuideAndCarousel(context);
        SkinPreset created = createPreset(context);
        renamePreset(context, created);
        selectPreset(context, created);
        copyAndDeletePreset(context, created);
        switchCarouselView(context);
        closeAndPersist(context, created);
        configScreen(context);
    }

    private static void offlineStartup(ClientGameTestContext context) {
        check(!context.computeOnClient(client -> NetworkingUtil.isLoggedIn()), "logged in during the offline run");
        check(context.computeOnClient(client -> SkinPresetManager.getChosenPreset() != null), "no chosen preset");
        check(!presets(context).isEmpty(), "no presets loaded");
        check(context.computeOnClient(client -> Files.exists(SkinPresetManager.getGlobalPresetsPath())), "preset file missing");
        context.takeScreenshot("title-screen");
    }

    private static void welcomeGuideAndCarousel(ClientGameTestContext context) {
        openCarousel(context);
        check(context.computeOnClient(client -> SkinsConfig.get().welcomeGuideShown), "welcome guide not marked as shown");
        check(context.computeOnClient(client -> client/*? if >=26.2 {*/ .gui.screen() /*?} else {*/ /*.screen*/ /*?}*/ instanceof CompactCarouselScreen), "carousel is not compact by default");
        assertCardCount(context);
        context.takeScreenshot("carousel-compact");
    }

    private static SkinPreset createPreset(ClientGameTestContext context) {
        int before = presets(context).size();
        clickButton(context, "skins.carousel.new");
        context.waitTicks(SETTLE_TICKS);
        if (context.computeOnClient(client -> SkinsConfig.get().editNewSkinOnCreate)) {
            context.waitForScreen(PresetEditScreen.class);
            clickButton(context, "skins.edit.save");
            context.waitForScreen(CarouselScreen.class);
            context.waitTicks(SETTLE_TICKS);
        }

        List<SkinPreset> presets = presets(context);
        check(presets.size() == before + 1, "create: " + presets.size() + " presets, expected " + (before + 1));
        assertCardCount(context);
        check(readPresetFile(context).getAsJsonArray("loadedPresets").size() == before + 1, "created preset not saved");
        return presets.getLast();
    }

    private static void renamePreset(ClientGameTestContext context, SkinPreset preset) {
        String originalName = preset.getName();
        clickPresetButton(context, preset, "skins.carousel.action.edit");
        context.waitForScreen(PresetEditScreen.class);
        context.waitTicks(SETTLE_TICKS);
        context.takeScreenshot("preset-edit");

        clickEditBox(context);
        context.getInput().pressKey(InputConstants.KEY_END);
        context.getInput().typeChars(NAME_SUFFIX);
        context.waitTicks(SETTLE_TICKS);
        clickButton(context, "skins.edit.save");
        context.waitForScreen(CarouselScreen.class);
        context.waitTicks(SETTLE_TICKS);

        check((originalName + NAME_SUFFIX).equals(preset.getName()), "rename: got '" + preset.getName() + "'");
        check(context.computeOnClient(client -> client/*? if >=26.2 {*/ .gui.screen() /*?} else {*/ /*.screen*/ /*?}*/ instanceof CarouselScreen carousel && carousel.hasEditedPreset), "hasEditedPreset not set");
    }

    private static void selectPreset(ClientGameTestContext context, SkinPreset preset) {
        clickPresetButton(context, preset, "skins.carousel.action.apply");
        check(context.computeOnClient(client -> SkinPresetManager.getChosenPreset() == preset), "selected preset not chosen");
        int index = presets(context).indexOf(preset);
        check(readPresetFile(context).get("chosenPreset").getAsInt() == index, "chosen preset not saved");
        check(context.computeOnClient(client -> SkinPresetManager.getApiPreset() != preset), "preset marked as uploaded while offline");
    }

    private static void copyAndDeletePreset(ClientGameTestContext context, SkinPreset preset) {
        int before = presets(context).size();

        clickButton(context, "skins.carousel.arrange");
        context.waitTicks(SETTLE_TICKS);
        context.takeScreenshot("carousel-edit-mode");
        clickPresetButton(context, preset, "skins.carousel.action.copy");
        context.waitTicks(SETTLE_TICKS);

        List<SkinPreset> afterCopy = presets(context);
        check(afterCopy.size() == before + 1, "copy: " + afterCopy.size() + " presets, expected " + (before + 1));
        SkinPreset copy = afterCopy.getLast();
        check((preset.getName() + " (Copy)").equals(copy.getName()), "copy: got name '" + copy.getName() + "'");
        assertCardCount(context);

        clickButton(context, "skins.carousel.arrange.active");
        context.waitTicks(SETTLE_TICKS);
        clickPresetButton(context, copy, "skins.carousel.action.delete");
        context.waitForScreen(ConfirmScreen.class);
        context.clickScreenButton("gui.yes");
        context.waitForScreen(CarouselScreen.class);
        context.waitTicks(SETTLE_TICKS);

        List<SkinPreset> afterDelete = presets(context);
        check(afterDelete.size() == before, "delete: " + afterDelete.size() + " presets, expected " + before);
        check(!afterDelete.contains(copy), "deleted preset still loaded");
        check(context.computeOnClient(client -> SkinPresetManager.getChosenPreset() == preset), "delete changed the chosen preset");
        assertCardCount(context);
    }

    private static void switchCarouselView(ClientGameTestContext context) {
        clickButton(context, "skins.carousel.view.focus");
        context.waitForScreen(LargeCarouselScreen.class);
        context.waitTicks(SETTLE_TICKS);
        check(context.computeOnClient(client -> SkinsConfig.get().carouselView == CarouselView.LARGE), "large view not saved");
        assertCardCount(context);
        context.takeScreenshot("carousel-large");

        clickButton(context, "skins.carousel.view.grid");
        context.waitForScreen(CompactCarouselScreen.class);
        context.waitTicks(SETTLE_TICKS);
        check(context.computeOnClient(client -> SkinsConfig.get().carouselView == CarouselView.COMPACT), "compact view not saved");
    }

    private static void closeAndPersist(ClientGameTestContext context, SkinPreset chosen) {
        clickButton(context, "gui.done");
        context.waitForScreen(TitleScreen.class);

        List<SkinPreset> presets = presets(context);
        JsonObject file = readPresetFile(context);
        check(file.getAsJsonArray("loadedPresets").size() == presets.size(), "saved preset count differs from loaded");
        check(file.get("chosenPreset").getAsInt() == presets.indexOf(chosen), "saved chosen preset differs from chosen");
        check(file.getAsJsonArray("loadedPresets").get(presets.indexOf(chosen)).getAsJsonObject().get("name").getAsString().equals(chosen.getName()), "renamed preset not saved");

        for (SkinPreset preset : presets) {
            if (preset.getSkin() instanceof ConfigSkin skin) {
                check(Files.exists(skin.getFile()), "missing skin file for '" + preset.getName() + "'");
            }
        }
    }

    private static void configScreen(ClientGameTestContext context) {
        context.setScreen(() -> GeneratedScreens.getConfigScreen(new TitleScreen()));
        context.waitTicks(SETTLE_TICKS);
        check(context.computeOnClient(client -> client/*? if >=26.2 {*/ .gui.screen() /*?} else {*/ /*.screen*/ /*?}*/ != null && !(client/*? if >=26.2 {*/ .gui.screen() /*?} else {*/ /*.screen*/ /*?}*/ instanceof TitleScreen)), "config screen did not open");
        context.takeScreenshot("config-screen");
        context.setScreen(TitleScreen::new);
        context.waitForScreen(TitleScreen.class);
    }

    private static List<SkinPreset> presets(ClientGameTestContext context) {
        return context.computeOnClient(client -> List.copyOf(SkinPresetManager.getLoadedPresets()));
    }

    private static void assertCardCount(ClientGameTestContext context) {
        context.runOnClient(client -> {
            CarouselScreen carousel = (CarouselScreen) client/*? if >=26.2 {*/ .gui.screen() /*?} else {*/ /*.screen*/ /*?}*/;
            int expected = SkinPresetManager.getLoadedPresets().size() + 1;
            check(carousel.carouselWidgets.size() == expected, carousel.carouselWidgets.size() + " cards, expected " + expected);
        });
    }
}
