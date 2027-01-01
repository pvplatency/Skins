package dev.latency.skins.client.util;

import com.mojang.blaze3d.platform.InputConstants;
import dev.latency.skins.Skins;
import dev.latency.skins.client.config.SkinPresetManager;
import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.GeneratedScreens;
import dev.latency.skins.networking.ClientSkinHandling;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Manages keybinds for quickly switching between skin presets.
 */
public class KeybindManager {

    private static final int MAX_KEYBIND_COUNT = 9;
    private static final String TRANSLATION_KEY_PREFIX = "key.skins.preset_";
    private static final KeyMapping.Category KEYBIND_CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("skins", "presets"));

    public static KeyMapping[] presetKeybindings;

    /**
     * Initialize all keybindings for skin presets.
     * This should be called during mod initialization.
     */
    public static void init() {
        presetKeybindings = new KeyMapping[MAX_KEYBIND_COUNT];

        // Register keybindings for each preset slot (1-9)
        for (int i = 0; i < MAX_KEYBIND_COUNT; i++) {
            final int presetId = i + 1;

            // Create unbound keybinds for each preset slot
            KeyMapping keyMapping = new KeyMapping(
                    TRANSLATION_KEY_PREFIX + presetId,
                    //? if >=26.3 {
                    InputConstants.Type.KEYBOARD,
                    //?} else {
                    /*InputConstants.Type.KEYSYM,
                    *///?}
                    InputConstants.UNKNOWN.getValue(), // Initially unbound
                    KEYBIND_CATEGORY
            );


            presetKeybindings[i] = KeyMappingHelper.registerKeyMapping(keyMapping);
        }

        // Register the tick event for checking keybinds
        ClientTickEvents.END_CLIENT_TICK.register(KeybindManager::onEndTick);
    }

    /**
     * Check if any keybinds are pressed and handle them.
     *
     * @param client The Minecraft client instance
     */
    private static void checkKeybindings(Minecraft client) {
        for (int i = 0; i < presetKeybindings.length; i++) {
            if (presetKeybindings[i].consumeClick()) {
                int presetId = i + 1;
                applyPreset(presetId, client);
            }
        }
    }

    /**
     * Apply a preset by its ID and handle reconnect behavior if necessary.
     *
     * @param presetId The preset ID to apply (1-9)
     * @param client   The Minecraft client instance
     */
    private static void applyPreset(int presetId, Minecraft client) {
        if (SkinPresetManager.getChosenPreset().getKeybindId() == presetId) return;
        boolean success = SkinPresetManager.applyPresetByKeybindId(presetId);

        if (success) {
            Skins.LOGGER.info("Applied skin preset with keybind ID: " + presetId);

            // If the mod is not installed on server, prompt for reconnect
            if (ClientSkinHandling.consumeReconnectPrompt()) {
                client/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/GeneratedScreens.getReconnectScreen(client/*? if >=26.2 {*/ .gui.screen() /*?} else {*/ /*.screen*/ /*?}*/));
            } else {
                if (SkinsConfig.get().playKeybindSoundEffect) {
                    if (client.player != null)
                        client.player.playSound(SoundEvents.UI_TOAST_IN, 0.46f, 2f);
                }
            }
        }
    }

    public static void onEndTick(Minecraft client) {
        if (client.player != null) {
            checkKeybindings(client);
        }
    }
}
