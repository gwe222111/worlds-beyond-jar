package com.worldsbeyond.client;

import com.worldsbeyond.core.FiveSlotHotbarRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Atlas-themed skin for the vanilla player inventory.
 *
 * The vanilla InventoryMenu still owns the item containers and click logic.
 * We keep those containers intact for compatibility, but expose only five
 * active quick-access slots and center them on the lower page.
 */
public final class ExplorerInventoryScreen extends InventoryScreen {
    private static final int BOOK_WIDTH = 176;
    private static final int BOOK_HEIGHT = 166;
    private static final int HOTBAR_START_X = 43;
    private static final int HOTBAR_Y = 142;

    public ExplorerInventoryScreen(Player player) {
        super(player);
        this.imageWidth = BOOK_WIDTH;
        this.imageHeight = BOOK_HEIGHT;
    }

    /**
     * The inventory can be opened directly, without first opening the atlas.
     * In that case preserve vanilla close behavior instead of trying to
     * navigate to a non-existent atlas screen.
     */
    private void closeOrReturnToAtlas() {
        if (AtlasSession.hasAtlas()) {
            AtlasSession.returnToAtlas();
        } else {
            super.onClose();
        }
    }

    @Override
    public void onClose() {
        closeOrReturnToAtlas();
    }

    @Override
    protected void init() {
        super.init();
        String label = AtlasSession.hasAtlas() ? "Назад" : "Закрыть";
        addRenderableWidget(Button.builder(Component.literal(label), b -> closeOrReturnToAtlas())
            .bounds(leftPos + 54, topPos - 22, 68, 18).build());

        // The native menu has nine legacy hotbar indices. Keep only 0-4
        // interactive and center their hitboxes to match the five-slot HUD.
        if (minecraft != null && minecraft.player != null) {
            for (var slot : this.menu.slots) {
                if (slot.container != minecraft.player.getInventory()) {
                    continue;
                }

                int inventoryIndex = slot.getSlotIndex();
                if (inventoryIndex >= FiveSlotHotbarRules.SLOT_COUNT && inventoryIndex < 9) {
                    slot.active = false;
                } else if (inventoryIndex >= 0
                    && inventoryIndex < FiveSlotHotbarRules.SLOT_COUNT) {
                    slot.x = HOTBAR_START_X + inventoryIndex * 18;
                    slot.y = HOTBAR_Y;
                    slot.active = true;
                }
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // Two aged parchment leaves inside a dark leather binding.
        g.fill(x - 9, y - 8, x + BOOK_WIDTH + 9, y + BOOK_HEIGHT + 8, 0xFF160E09);
        g.fill(x - 7, y - 6, x + BOOK_WIDTH + 7, y + BOOK_HEIGHT + 6, 0xFF49301C);
        g.fill(x - 4, y - 4, x + BOOK_WIDTH + 4, y + BOOK_HEIGHT + 4, 0xFFB88A4E);
        g.fill(x, y, x + BOOK_WIDTH, y + BOOK_HEIGHT, 0xFFE6D2A7);
        g.fill(x + 3, y + 3, x + 86, y + BOOK_HEIGHT - 3, 0xFFF0E2C2);
        g.fill(x + 90, y + 3, x + BOOK_WIDTH - 3, y + BOOK_HEIGHT - 3, 0xFFF0E2C2);

        // Gutter, stitched edge and page layers.
        g.fill(x + 85, y + 2, x + 91, y + BOOK_HEIGHT - 2, 0xFF8A6038);
        g.fill(x + 87, y + 3, x + 89, y + BOOK_HEIGHT - 3, 0xFF5B3A22);
        for (int i = 0; i < 4; i++) {
            g.fill(x + 2, y + 18 + i * 3, x + 4, y + 19 + i * 3, 0x887B5A35);
            g.fill(x + BOOK_WIDTH - 4, y + 18 + i * 3,
                x + BOOK_WIDTH - 2, y + 19 + i * 3, 0x887B5A35);
        }

        // Fine double-line frame and restrained corner filigree.
        g.fill(x + 5, y + 5, x + BOOK_WIDTH - 5, y + 6, 0xFF9A7546);
        g.fill(x + 5, y + BOOK_HEIGHT - 6, x + BOOK_WIDTH - 5, y + BOOK_HEIGHT - 5, 0xFF9A7546);
        g.fill(x + 5, y + 5, x + 6, y + BOOK_HEIGHT - 5, 0xFF9A7546);
        g.fill(x + BOOK_WIDTH - 6, y + 5, x + BOOK_WIDTH - 5, y + BOOK_HEIGHT - 5, 0xFF9A7546);
        g.fill(x + 8, y + 9, x + 20, y + 10, 0xFFB08A50);
        g.fill(x + 8, y + 9, x + 9, y + 21, 0xFFB08A50);
        g.fill(x + BOOK_WIDTH - 20, y + 9, x + BOOK_WIDTH - 8, y + 10, 0xFFB08A50);
        g.fill(x + BOOK_WIDTH - 9, y + 9, x + BOOK_WIDTH - 8, y + 21, 0xFFB08A50);

        // Recessed wells follow the vanilla InventoryMenu slot coordinates.
        // Equipment and offhand on the left leaf.
        slotWell(g, x + 7, y + 7);
        slotWell(g, x + 7, y + 25);
        slotWell(g, x + 7, y + 43);
        slotWell(g, x + 7, y + 61);
        slotWell(g, x + 76, y + 61);

        // Crafting grid and result on the right leaf.
        slotWell(g, x + 97, y + 17);
        slotWell(g, x + 115, y + 17);
        slotWell(g, x + 97, y + 35);
        slotWell(g, x + 115, y + 35);
        slotWell(g, x + 153, y + 26);

        // Main inventory remains a standard nine-column backpack grid.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                slotWell(g, x + 7 + col * 18, y + 83 + row * 18);
            }
        }

        // Five active quick-access cells, centered below the backpack.
        for (int col = 0; col < FiveSlotHotbarRules.SLOT_COUNT; col++) {
            slotWell(g, x + HOTBAR_START_X + col * 18, y + HOTBAR_Y - 1);
        }

        // Brass rivets and a tiny page-number cartouche.
        rivet(g, x + 2, y + 2);
        rivet(g, x + BOOK_WIDTH - 6, y + 2);
        rivet(g, x + 2, y + BOOK_HEIGHT - 6);
        rivet(g, x + BOOK_WIDTH - 6, y + BOOK_HEIGHT - 6);
        g.fill(x + 69, y + 155, x + 107, y + 162, 0xFF9A7546);
        g.fill(x + 70, y + 156, x + 106, y + 161, 0xFFEAD9B4);

        if (minecraft != null && minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                g, x + 51, y + 75, 30,
                (float) (x + 51) - mouseX,
                (float) (y + 75 - 50) - mouseY,
                minecraft.player
            );
        }
    }

    private static void slotWell(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF8A633C);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFFB89560);
        g.fill(x + 2, y + 2, x + 16, y + 16, 0xFFE2CFA5);
        g.fill(x + 2, y + 2, x + 16, y + 3, 0x66FFFFFF);
        g.fill(x + 2, y + 2, x + 3, y + 16, 0x66FFFFFF);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, "ЭКИПИРОВКА", 8, -9, 0xFF6A4A2A, false);
        g.drawString(font, "РЕМЕСЛО", 98, -9, 0xFF6A4A2A, false);
        g.drawString(font, "РЮКЗАК", 8, 74, 0xFF51371F, false);
        g.drawString(font, "БЫСТРЫЙ ДОСТУП: 5", 54, 132, 0xFF6A4A2A, false);
        g.drawString(font, "100 FLOORS • АТЛАС", 43, 155, 0xFF6A4A2A, false);
    }

    private static void rivet(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 5, y + 5, 0xFF563719);
        g.fill(x + 1, y + 1, x + 4, y + 4, 0xFFFFD879);
    }
}
