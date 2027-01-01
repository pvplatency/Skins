package dev.latency.skins.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractTextAreaWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class WelcomeGuideScreen extends Screen {
    private static final int TITLE_COLOR = 0xFFFFFFFF;
    private static final int SUBTITLE_COLOR = 0xFFC8C8C8;
    private static final int HEADING_COLOR = 0xFFFFFFFF;
    private static final int BODY_COLOR = 0xFFAAAAAA;

    private static final int MAX_CONTENT_WIDTH = 340;
    private static final int SIDE_MARGIN = 24;
    private static final int FOOTER_HEIGHT = 40;
    private static final int BUTTON_WIDTH = 140;
    private static final int BUTTON_HEIGHT = 20;

    private final Screen parent;
    private int contentTop;
    private List<FormattedCharSequence> subtitleLines = List.of();

    public WelcomeGuideScreen(Screen parent) {
        super(Component.translatable("skins.welcome.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        int wrapWidth = Math.max(140, Math.min(MAX_CONTENT_WIDTH, this.width - SIDE_MARGIN * 2));
        this.subtitleLines = this.font.split(Component.translatable("screen.skins.read_info"), wrapWidth);

        int titleY = 24;
        int subtitleHeight = this.subtitleLines.size() * (this.font.lineHeight + 2);
        this.contentTop = titleY + this.font.lineHeight + 8 + subtitleHeight + 14;
        int contentHeight = Math.max(40, this.height - FOOTER_HEIGHT - this.contentTop);
        int contentX = (this.width - wrapWidth) / 2;

        this.addRenderableWidget(new CenteredGuideContent(
                this.font,
                contentX,
                this.contentTop,
                wrapWidth,
                contentHeight
        ));

        int buttonX = (this.width - BUTTON_WIDTH) / 2;
        int buttonY = this.height - FOOTER_HEIGHT + (FOOTER_HEIGHT - BUTTON_HEIGHT) / 2;
        this.addRenderableWidget(Button.builder(
                CommonComponents.GUI_CONTINUE,
                button -> this.onClose()
        ).bounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    //? if >=26.4 {
    @Override
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
    //?} else {
    /*@Override
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    *///?}
        int centerX = this.width / 2;
        int titleY = 24;
        graphics.centeredText(this.font, this.title, centerX, titleY, TITLE_COLOR);

        int subtitleY = titleY + this.font.lineHeight + 8;
        for (FormattedCharSequence line : this.subtitleLines) {
            graphics.centeredText(this.font, line, centerX, subtitleY, SUBTITLE_COLOR);
            subtitleY += this.font.lineHeight + 2;
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft/*? if >=26.2 {*/ .gui.setScreen( /*?} else {*/ /*.setScreen(*/ /*?}*/parent);
    }

    private static class CenteredGuideContent extends AbstractTextAreaWidget {
        private static final GuideSection[] SECTIONS = {
                new GuideSection(
                        Component.translatable("screen.skins.carousel_heading"),
                        new Component[]{
                                Component.translatable("screen.skins.carousel_desc1"),
                                Component.translatable("screen.skins.carousel_desc2")
                        }
                ),
                new GuideSection(
                        Component.translatable("screen.skins.preset_edit_heading"),
                        new Component[]{
                                Component.translatable("screen.skins.preset_edit_desc1"),
                                Component.translatable("screen.skins.preset_edit_desc2")
                        }
                ),
                new GuideSection(
                        Component.translatable("screen.skins.hotswapping_heading"),
                        new Component[]{
                                Component.translatable("screen.skins.hotswapping_desc1"),
                                Component.translatable("screen.skins.hotswapping_desc2")
                        }
                ),
                new GuideSection(
                        Component.translatable("screen.skins.config_heading"),
                        new Component[]{
                                Component.translatable("screen.skins.config_desc")
                        }
                )
        };

        private final Font font;
        private final List<GuideLine> lines = new ArrayList<>();
        private final int contentHeight;

        public CenteredGuideContent(Font font, int x, int y, int width, int height) {
            super(x, y, width, height, CommonComponents.EMPTY, AbstractScrollArea.defaultSettings(12), false, false);
            this.font = font;

            int wrapWidth = Math.max(120, width - AbstractScrollArea.SCROLLBAR_WIDTH - 4);
            int headingStep = font.lineHeight + 4;
            int bodyStep = font.lineHeight + 3;
            int sectionGap = 14;

            int yOffset = 2;
            for (int i = 0; i < SECTIONS.length; i++) {
                GuideSection section = SECTIONS[i];
                if (i > 0) {
                    yOffset += sectionGap;
                }
                for (FormattedCharSequence wrapped : font.split(section.heading(), wrapWidth)) {
                    this.lines.add(new GuideLine(wrapped, yOffset, HEADING_COLOR));
                    yOffset += headingStep;
                }
                for (Component body : section.body()) {
                    for (FormattedCharSequence wrapped : font.split(body, wrapWidth)) {
                        this.lines.add(new GuideLine(wrapped, yOffset, BODY_COLOR));
                        yOffset += bodyStep;
                    }
                }
            }
            this.contentHeight = yOffset + 4;
        }

        @Override
        protected int innerPadding() {
            return 0;
        }

        @Override
        protected int getInnerHeight() {
            return this.contentHeight;
        }

        //? if >=26.4 {
        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
        //?} else {
        /*@Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        *///?}
            int centerX = this.getX() + (this.width - (this.scrollable() ? AbstractScrollArea.SCROLLBAR_WIDTH : 0)) / 2;
            int top = this.getInnerTop();
            for (GuideLine line : this.lines) {
                graphics.centeredText(this.font, line.text(), centerX, top + line.yOffset(), line.color());
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    private record GuideSection(Component heading, Component[] body) {
    }

    private record GuideLine(FormattedCharSequence text, int yOffset, int color) {
    }
}
