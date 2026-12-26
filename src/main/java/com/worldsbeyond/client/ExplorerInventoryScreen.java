package com.worldsbeyond.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Atlas-themed skin for the vanilla player inventory.
 *
 * The vanilla InventoryMenu owns immutable Slot coordinates, so this screen
 * deliberately preserves the native 176x166 layout and changes only its
 * background and decoration. This keeps click, drag, armor, crafting and
 * quick-move behavior fully compatible with Minecraft.
 */
public final class ExplorerInventoryScreen extends InventoryScreen {
    private static final int BOOK_WIDTH = 176;
    private static final int BOOK_HEIGHT = 166;

    public ExplorerInventoryScreen(Player player) {
        super(player);
        this.imageWidth = BOOK_WIDTH;
        this.imageHeight = BOOK_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("Назад"), b -> AtlasSession.returnToAtlas())
            .bounds(leftPos + 54, topPos - 22, 68, 18).build());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // A compact, open atlas page sized to the vanilla inventory menu.
        g.fill(x - 5, y - 5, x + BOOK_WIDTH + 5, y + BOOK_HEIGHT + 5, 0xFF21140D);
        g.fill(x - 3, y - 3, x + BOOK_WIDTH + 3, y + BOOK_HEIGHT + 3, 0xFFB88A4E);
        g.fill(x, y, x + BOOK_WIDTH, y + BOOK_HEIGHT, 0xFFE7D6AD);
        g.fill(x + 2, y + 2, x + BOOK_WIDTH - 2, y + BOOK_HEIGHT - 2, 0xFFF0E2BE);

        // Aged paper texture, thin engraved frame and corner ornaments.
        g.fill(x + 5, y + 5, x + BOOK_WIDTH - 5, y + 6, 0xFF9A7546);
        g.fill(x + 5, y + BOOK_HEIGHT - 6, x + BOOK_WIDTH - 5, y + BOOK_HEIGHT - 5, 0xFF9A7546);
        g.fill(x + 5, y + 5, x + 6, y + BOOK_HEIGHT - 5, 0xFF9A7546);
        g.fill(x + BOOK_WIDTH - 6, y + 5, x + BOOK_WIDTH - 5, y + BOOK_HEIGHT - 5, 0xFF9A7546);

        // Subtle section panels behind the unchanged vanilla slot layout.
        panel(g, x + 7, y + 7, x + 88, y + 80);
        panel(g, x + 91, y + 7, x + 169, y + 80);
        panel(g, x + 7, y + 82, x + 169, y + 161);

        // Brass corner studs.
        rivet(g, x + 2, y + 2);
        rivet(g, x + BOOK_WIDTH - 6, y + 2);
        rivet(g, x + 2, y + BOOK_HEIGHT - 6);
        rivet(g, x + BOOK_WIDTH - 6, y + BOOK_HEIGHT - 6);

        if (minecraft != null && minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                g, x + 51, y + 75, 30,
                (float) (x + 51) - mouseX,
                (float) (y + 75 - 50) - mouseY,
                minecraft.player
            );
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, "АТЛАС ИСКАТЕЛЯ", 8, 3, 0xFF51371F, false);
        g.drawString(font, "СНАРЯЖЕНИЕ", 8, 72, 0xFF6A4A2A, false);
        g.drawString(font, "СОБРАННОЕ", 96, 72, 0xFF51371F, false);
    }

    private static void panel(GuiGraphics g, int x1, int y1, int x2, int y2) {
        g.fill(x1, y1, x2, y2, 0xFF9A7546);
        g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, 0xFFCFB783);
        g.fill(x1 + 2, y1 + 2, x2 - 2, y2 - 2, 0xFFE4D1A5);
    }

    private static void rivet(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 5, y + 5, 0xFF563719);
        g.fill(x + 1, y + 1, x + 4, y + 4, 0xFFFFD879);
    }
}
