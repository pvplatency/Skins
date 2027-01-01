package dev.latency.skins.client.config;

import dev.latency.skins.Skins;
import dev.latency.skins.client.gui.carousels.CarouselScreen;
import dev.latency.skins.client.gui.carousels.CompactCarouselScreen;
import dev.latency.skins.client.gui.carousels.LargeCarouselScreen;
import java.util.function.Function;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public enum CarouselView {
    LARGE(LargeCarouselScreen::new, Skins.id("textures/gui/large-view-button.png"),
            Component.translatable("skins.carousel.view.focus")),
    COMPACT(CompactCarouselScreen::new, Skins.id("textures/gui/compact-view-button.png"),
            Component.translatable("skins.carousel.view.grid"));

    public final Function<Screen, ? extends CarouselScreen> factory;
    public final Identifier iconTexture;
    public final Component tooltip;

    CarouselView(Function<Screen, ? extends CarouselScreen> factory, Identifier iconTexture, Component tooltip) {
        this.factory = factory;
        this.iconTexture = iconTexture;
        this.tooltip = tooltip;
    }
}
