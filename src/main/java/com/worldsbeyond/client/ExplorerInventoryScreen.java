package com.worldsbeyond.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Atlas-themed skin for the vanilla player inventory.
 * The vanilla InventoryMenu is retained, so all slot transfer and equipment
 * behavior stays unchanged.
 */
public final class ExplorerInventoryScreen extends InventoryScreen {
    public ExplorerInventoryScreen(Player player) {
        super(player);
        this.title = Component.literal("Атлас искателя");
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Outer leather cover and brass-like edging.
        graphics.fill(x - 5, y - 5, x + imageWidth + 5, y + imageHeight + 5, 0xFF24170F);
        graphics.fill(x - 3, y - 3, x + imageWidth + 3, y + imageHeight + 3, 0xFFB88A4E);
        graphics.fill(x - 1, y - 1, x + imageWidth + 1, y + imageHeight + 1, 0xFF49301C);
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFE2CEA0);

        // Aged parchment grain and ruled page edges.
        graphics.fill(x + 3, y + 3, x + imageWidth - 3, y + 4, 0x66FFF1C8);
        graphics.fill(x + 3, y + imageHeight - 4, x + imageWidth - 3, y + imageHeight - 3, 0x665B4025);
        graphics.fill(x + 4, y + 5, x + 5, y + imageHeight - 5, 0x557A5834);
        graphics.fill(x + imageWidth - 5, y + 5, x + imageWidth - 4, y + imageHeight - 5, 0x557A5834);

        // Equipment, crafting, backpack and hotbar panels.
        panel(graphics, x + 6, y + 6, x + 26, y + 80);
        panel(graphics, x + 78, y + 15, x + 116, y + 53);
        panel(graphics, x + 132, y + 33, x + 152, y + 53);
        panel(graphics, x + 6, y + 82, x + 170, y + 138);
        panel(graphics, x + 6, y + 140, x + 170, y + 162);

        // Individual slot recesses are drawn beneath the vanilla slot contents.
        for (int row = 0; row < 4; row++) {
            slot(graphics, x + 8, y + 8 + row * 18);
        }
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) slot(graphics, x + 80 + col * 18, y + 17 + row * 18);
        }
        slot(graphics, x + 134, y + 35);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) slot(graphics, x + 8 + col * 18, y + 84 + row * 18);
        }
        for (int col = 0; col < 9; col++) slot(graphics, x + 8 + col * 18, y + 142);

        // Corner rivets and a central book-spine ornament.
        rivet(graphics, x - 2, y - 2);
        rivet(graphics, x + imageWidth - 2, y - 2);
        rivet(graphics, x - 2, y + imageHeight - 2);
        rivet(graphics, x + imageWidth - 2, y + imageHeight - 2);
        graphics.fill(x + 48, y + 4, x + 50, y + 79, 0x55724A2B);

        if (this.minecraft != null && this.minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                graphics, x + 51, y + 76, 30,
                (float) (x + 51) - mouseX,
                (float) (y + 76 - 50) - mouseY,
                this.minecraft.player
            );
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, "СНАРЯЖЕНИЕ", 7, 5, 0xFF51371F, false);
        graphics.drawString(this.font, "РЕМЕСЛО", 80, 5, 0xFF51371F, false);
        graphics.drawString(this.font, "СУМКА ИСКАТЕЛЯ", 8, 73, 0xFF51371F, false);
    }

    private static void panel(GuiGraphics graphics, int x1, int y1, int x2, int y2) {
        graphics.fill(x1, y1, x2, y2, 0xFF9A7546);
        graphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0xFFCFB783);
        graphics.fill(x1 + 2, y1 + 2, x2 - 2, y2 - 2, 0xFFB89B69);
    }

    private static void slot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF715333);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFFDFC99A);
        graphics.fill(x + 2, y + 2, x + 16, y + 16, 0xFFB9A176);
    }

    private static void rivet(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 4, y + 4, 0xFF563719);
        graphics.fill(x + 1, y + 1, x + 3, y + 3, 0xFFFFD879);
    }
}
