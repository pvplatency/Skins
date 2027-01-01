package dev.latency.skins.client.gui;

import dev.latency.skins.Skins;
import dev.latency.skins.client.config.SkinsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
//? if >=26.2
import net.minecraft.client.gui.components.FriendsButton;
//? if >=26.4 {
import net.minecraft.client.gui.components.ScaledWidgetSprites;
//?} else {
/*import net.minecraft.client.gui.components.WidgetSprites;
*///?}
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class TitleScreenRowHelper {
    private static final int BUTTON_SIZE = 20;
    private static final int ICON_SIZE = 15;
    private static final int BUTTON_GAP = 4;
    private static final int BADGE_SIZE = 8;
    private static final Identifier ICON_SPRITE = Skins.id("icon/skins");
    private static final Identifier BADGE_SPRITE = Skins.id("notification/first_run");

    public static void installOnTitleScreen(Screen screen) {
        if (!SkinsConfig.get().showTitleIconButton) return;
        //? if >=26.2 {
        if (!(screen instanceof TitleScreen) && !(screen instanceof PauseScreen pause && pause.showsPauseMenu())) return;
        //?} else {
        /*if (!(screen instanceof TitleScreen)) return;
        *///?}

        //? if >=26.2 {
        FriendsButton friendsButton = null;
        SkinsTitleIconButton existing = null;
        for (var child : screen.children()) {
            if (child instanceof FriendsButton found) {
                friendsButton = found;
            } else if (child instanceof SkinsTitleIconButton found) {
                existing = found;
            }
        }
        if (friendsButton == null) return;

        int rowY = friendsButton.getY();
        List<AbstractWidget> row = new ArrayList<>();
        for (var child : screen.children()) {
            if (child instanceof AbstractWidget widget
                    && widget != existing
                    && widget.getWidth() == BUTTON_SIZE
                    && widget.getHeight() == BUTTON_SIZE
                    && Math.abs(widget.getY() - rowY) <= 2) {
                row.add(widget);
            }
        }
        row.sort(Comparator.comparingInt(AbstractWidget::getX));

        int friendsIndex = row.indexOf(friendsButton);
        if (friendsIndex < 0) return;

        SkinsTitleIconButton skinsButton = existing != null ? existing : createButton(screen);
        row.add(friendsIndex + 1, skinsButton);

        if (existing == null) {
            addWidget(screen, skinsButton);
        }

        int totalWidth = row.size() * BUTTON_SIZE + (row.size() - 1) * BUTTON_GAP;
        int startX = screen.width / 2 - totalWidth / 2;
        for (int i = 0; i < row.size(); i++) {
            AbstractWidget widget = row.get(i);
            widget.setPosition(startX + i * (BUTTON_SIZE + BUTTON_GAP), rowY);
        }
        //?} else {
        /*SkinsTitleIconButton existing = null;
        AbstractWidget leftAnchor = null;
        for (var child : screen.children()) {
            if (child instanceof SkinsTitleIconButton found) {
                existing = found;
            } else if (child instanceof AbstractWidget widget
                    && widget.getWidth() == BUTTON_SIZE
                    && widget.getHeight() == BUTTON_SIZE
                    && widget.getX() < screen.width / 2) {
                if (leftAnchor == null || widget.getX() < leftAnchor.getX()) {
                    leftAnchor = widget;
                }
            }
        }
        if (leftAnchor == null) return;

        SkinsTitleIconButton skinsButton = existing != null ? existing : createButton(screen);
        skinsButton.setPosition(leftAnchor.getX() - (BUTTON_SIZE + BUTTON_GAP), leftAnchor.getY());
        if (existing == null) {
            addWidget(screen, skinsButton);
        }
        *///?}
    }

    private static SkinsTitleIconButton createButton(Screen screen) {
        Component label = Component.translatable("skins.button");
        Button.OnPress onPress = btn -> {
            Minecraft client = Minecraft.getInstance();
            client/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/GeneratedScreens.getCarouselScreen(screen));
        };
        SkinsTitleIconButton button = new SkinsTitleIconButton(label, onPress);
        button.setTooltip(Tooltip.create(label));
        return button;
    }

    private static void addWidget(Screen screen, AbstractWidget widget) {
        ((ScreenWidgetAdder) screen).skins$addRenderableWidget(widget);
    }

    public interface ScreenWidgetAdder {
        <T extends AbstractWidget> T skins$addRenderableWidget(T widget);
    }

    //? if >=26.4 {
    public static class SkinsTitleIconButton extends SpriteIconButton {
        private static final ScaledWidgetSprites SPRITE = new ScaledWidgetSprites(ICON_SPRITE, ICON_SIZE);

        public SkinsTitleIconButton(Component message, OnPress onPress) {
            super(0, 0, BUTTON_SIZE, BUTTON_SIZE, message, SPRITE, SpriteIconButton.DisplayState.ICON_ONLY, onPress, null, DEFAULT_NARRATION, false);
        }

        @Override
        public void extractContents(GuiGraphicsExtractor graphics) {
            super.extractContents(graphics);
            if (this.isActive() && !SkinsConfig.get().welcomeGuideShown) {
                graphics.blitSprite(GuiPipeline.TEXTURED, BADGE_SPRITE, this.getX() + this.getWidth() - 5, this.getY() - 3, BADGE_SIZE, BADGE_SIZE, this.alpha);
            }
        }
    }
    //?} else if >=26.2 {
    /*public static class SkinsTitleIconButton extends SpriteIconButton.CenteredIcon {
        private static final WidgetSprites SPRITE = new WidgetSprites(ICON_SPRITE);

        public SkinsTitleIconButton(Component message, OnPress onPress) {
            super(BUTTON_SIZE, BUTTON_SIZE, message, ICON_SIZE, ICON_SIZE, 0, 0, SPRITE, onPress, null, DEFAULT_NARRATION, false);
        }

        @Override
        public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            super.extractContents(graphics, mouseX, mouseY, delta);
            if (this.isActive() && !SkinsConfig.get().welcomeGuideShown) {
                graphics.blitSprite(GuiPipeline.TEXTURED, BADGE_SPRITE, this.getX() + this.getWidth() - 5, this.getY() - 3, BADGE_SIZE, BADGE_SIZE, this.alpha);
            }
        }
    }
    *///?} else {
    /*public static class SkinsTitleIconButton extends SpriteIconButton.CenteredIcon {
        private static final WidgetSprites SPRITE = new WidgetSprites(ICON_SPRITE);

        public SkinsTitleIconButton(Component message, OnPress onPress) {
            super(BUTTON_SIZE, BUTTON_SIZE, message, ICON_SIZE, ICON_SIZE, SPRITE, onPress, null, DEFAULT_NARRATION);
        }

        @Override
        public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            super.extractContents(graphics, mouseX, mouseY, delta);
            if (this.isActive() && !SkinsConfig.get().welcomeGuideShown) {
                graphics.blitSprite(GuiPipeline.TEXTURED, BADGE_SPRITE, this.getX() + this.getWidth() - 5, this.getY() - 3, BADGE_SIZE, BADGE_SIZE, this.alpha);
            }
        }
    }
    *///?}
}
