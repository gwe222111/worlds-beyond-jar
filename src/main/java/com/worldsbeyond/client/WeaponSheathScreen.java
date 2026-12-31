package com.worldsbeyond.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.worldsbeyond.core.WeaponSheathMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Compact parchment-style panel for the sheath's four potion cells and combat status. */
public final class WeaponSheathScreen extends AbstractContainerScreen<WeaponSheathMenu> {
    public WeaponSheathScreen(WeaponSheathMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 224;
        this.imageHeight = 222;
        this.inventoryLabelY = 116;
        this.titleLabelY = 7;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xF0181714);
        graphics.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xF0D8C79B);
        graphics.fill(x + 4, y + 4, x + imageWidth - 4, y + 25, 0xFF493A2B);
        graphics.fill(x + 6, y + 27, x + imageWidth - 6, y + 57, 0xFFBDA77B);
        graphics.fill(x + 6, y + 63, x + imageWidth - 6, y + 111, 0xFFD0BE91);
        graphics.fill(x + 6, y + 121, x + imageWidth - 6, y + imageHeight - 5, 0xFFC9B487);

        // Potion compartments.
        for (int i = 0; i < 4; i++) {
            int sx = x + 7 + i * 22;
            graphics.fill(sx, y + 31, sx + 20, y + 51, 0xFF4A3A2C);
            graphics.fill(sx + 1, y + 32, sx + 19, y + 50, 0xFF8F7A56);
        }
        // Player inventory slots.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(graphics, x + 7 + col * 18, y + 129 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) drawSlot(graphics, x + 7 + col * 18, y + 187);
        RenderSystem.disableDepthTest();
    }

    private static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF514333);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF9A8662);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, "Ножны • снаряжение", 8, 8, 0xFFFFE6B3, false);
        graphics.drawString(font, "4 ячейки зелий • " + menu.status(0) + " в каждой",
            8, 18, 0xFF332719, false);

        graphics.drawString(font, "Стрелы: " + menu.status(1), 8, 67, 0xFF332719, false);
        graphics.drawString(font, "Состояние: " + menu.status(7) + "%", 116, 67, 0xFF332719, false);

        int loaded = menu.status(2);
        String loadedText = loaded < 0 ? "—" : loaded + " заряж.";
        int reload = menu.status(3);
        String reloadText = reload >= 0 ? reload == 0 ? "готов" : reload + " с"
            : loaded >= 0 ? loaded > 0 ? "заряжен" : "нужна перезарядка" : "—";
        graphics.drawString(font, "Арбалет: " + loadedText, 8, 80, 0xFF332719, false);
        graphics.drawString(font, "Перезарядка: " + reloadText, 116, 80, 0xFF332719, false);
        graphics.drawString(font, "Укрепление: " + menu.status(8) + "/3",
            8, 93, 0xFF332719, false);

        int artifactCooldown = menu.status(4);
        graphics.drawString(font, "Артефакт: "
            + (artifactCooldown <= 0 ? "готов" : artifactCooldown + " с"),
            116, 93, 0xFF332719, false);
        int occupied = menu.status(10) + menu.status(11);
        int capacity = Math.max(1, menu.status(9));
        graphics.drawString(font, "Петли: " + occupied + "/" + capacity,
            8, 105, 0xFF332719, false);

        graphics.drawString(font, "Оружие: " + menu.status(5) + "/100",
            116, 105, 0xFF332719, false);
        graphics.drawString(font, "Ткань: " + menu.status(6) + "/100",
            8, 118, 0xFF332719, false);
        graphics.drawString(font, "Инвентарь", 8, 130, 0xFF332719, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
