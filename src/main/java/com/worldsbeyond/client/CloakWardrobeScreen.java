package com.worldsbeyond.client;

import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** A compact wardrobe that selects real Capes & Cloaks items from the player's collection. */
public final class CloakWardrobeScreen extends Screen {
    private static final int PAGE_SIZE = 12;
    private static final int COLUMNS = 3;
    private static final int TILE_WIDTH = 98;
    private static final int TILE_HEIGHT = 32;
    private static final int GAP = 7;

    private final List<String> itemIds;
    private final String currentAppearanceId;
    private final List<Tile> tiles = new ArrayList<>();
    private int page;

    private CloakWardrobeScreen(List<String> itemIds, String currentAppearanceId) {
        super(Component.translatable("screen.worldsbeyond.cloak_wardrobe"));
        this.itemIds = List.copyOf(itemIds);
        this.currentAppearanceId = currentAppearanceId == null ? "" : currentAppearanceId;
    }

    public static void open(List<String> itemIds, String currentAppearanceId) {
        Minecraft.getInstance().setScreen(new CloakWardrobeScreen(itemIds, currentAppearanceId));
    }

    @Override
    protected void init() {
        rebuildWardrobeWidgets();
    }

    private void rebuildWardrobeWidgets() {
        clearWidgets();
        tiles.clear();

        int panelWidth = COLUMNS * TILE_WIDTH + (COLUMNS - 1) * GAP;
        int left = (width - panelWidth) / 2;
        int top = Math.max(28, (height - 202) / 2);
        int pageCount = Math.max(1, (itemIds.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, pageCount - 1));

        addRenderableWidget(Button.builder(Component.translatable("screen.worldsbeyond.cloak_wardrobe.clear"),
            button -> WorldsBeyondNetwork.setCloakAppearance(""))
            .bounds(left, top - 26, 132, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.worldsbeyond.cloak_wardrobe.close"),
            button -> onClose())
            .bounds(left + panelWidth - 92, top - 26, 92, 20).build());

        int start = page * PAGE_SIZE;
        int end = Math.min(itemIds.size(), start + PAGE_SIZE);
        for (int index = start; index < end; index++) {
            String id = itemIds.get(index);
            int local = index - start;
            int x = left + (local % COLUMNS) * (TILE_WIDTH + GAP);
            int y = top + (local / COLUMNS) * (TILE_HEIGHT + GAP);
            Button button = addRenderableWidget(Button.builder(Component.empty(), clicked -> {
                WorldsBeyondNetwork.setCloakAppearance(id);
                onClose();
            }).bounds(x, y, TILE_WIDTH, TILE_HEIGHT).build());

            Item item = itemFor(id);
            if (item != null) tiles.add(new Tile(button, item.getDefaultInstance(), id));
        }

        if (pageCount > 1) {
            addRenderableWidget(Button.builder(Component.literal("‹"), button -> {
                page = Math.max(0, page - 1);
                rebuildWardrobeWidgets();
            }).bounds(left, top + 4 * (TILE_HEIGHT + GAP) + 1, 24, 20).build());

            addRenderableWidget(Button.builder(Component.literal("›"), button -> {
                page = Math.min(pageCount - 1, page + 1);
                rebuildWardrobeWidgets();
            }).bounds(left + panelWidth - 24, top + 4 * (TILE_HEIGHT + GAP) + 1, 24, 20).build());
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int panelWidth = COLUMNS * TILE_WIDTH + (COLUMNS - 1) * GAP;
        int left = (width - panelWidth) / 2 - 9;
        int top = Math.max(28, (height - 202) / 2) - 36;
        graphics.fill(left, top, left + panelWidth + 18, top + 216, 0xD91B1712);
        graphics.fill(left, top, left + panelWidth + 18, top + 2, 0xFFC49A55);
        graphics.drawCenteredString(font, title, width / 2, top + 8, 0xFFF4E7C8);
        Component subtitle = itemIds.isEmpty()
            ? Component.translatable("screen.worldsbeyond.cloak_wardrobe.empty")
            : Component.translatable("screen.worldsbeyond.cloak_wardrobe.owned", itemIds.size());
        graphics.drawCenteredString(font, subtitle, width / 2, top + 21, 0xFFBDAF95);

        super.render(graphics, mouseX, mouseY, partialTick);

        for (Tile tile : tiles) {
            int x = tile.button().getX();
            int y = tile.button().getY();
            graphics.renderItem(tile.stack(), x + 5, y + 8);
            Item item = tile.stack().getItem();
            String name = Component.translatable(item.getDescriptionId()).getString();
            if (name.length() > 18) name = font.plainSubstrByWidth(name, 70) + "…";
            int color = tile.id().equals(currentAppearanceId) ? 0xFFFFD36A : 0xFFE9E0D0;
            if (tile.id().equals(currentAppearanceId)) name += " ✓";
            graphics.drawString(font, name, x + 25, y + 12, color, false);
        }

        if (itemIds.isEmpty()) {
            graphics.drawCenteredString(font,
                Component.translatable("screen.worldsbeyond.cloak_wardrobe.find_first"),
                width / 2, top + 96, 0xFFE9E0D0);
        }
    }

    private static Item itemFor(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? null : ForgeRegistries.ITEMS.getValue(location);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Tile(Button button, ItemStack stack, String id) {}
}
