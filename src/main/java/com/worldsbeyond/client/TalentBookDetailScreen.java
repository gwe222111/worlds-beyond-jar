package com.worldsbeyond.client;

import com.worldsbeyond.core.TalentBookCatalog;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Full lore and specialization view for a talent-book catalogue entry. */
public final class TalentBookDetailScreen extends Screen {
    private final TalentBookCatalog.TalentBook book;

    public TalentBookDetailScreen(TalentBookCatalog.TalentBook book) {
        super(Component.literal(book.name()));
        this.book = book;
    }

    @Override
    public void onClose() {
        AtlasSession.returnToAtlas();
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Назад"), b ->
            AtlasSession.returnToAtlas()).bounds(width / 2 - 45, height / 2 + 92, 90, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int left = width / 2 - 145, top = height / 2 - 112;
        var style = book.appearance();
        g.fill(left, top, left + 290, top + 220, 0xF01B211F);
        g.fill(left + 3, top + 3, left + 287, top + 29, style.cover());
        g.fill(left + 3, top + 3, left + 8, top + 29, style.trim());
        g.drawCenteredString(font, title, width / 2, top + 11, 0xFFFFFFFF);
        g.drawCenteredString(font, style.subtitle(), width / 2, top + 39, style.trim());
        g.drawString(font, "Требуемый ранг: " + book.requiredRank(), left + 14, top + 61, 0xFFFFD56A, false);
        g.drawString(font, "Специализация", left + 14, top + 82, 0xFF9BD6FF, false);
        drawWrapped(g, book.weaponBonuses(), left + 14, top + 96, 262, 0xFFE0E0E0);
        g.drawString(font, "Активный навык: " + book.activeSkill(), left + 14, top + 142, style.trim(), false);
        drawWrapped(g, book.skillDescription(), left + 14, top + 157, 262, 0xFFE0E0E0);
        g.drawCenteredString(font, "Каталог навыков: получение и боевые эффекты внедряются отдельно",
            width / 2, top + 199, 0xFF999999);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawWrapped(GuiGraphics g, String value, int x, int y, int maxWidth, int color) {
        String remaining = value;
        int lineY = y;
        while (!remaining.isEmpty() && lineY < height / 2 + 82) {
            String line = font.plainSubstrByWidth(remaining, maxWidth);
            if (line.isEmpty()) break;
            g.drawString(font, line, x, lineY, color, false);
            remaining = remaining.substring(line.length()).stripLeading();
            lineY += 11;
        }
    }

    @Override public boolean isPauseScreen() { return false; }
}
