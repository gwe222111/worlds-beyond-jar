package com.worldsbeyond.client;

import com.worldsbeyond.core.TalentBookCatalog;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Paged catalogue with a distinct cover design for each milestone talent book. */
public final class TalentBookScreen extends Screen {
    private static final int PAGE_SIZE = 4;
    private static int rememberedPage;\n    private int page = rememberedPage;

    public TalentBookScreen() {
        super(Component.literal("Книги талантов"));
    }

    public static void open() {
        AtlasSession.openSection(new TalentBookScreen());
    }

    @Override
    public void onClose() {
        AtlasSession.returnToAtlas();
    }

    @Override
    protected void init() {
        int left = width / 2 - 150;
        int top = height / 2 - 112;
        int pages = Math.max(1, (TalentBookCatalog.all().size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int visibleStart = page * PAGE_SIZE;
        int visibleEnd = Math.min(visibleStart + PAGE_SIZE, TalentBookCatalog.all().size());
        for (int index = visibleStart; index < visibleEnd; index++) {
            final TalentBookCatalog.TalentBook book = TalentBookCatalog.all().get(index);
            int y = top + 34 + (index - visibleStart) * 39;
            addRenderableWidget(Button.builder(Component.literal("i"),
                button -> AtlasSession.openSection(new TalentBookDetailScreen(book)))
                .bounds(left + 260, y + 7, 26, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Назад"), button -> AtlasSession.returnToAtlas())
            .bounds(left + 92, top + 198, 70, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Назад"), button -> {
            page = Math.max(0, page - 1);\n            rememberedPage = page;
            clearWidgets();
            init();
        }).bounds(left + 12, top + 198, 70, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Далее"), button -> {
            page = Math.min(pages - 1, page + 1);\n            rememberedPage = page;
            clearWidgets();
            init();
        }).bounds(left + 218, top + 198, 70, 18).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int panelLeft = width / 2 - 150;
        int panelTop = height / 2 - 112;
        graphics.fill(panelLeft, panelTop, panelLeft + 300, panelTop + 224, 0xF01B211F);
        graphics.fill(panelLeft + 2, panelTop + 2, panelLeft + 298, panelTop + 27, 0xFF344C3A);
        graphics.drawCenteredString(font, title, width / 2, panelTop + 10, 0xFFFFFFFF);

        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, TalentBookCatalog.all().size());
        for (int index = start; index < end; index++) {
            TalentBookCatalog.TalentBook book = TalentBookCatalog.all().get(index);
            TalentBookCatalog.Appearance style = book.appearance();
            int y = panelTop + 34 + (index - start) * 39;

            graphics.fill(panelLeft + 12, y, panelLeft + 42, y + 34, style.cover());
            graphics.fill(panelLeft + 12, y, panelLeft + 16, y + 34, style.trim());
            graphics.fill(panelLeft + 19, y + 4, panelLeft + 36, y + 6, style.trim());
            graphics.fill(panelLeft + 19, y + 28, panelLeft + 36, y + 30, style.trim());
            graphics.fill(panelLeft + 21, y + 10, panelLeft + 34, y + 23, style.glow());
            graphics.drawCenteredString(font, Component.literal(style.emblem()),
                panelLeft + 27, y + 12, 0xFF17202A);

            graphics.drawString(font, font.plainSubstrByWidth(book.name(), 204), panelLeft + 50, y + 1, 0xFFFFFFFF, false);
            graphics.drawString(font, style.subtitle(), panelLeft + 50, y + 13, style.trim(), false);
            graphics.drawString(font, font.plainSubstrByWidth("Ранг " + book.requiredRank() + " • " + book.activeSkill(), 204),
                panelLeft + 50, y + 25, 0xFFCCCCCC, false);
        }

        if (TalentBookCatalog.all().isEmpty()) {
            graphics.drawCenteredString(font, "Книги пока не открыты",
                width / 2, panelTop + 100, 0xFFCCCCCC);
        }
        int pages = Math.max(1, (TalentBookCatalog.all().size() + PAGE_SIZE - 1) / PAGE_SIZE);
        graphics.drawCenteredString(font, "Страница " + (page + 1) + " / " + pages,
            width / 2, panelTop + 202, 0xFFBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
