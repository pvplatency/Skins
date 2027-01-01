package dev.latency.skins.client.gui;

import dev.latency.skins.client.config.SkinsConfig;
import dev.latency.skins.client.gui.widgets.OpenCarouselButton;
import dev.latency.skins.client.gui.widgets.SkinPreviewWidget;
import dev.latency.skins.client.gui.widgets.buttons.WarningIndicatorButton;
//? if >=26.4 {
import net.minecraft.client.gui.screens.reporting.DraftIconButton;
//?} else {
/*import dev.latency.skins.mixin.accessor.GameMenuScreenAccessor;
*///?}
import dev.latency.skins.networking.ClientSkinHandling;
import dev.latency.skins.util.NetworkingUtil;
import dev.latency.skins.util.ToastHelper;
import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

public class GeneratedScreens {
    public static Screen getConfigScreen(Screen parent) {
        return SkinsConfig.getInstance().generateScreen(parent);
    }

    public static ArrayList<AbstractWidget> createCarouselWidgets(Screen screen) {
        ArrayList<AbstractWidget> widgets = new ArrayList<>();
        int y = (screen.height / 4 + 48) + 84;
        int x = screen.width / 2 + 104 + 25;

        Minecraft client = Minecraft.getInstance();
        int buttonWidth = Math.max(40, client.font.width(Component.translatable("skins.button")) + 14);
        int buttonX = x + (72 - buttonWidth) / 2;

        if (screen instanceof PauseScreen gameMenuScreen) {
            if (!gameMenuScreen.showsPauseMenu())
                return new ArrayList<>();

            if (!SkinsConfig.get().displayInPauseMenu) return widgets;
            //? if >=26.4 {
            for (var child : gameMenuScreen.children()) {
                if (child instanceof DraftIconButton disconnectButton) {
                    y = disconnectButton.getY();
                    break;
                }
            }
            //?} else {
            /*var disconnectButton = ((GameMenuScreenAccessor) gameMenuScreen).getDisconnectButton();
            if (disconnectButton != null) {
                y = disconnectButton.getY();
            }
            *///?}
            x -= 25 / 2;
            buttonX = x + (72 - buttonWidth) / 2;

            if (SkinsConfig.get().showPreviewButton || SkinsConfig.get().showSkinPreview) {
                widgets.add(new WarningIndicatorButton(buttonX + buttonWidth, y, gameMenuScreen));
            }
        }

        if (SkinsConfig.get().showSkinPreview) {
            widgets.add(new SkinPreviewWidget(x + 72 / 2 - 30, y - 125, 60, 120));
        }
        if (SkinsConfig.get().showPreviewButton) {
            widgets.add(new OpenCarouselButton(buttonX, y, buttonWidth, 20));
        }

        return widgets;
    }

    public static Screen getReconnectScreen(Screen target) {
        Minecraft client = Minecraft.getInstance();
        return new ConfirmScreen((boolean result) -> {
            if (result) {
                NetworkingUtil.handleReconnect(client);
            } else {
                if (!ClientSkinHandling.isInstalledOnServer()) {
                    ToastHelper.showRefusedReconnectToast();
                    ClientSkinHandling.setReconnectRequired(true);
                }

                client/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/target);
            }
        }, Component.translatable("skins.reconnect.title",
                client.isLocalServer() ? I18n.get("skins.reconnect.c_rejoin") : I18n.get("skins.reconnect.c_reconnect")).withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.translatable("skins.reconnect.message",
                        client.isLocalServer() ? I18n.get("skins.reconnect.rejoin") : I18n.get("skins.reconnect.reconnect_to"),
                        client.isLocalServer() ? I18n.get("skins.reconnect.world") : I18n.get("skins.reconnect.server"),
                        client.isLocalServer() ? I18n.get("skins.reconnect.rejoin") : I18n.get("skins.reconnect.reconnect")));
    }

    public static Screen getCarouselScreen(Screen parent) {
        var factoryValue = SkinsConfig.get().carouselView.factory.apply(parent);

        if (!SkinsConfig.get().welcomeGuideShown) {
            SkinsConfig.get().welcomeGuideShown = true;
            SkinsConfig.save();
            return new WelcomeGuideScreen(factoryValue);
        }

        return factoryValue;
    }
}
