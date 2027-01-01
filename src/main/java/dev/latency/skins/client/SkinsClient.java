package dev.latency.skins.client;

import dev.latency.skins.Skins;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.TitleScreenRowHelper;
import dev.latency.skins.client.util.KeybindManager;
import dev.latency.skins.compat.FancyMenuCompat;
import dev.latency.skins.networking.ClientSkinHandling;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public class SkinsClient implements ClientModInitializer {
    private static final Identifier TITLE_ROW_PHASE = Skins.id("title_row");

    @Override
    public void onInitializeClient() {
        SkinsConfig.load();

        SkinPresetManager.setup();
        SkinPresetManager.loadPresets();
        KeybindManager.init();

        ClientSkinHandling.init();

        ScreenEvents.AFTER_INIT.addPhaseOrdering(Event.DEFAULT_PHASE, TITLE_ROW_PHASE);
        ScreenEvents.AFTER_INIT.register(TITLE_ROW_PHASE, (client, screen, scaledWidth, scaledHeight) ->
                TitleScreenRowHelper.installOnTitleScreen(screen)
        );

        if (FabricLoader.getInstance().isModLoaded("fancymenu")) {
            FancyMenuCompat.blacklistScreens();
        }
    }

    public static float TOTAL_TICK_DELTA = 0;
}
