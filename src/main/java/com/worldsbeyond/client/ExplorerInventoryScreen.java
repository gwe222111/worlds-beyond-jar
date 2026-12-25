package com.worldsbeyond.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;

/**
 * Player inventory presented as a two-page spread of the Explorer Atlas.
 * Vanilla InventoryMenu and slot actions are retained; only their positions
 * and the screen artwork are changed.
 */
public final class ExplorerInventoryScreen extends InventoryScreen {
    private static final int BOOK_WIDTH = 320;
    private static final int BOOK_HEIGHT = 190;

    public ExplorerInventoryScreen(Player player) {
        super(player);
        this.imageWidth = BOOK_WIDTH;
        this.imageHeight = BOOK_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        // Left page: four armor slots, character preview and off-hand.
        moveSlot(5, 24, 39);   // head
        moveSlot(6, 24, 58);   // chest
        moveSlot(7, 24, 77);   // legs
        moveSlot(8, 24, 96);   // feet
        moveSlot(45, 122, 96); // off-hand

        // Right page: crafting at the top, backpack grid and hotbar below.
        moveSlot(0, 278, 35); // crafting result
        moveSlot(1, 202, 25);
        moveSlot(2, 220, 25);
        moveSlot(3, 202, 43);
        moveSlot(4, 220, 43);

        for (int i = 0; i < 27; i++) {
            int row = i / 9;
            int col = i % 9;
            moveSlot(9 + i, 158 + col * 18, 77 + row * 18);
        }
        for (int i = 0; i < 9; i++) {
            moveSlot(36 + i, 158 + i * 18, 139);
        }
    }

    private void moveSlot(int index, int x, int y) {
        if (index >= 0 && index < this.menu.slots.size()) {
            Slot slot = this.menu.slots.get(index);
            slot.x = x;
            slot.y = y;
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // Leather cover, gilt edge and two parchment pages.
        g.fill(x - 7, y - 7, x + BOOK_WIDTH + 7, y + BOOK_HEIGHT + 7, 0xFF21140D);
        g.fill(x - 5, y - 5, x + BOOK_WIDTH + 5, y + BOOK_HEIGHT + 5, 0xFFB88A4E);
        g.fill(x - 3, y - 3, x + BOOK_WIDTH + 3, y + BOOK_HEIGHT + 3, 0xFF49301C);
        g.fill(x, y, x + BOOK_WIDTH, y + BOOK_HEIGHT, 0xFFE7D6AD);

        // Page shading and aged edges.
        g.fill(x + 4, y + 4, x + 157, y + 186, 0xFFF0E2BE);
        g.fill(x + 163, y + 4, x + 316, y + 186, 0xFFF0E2BE);
        g.fill(x + 7, y + 7, x + 154, y + 9, 0x66FFF8E3);
        g.fill(x + 166, y + 7, x + 313, y + 9, 0x66FFF8E3);
        g.fill(x + 8, y + 181, x + 153, y + 183, 0x557A5834);
        g.fill(x + 167, y + 181, x + 312, y + 183, 0x557A5834);

        // Center binding: layered leather and a narrow gold seam.
        g.fill(x + 155, y + 3, x + 165, y + 187, 0xFF5A3920);
        g.fill(x + 157, y + 3, x + 158, y + 187, 0xFFB88A4E);
        g.fill(x + 162, y + 3, x + 163, y + 187, 0xFF2E1D12);

        // Hand-drawn page panels.
        panel(g, x + 15, y + 27, x + 143, y + 119);
        panel(g, x + 174, y + 16, x + 307, y + 64);
        panel(g, x + 174, y + 69, x + 307, y + 133);
        panel(g, x + 174, y + 136, x + 307, y + 159);

        // Equipment recesses on the left page.
        for (int i = 0; i < 4; i++) slot(g, x + 24, y + 39 + i * 19);
        slot(g, x + 122, y + 96);

        // Crafting slots and result on the right page.
        slot(g, x + 202, y + 25);
        slot(g, x + 220, y + 25);
        slot(g, x + 202, y + 43);
        slot(g, x + 220, y + 43);
        slot(g, x + 278, y + 35);

        // Main inventory and hotbar recesses.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) slot(g, x + 158 + col * 18, y + 77 + row * 18);
        }
        for (int col = 0; col < 9; col++) slot(g, x + 158 + col * 18, y + 139);

        // Ornamental corners, page rules and tiny brass studs.
        rivet(g, x + 2, y + 2);
        rivet(g, x + BOOK_WIDTH - 6, y + 2);
        rivet(g, x + 2, y + BOOK_HEIGHT - 6);
        rivet(g, x + BOOK_WIDTH - 6, y + BOOK_HEIGHT - 6);
        g.fill(x + 13, y + 19, x + 145, y + 20, 0xFF9A7546);
        g.fill(x + 175, y + 11, x + 306, y + 12, 0xFF9A7546);

        if (minecraft != null && minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                g, x + 91, y + 151, 48,
                (float) (x + 91) - mouseX,
                (float) (y + 151 - 65) - mouseY,
                minecraft.player
            );
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, "ПУТЬ ИСКАТЕЛЯ", 17, 9, 0xFF51371F, false);
        g.drawString(font, "СНАРЯЖЕНИЕ", 24, 19, 0xFF6A4A2A, false);
        g.drawString(font, "РЕМЕСЛО", 184, 7, 0xFF51371F, false);
        g.drawString(font, "СОБРАННЫЕ ВЕЩИ", 181, 60, 0xFF51371F, false);
        g.drawString(font, "БЫСТРЫЙ ДОСТУП", 181, 127, 0xFF51371F, false);
    }

    private static void panel(GuiGraphics g, int x1, int y1, int x2, int y2) {
        g.fill(x1, y1, x2, y2, 0xFF9A7546);
        g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0xFFCFB783);
        g.fill(x1 + 2, y1 + 2, x2 - 2, y2 - 2, 0xFFE4D1A5);
    }

    private static void slot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF715333);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFFDFC99A);
        g.fill(x + 2, y + 2, x + 16, y + 16, 0xFFB9A176);
    }

    private static void rivet(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 5, y + 5, 0xFF563719);
        g.fill(x + 1, y + 1, x + 4, y + 4, 0xFFFFD879);
    }
}
