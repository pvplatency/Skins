package dev.latency.skins.compat;

import de.keksuccino.fancymenu.customization.ScreenCustomization;

public class FancyMenuCompat {
    public static void blacklistScreens() {
        ScreenCustomization.addScreenBlacklistRule(screen -> screen.startsWith("dev.latency.skins."));
    }
}
