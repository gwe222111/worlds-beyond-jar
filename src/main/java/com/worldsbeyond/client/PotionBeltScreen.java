package com.worldsbeyond.client;

import com.worldsbeyond.core.PotionBeltMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class PotionBeltScreen extends AbstractContainerScreen<PotionBeltMenu> {
    public PotionBeltScreen(PotionBeltMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 224;
        imageHeight = 190;
        titleLabelY = 7;
        inventoryLabelY = 84;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xF0181714);
        graphics.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xF0D8C79B);
        graphics.fill(x + 4, y + 4, x + imageWidth - 4, y + 24, 0xFF493A2B);
        graphics.fill(x + 6, y + 27, x + imageWidth - 6, y + 59, 0xFFBDA77B);
        graphics.fill(x + 6, y + 88, x + imageWidth - 6, y + imageHeight - 5, 0xFFC9B487);
        for (int pocket = 0; pocket < 4; pocket++) {
            int sx = x + 7 + pocket * 22;
            graphics.fill(sx, y + 31, sx + 20, y + 53, 0xFF4A3A2C);
            graphics.fill(sx + 1, y + 32, sx + 19, y + 52, 0xFF8F7A56);
        }
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++) drawSlot(graphics, x + 7 + col * 18, y + 99 + row * 18);
        for (int col = 0; col < 9; col++) drawSlot(graphics, x + 7 + col * 18, y + 157);
    }

    private static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF514333);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF9A8662);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, Component.translatable("screen.worldsbeyond.potion_belt"), 8, 7, 0xFFFFE6B3, false);
        graphics.drawString(font, Component.translatable("screen.worldsbeyond.potion_belt.pockets"), 8, 17, 0xFF332719, false);
        graphics.drawString(font, Component.translatable("screen.worldsbeyond.potion_belt.inventory"), 8, 85, 0xFF332719, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
