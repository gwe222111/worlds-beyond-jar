package com.worldsbeyond.client;

import com.worldsbeyond.core.TalentBookCatalog;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A dedicated catalogue screen where every talent book receives its own cover design. */
public final class TalentBookScreen extends Screen {
    public TalentBookScreen() {
        super(Component.literal("Книги талантов"));
    }

    public static void open() {
        net.minecraft.client.Minecraft.getInstance().setScreen(new TalentBookScreen());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int panelLeft = width / 2 - 150;
        int panelTop = height / 2 - 112;
        graphics.fill(panelLeft, panelTop, panelLeft + 300, panelTop + 224, 0xF01B211F);
        graphics.fill(panelLeft + 2, panelTop + 2, panelLeft + 298, panelTop + 27, 0xFF344C3A);
        graphics.drawCenteredString(font, title, width / 2, panelTop + 10, 0xFFFFFFFF);

        int index = 0;
        for (TalentBookCatalog.TalentBook book : TalentBookCatalog.all()) {
            int y = panelTop + 38 + index * 86;
            TalentBookCatalog.Appearance style = book.appearance();

            // The cover is deliberately drawn from per-book palette and emblem metadata.
            graphics.fill(panelLeft + 12, y, panelLeft + 66, y + 72, style.cover());
            graphics.fill(panelLeft + 12, y, panelLeft + 17, y + 72, style.trim());
            graphics.fill(panelLeft + 19, y + 6, panelLeft + 60, y + 8, style.trim());
            graphics.fill(panelLeft + 19, y + 64, panelLeft + 60, y + 66, style.trim());
            graphics.fill(panelLeft + 25, y + 18, panelLeft + 53, y + 46, style.glow());
            graphics.drawCenteredString(font, Component.literal(style.emblem()),
                panelLeft + 39, y + 26, 0xFF17202A);
            graphics.drawString(font, book.name(), panelLeft + 78, y + 4, 0xFFFFFFFF, false);
            graphics.drawString(font, style.subtitle(), panelLeft + 78, y + 19,
                style.trim(), false);
            graphics.drawString(font, "Требуемый ранг: " + book.requiredRank(),
                panelLeft + 78, y + 34, 0xFFD0D0D0, false);
            graphics.drawString(font, "Навык: " + book.activeSkill(),
                panelLeft + 78, y + 48, 0xFFB8C7B8, false);
            index++;
        }

        if (TalentBookCatalog.all().isEmpty()) {
            graphics.drawCenteredString(font, "Книги пока не открыты",
                width / 2, panelTop + 100, 0xFFCCCCCC);
        }
        graphics.drawCenteredString(font, "У каждой школы будет собственная обложка, цвета и знак.",
            width / 2, panelTop + 202, 0xFFBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
