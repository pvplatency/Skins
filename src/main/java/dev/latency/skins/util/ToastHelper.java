package dev.latency.skins.util;

import dev.latency.skins.client.config.SkinsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

public class ToastHelper {
    public static void showToast(String id) {
        var client = Minecraft.getInstance();
        /*? if >=26.2 {*/ client.gui.toastManager() /*?} else {*/ /*client.getToastManager()*/ /*?}*/.addToast(new SystemToast(
                SystemToast.SystemToastId.PACK_LOAD_FAILURE,
                Component.translatable(id + ".title"),
                Component.translatable(id + ".message")));
    }

    public static void showRefusedReconnectToast() {
        if (!SkinsConfig.get().disableReconnectToast)
            showToast("skins.toasts.refused_reconnect");
    }

    public static void showOfflineModeToast() {
        if (!SkinsConfig.get().disableOfflineToast)
            showToast("skins.toasts.offline");
    }

    public static void showEditorFailToast() {
        showToast("skins.toasts.editor_failure");
    }
}
