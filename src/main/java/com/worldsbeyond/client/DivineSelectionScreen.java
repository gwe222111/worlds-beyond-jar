package com.worldsbeyond.client;

import com.worldsbeyond.core.DivineCatalog;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** First-login patron selection. The server validates and stores the final choice. */
public final class DivineSelectionScreen extends Screen {
    private static final int PAGE_SIZE = 6;
    private int page;

    public DivineSelectionScreen() {
        super(Component.literal("Выбор божественного покровителя"));
    }

    @Override
    protected void init() {
        clearWidgets();
        List<DivineCatalog.Deity> deities = DivineCatalog.all();
        int pages = (deities.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        page = Math.max(0, Math.min(page, pages - 1));
        int left = width / 2 - 150;
        int top = height / 2 - 82;
        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, deities.size());
        for (int i = start; i < end; i++) {
            DivineCatalog.Deity deity = deities.get(i);
            int y = top + 8 + (i - start) * 24;
            addRenderableWidget(Button.builder(
                Component.literal(deity.name() + "  ·  " + pantheonName(deity.pantheon())),
                button -> {
                    WorldsBeyondNetwork.chooseDeity(deity.id());
                    onClose();
                }).bounds(left, y, 300, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Назад"), b -> {
            page--; init();
        }).bounds(left, top + 158, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Далее"), b -> {
            page++; init();
        }).bounds(left + 210, top + 158, 90, 20).build());
    }

    private static String pantheonName(DivineCatalog.Pantheon pantheon) {
        return switch (pantheon) {
            case GREEK -> "Греческий";
            case NORSE -> "Скандинавский";
            case EGYPTIAN -> "Египетский";
            case JAPANESE -> "Японский";
            case SLAVIC -> "Славянский";
            case CELTIC -> "Кельтский";
            case CHINESE -> "Китайский";
            case HINDU -> "Индуистский";
            case AZTEC -> "Ацтекский";
            case MESOPOTAMIAN -> "Месопотамский";
            case POLYNESIAN -> "Полинезийский";
        };
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = width / 2 - 160;
        int top = height / 2 - 105;
        graphics.fill(left, top, left + 320, top + 218, 0xE8202924);
        graphics.drawCenteredString(font, title, width / 2, top + 10, 0xFFFFFF);
        graphics.drawCenteredString(font, "Выбор сохранится навсегда для этого персонажа.",
            width / 2, top + 26, 0xFFE7D8A5);
        int pages = (DivineCatalog.all().size() + PAGE_SIZE - 1) / PAGE_SIZE;
        graphics.drawCenteredString(font, "Страница " + (page + 1) + " / " + pages,
            width / 2, top + 190, 0xFFBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
