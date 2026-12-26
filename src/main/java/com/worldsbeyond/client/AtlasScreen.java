package com.worldsbeyond.client;

import com.worldsbeyond.core.AdditionalStoryCatalog;
import com.worldsbeyond.core.AdditionalStoryProgress;
import com.worldsbeyond.core.AtlasDiscovery;
import com.worldsbeyond.core.FloorCatalog;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.Util;
import com.mojang.math.Axis;
import software.bernie.geckolib.animatable.GeoItem;

import java.util.List;
import java.util.Random;

public final class AtlasScreen extends Screen {
    private final List<AtlasDiscovery.Marker> markers;
    private final List<AdditionalStoryCatalog.Story> stories;
    private final List<AdditionalStoryProgress.State> storyStates;
    private final int floor;
    private final int highestUnlockedFloor;
    private final int explorationPercent;
    private final String patronName;
    private final int favor;
    private final int points;
    private final int playerX;
    private final int playerZ;
    private final byte[] terrainBiomes;
    private final byte[] terrainHeights;
    private final String transitionAnimation;
    private final long transitionStartedAt;

    public AtlasScreen(List<AtlasDiscovery.Marker> markers, String patronName, int favor, int points,
                       int floor, int playerX, int playerZ, int highestUnlockedFloor, int explorationPercent,
                       byte[] terrainBiomes, byte[] terrainHeights,
                       List<AdditionalStoryCatalog.Story> stories,
                       List<AdditionalStoryProgress.State> storyStates, String transitionAnimation) {
        super(Component.literal("Атлас искателя"));
        this.markers = List.copyOf(markers);
        this.patronName = patronName;
        this.favor = favor;
        this.points = points;
        this.floor = Math.max(1, Math.min(100, floor));
        this.highestUnlockedFloor = Math.max(this.floor, Math.min(100, highestUnlockedFloor));
        this.explorationPercent = Math.max(0, Math.min(100, explorationPercent));
        this.playerX = playerX;
        this.playerZ = playerZ;
        this.terrainBiomes = terrainBiomes == null ? new byte[1089] : terrainBiomes.clone();
        this.terrainHeights = terrainHeights == null ? new byte[1089] : terrainHeights.clone();
        this.stories = List.copyOf(stories);
        this.storyStates = List.copyOf(storyStates);
        this.transitionAnimation = transitionAnimation;
        this.transitionStartedAt = Util.getMillis();
    }

    public static void open(List<AtlasDiscovery.Marker> markers, String patronName,
                            int favor, int points, int floor, int playerX, int playerZ,
                            int highestUnlockedFloor, int explorationPercent,
                            byte[] terrainBiomes, byte[] terrainHeights,
                            List<AdditionalStoryCatalog.Story> stories,
                            List<AdditionalStoryProgress.State> storyStates) {
        boolean returningToOpenAtlas = AtlasSession.isAtlasVisible();
        AtlasScreen screen = new AtlasScreen(markers, patronName, favor, points, floor, playerX, playerZ,
            highestUnlockedFloor, explorationPercent, terrainBiomes, terrainHeights, stories, storyStates,
            returningToOpenAtlas ? "page_turn" : "open");
        AtlasSession.remember(screen);
        net.minecraft.client.Minecraft.getInstance().setScreen(screen);
        screen.triggerTransitionAnimation();
    }

    @Override
    protected void init() {
        int left = width / 2 - 260;
        int top = height / 2 - 170;
        addRenderableWidget(Button.builder(Component.literal("‹"),
            button -> WorldsBeyondNetwork.requestAtlasFloor(floor - 1))
            .bounds(left + 8, top + 8, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("›"),
            button -> WorldsBeyondNetwork.requestAtlasFloor(Math.min(highestUnlockedFloor, floor + 1)))
            .bounds(left + 36, top + 8, 24, 20).build());
        // Physical index ribbons along the outer page edge. Each bookmark opens its own section.
        addBookmark("КАРТА", left + 505, top + 48, 0xFF477A65,
            button -> { /* The map is the current page. */ });
        addBookmark("БОГ", left + 505, top + 91, 0xFF7652A0,
            button -> DivineClientScreens.openSelection());
        addBookmark("КНИГИ", left + 505, top + 134, 0xFF9A713B,
            button -> TalentBookScreen.open());
        addBookmark("ИСТ.", left + 505, top + 177, 0xFF9A4E48,
            button -> StoryJournalScreen.open(floor, stories, storyStates));
        addBookmark("ИНВ.", left + 505, top + 220, 0xFF477D91,
            button -> {
                if (minecraft != null && minecraft.player != null)
                    AtlasSession.openSection(new ExplorerInventoryScreen(minecraft.player));
            });

        // Ten-by-ten floor index. Locked floors are visible as silhouettes but cannot be opened.
        int panelX = left + 272;
        int gridY = top + 76;
        for (int number = 1; number <= 100; number++) {
            final int targetFloor = number;
            int column = (number - 1) % 10;
            int row = (number - 1) / 10;
            String label = number == floor ? "◆" + number : Integer.toString(number);
            Button button = Button.builder(Component.literal(label),
                click -> WorldsBeyondNetwork.requestAtlasFloor(targetFloor))
                .bounds(panelX + column * 22, gridY + row * 16, 21, 15).build();
            button.active = number <= highestUnlockedFloor;
            addRenderableWidget(button);
        }
    }

    private void addBookmark(String label, int x, int y, int color,
                             java.util.function.Consumer<Button> action) {
        Button bookmark = Button.builder(Component.literal(label), button -> action.accept(button))
            .bounds(x, y, 48, 24).build();
        addRenderableWidget(bookmark);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        if (renderBookTransition(graphics)) return;
        int left = width / 2 - 260;
        int top = height / 2 - 170;
        // Full two-page traveler's book: leather cover, gilt page edges and a visible central binding.
        graphics.fill(left - 5, top - 4, left + 525, top + 344, 0xFF24160D);
        graphics.fill(left - 2, top - 2, left + 522, top + 342, 0xFF8A6035);
        graphics.fill(left, top, left + 520, top + 340, 0xFFB88A4E);
        graphics.fill(left + 7, top + 7, left + 257, top + 333, 0xFFEAD9B4);
        graphics.fill(left + 263, top + 7, left + 513, top + 333, 0xFFEAD9B4);
        graphics.fill(left + 10, top + 10, left + 254, top + 330, 0xFFF0E3C5);
        graphics.fill(left + 266, top + 10, left + 510, top + 330, 0xFFF0E3C5);
        graphics.fill(left + 254, top + 7, left + 266, top + 333, 0xFF8C633B);
        graphics.fill(left + 257, top + 7, left + 263, top + 333, 0xFF6D482B);
        graphics.fill(left + 258, top + 10, left + 262, top + 330, 0xFFB58B55);
        drawPageWear(graphics, left, top);
        // Page ruling and engraved corner ornaments make both halves read as paper pages.
        for (int line = 0; line < 5; line++) {
            int yy = top + 42 + line * 5;
            graphics.fill(left + 16, yy, left + 245, yy + 1, 0x1E765A37);
            graphics.fill(left + 275, yy, left + 504, yy + 1, 0x1E765A37);
        }
        graphics.fill(left + 12, top + 12, left + 22, top + 14, 0xFF9B7748);
        graphics.fill(left + 12, top + 12, left + 14, top + 22, 0xFF9B7748);
        graphics.fill(left + 498, top + 12, left + 508, top + 14, 0xFF9B7748);
        graphics.fill(left + 506, top + 12, left + 508, top + 22, 0xFF9B7748);
        graphics.fill(left + 12, top + 326, left + 22, top + 328, 0xFF9B7748);
        graphics.fill(left + 12, top + 318, left + 14, top + 328, 0xFF9B7748);
        graphics.fill(left + 498, top + 326, left + 508, top + 328, 0xFF9B7748);
        graphics.fill(left + 506, top + 318, left + 508, top + 328, 0xFF9B7748);
        graphics.fill(left + 14, top + 33, left + 506, top + 34, 0xFF9A7546);
        // Cloth ribbons emerge from the fore-edge; the raised colored ends sit beneath their controls.
        int[] bookmarkColors = {0xFF477A65, 0xFF7652A0, 0xFF9A713B, 0xFF9A4E48, 0xFF477D91};
        for (int i = 0; i < bookmarkColors.length; i++) {
            int by = top + 51 + i * 43;
            graphics.fill(left + 512, by + 3, left + 536, by + 23, 0xFF4A3424);
            graphics.fill(left + 511, by + 1, left + 534, by + 21, bookmarkColors[i]);
            graphics.fill(left + 511, by + 1, left + 515, by + 21, 0x66FFFFFF);
            graphics.fill(left + 531, by + 17, left + 534, by + 21, 0xFF302016);
        }
        graphics.drawCenteredString(font, title, width / 2, top + 13, 0xFF51371F);
        // Render the actual GeckoLib-backed Explorer Atlas item in the GUI header.
        if (minecraft != null && minecraft.player != null) {
            ItemStack atlasStack = minecraft.player.getMainHandItem().getItem() instanceof com.worldsbeyond.core.ExplorerAtlasItem
                ? minecraft.player.getMainHandItem()
                : (minecraft.player.getOffhandItem().getItem() instanceof com.worldsbeyond.core.ExplorerAtlasItem
                    ? minecraft.player.getOffhandItem() : ItemStack.EMPTY);
            if (!atlasStack.isEmpty()) {
                graphics.pose().pushPose();
                graphics.pose().translate(left + 486, top + 37, 0);
                graphics.pose().scale(1.4F, 1.4F, 1.4F);
                graphics.renderItem(atlasStack, 0, 0);
                graphics.pose().popPose();
            }
        }

        graphics.drawString(font, "ЭТАЖ " + floor + "/100", left + 70, top + 13, 0xFF8A5525, false);
        graphics.drawString(font, FloorCatalog.getZone(floor).title(), left + 135, top + 13,
            0xFF68472A, false);
        graphics.drawString(font, "КАРТА ПУТЕШЕСТВИЙ", left + 16, top + 45, 0xFF76502D, false);
        graphics.drawString(font, "УКАЗАТЕЛЬ ИСТОРИЙ", left + 278, top + 45, 0xFF76502D, false);
        if (!patronName.isBlank()) {
            graphics.drawString(font, "Покровитель: " + patronName + " • Благосклонность: "
                + favor + " • Очки: " + points, left + 12, top + 40, 0xFFB8C7B8, false);
        } else {
            graphics.drawString(font, "Покровитель не выбран", left + 12, top + 40, 0xFFDDDDDD, false);
        }

        int mapX = left + 12, mapY = top + 62, mapW = 238, mapH = 242;
        boolean antiqueAtlasRendered = drawAntiqueAtlasMap(graphics, mapX, mapY, mapW, mapH);
        if (!antiqueAtlasRendered) {
            drawFloorMap(graphics, mapX, mapY, mapW, mapH);
        }
        drawMapMarkers(graphics, mapX + 10, mapY + 27, mapW - 20, mapH - 39);
        if (markers.isEmpty()) {
            graphics.drawCenteredString(font, "Пока нет открытых отметок",
                mapX + mapW / 2, mapY + mapH / 2, 0xFF5C4A31);
        }
        graphics.drawString(font, "Твоя позиция: " + playerX + ", " + playerZ,
            mapX + 8, mapY + mapH - 17, 0xFF49371F, false);
        graphics.drawString(font, "◆ Арена босса", mapX + 8, mapY + mapH + 3, 0xFFFF5148, false);
        graphics.drawString(font, "✚ Начало сюжета", mapX + 116, mapY + mapH + 3, 0xFF62B7FF, false);
        graphics.drawString(font, "Метки открываются при приближении к месту",
            mapX + 8, mapY + mapH + 15, 0xFFBBBBBB, false);

        int panelX = left + 272;
        graphics.drawString(font, "Этажи Атласа", panelX, top + 65, 0xFFE7D8A5, false);
        graphics.drawString(font, "Исследовано: " + explorationPercent + "%", panelX, top + 245, 0xFFE7D8A5, false);
        graphics.fill(panelX, top + 258, panelX + 214, top + 264, 0xFF493B2A);
        graphics.fill(panelX, top + 258,
            panelX + Math.max(0, Math.min(214, 214 * explorationPercent / 100)), top + 264,
            0xFF78A85B);
        graphics.drawString(font, "Найденные места: " + markers.size(), panelX, top + 270, 0xFFE7D8A5, false);
        graphics.drawString(font, "Открыто: " + highestUnlockedFloor + "/100",
            panelX + 142, top + 65, 0xFFB8C7B8, false);
        graphics.drawString(font, "◆ — выбранный; серые — закрыты",
            panelX, top + 277, 0xFFBBBBBB, false);

        graphics.drawString(font, "Истории этого этажа", panelX, top + 290, 0xFFE7D8A5, false);
        int shown = Math.min(3, stories.size());
        for (int i = 0; i < shown; i++) {
            AdditionalStoryCatalog.Story story = stories.get(i);
            AdditionalStoryProgress.State state = storyStates.get(i);
            int color = switch (story.difficulty()) {
                case EASY -> 0xFF83D58B;
                case MEDIUM -> 0xFFFFD166;
                case HARD -> 0xFFFF7777;
                case VERY_HARD -> 0xFFCE66FF;
            };
            graphics.drawString(font, story.title() + " — " + difficultyName(story.difficulty())
                + " • " + stateName(state), panelX, top + 304 + i * 10, color, false);
        }
        if (stories.size() > shown) {
            graphics.drawString(font, "И ещё " + (stories.size() - shown) + " историй в журнале.",
                panelX, top + 334, 0xFFBBBBBB, false);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void triggerTransitionAnimation() {
        if (minecraft == null || minecraft.player == null || transitionAnimation == null) return;
        ItemStack stack = minecraft.player.getMainHandItem().getItem()
            instanceof com.worldsbeyond.core.ExplorerAtlasItem ? minecraft.player.getMainHandItem()
            : (minecraft.player.getOffhandItem().getItem() instanceof com.worldsbeyond.core.ExplorerAtlasItem
                ? minecraft.player.getOffhandItem() : ItemStack.EMPTY);
        if (stack.getItem() instanceof com.worldsbeyond.core.ExplorerAtlasItem atlas) {
            atlas.triggerAnim(minecraft.player, GeoItem.getId(stack), "AtlasActions", transitionAnimation);
        }
    }

    /**
     * Plays the actual GeckoLib book model as a 3D transition before revealing the atlas spread.
     * The opening and page-turn animations are rendered in GUI display context, not only in hand.
     */
    private boolean renderBookTransition(GuiGraphics graphics) {
        if (minecraft == null || minecraft.player == null || transitionAnimation == null) return false;
        long duration = transitionAnimation.equals("page_turn") ? 620L : 900L;
        float progress = Math.min(1.0F, Math.max(0.0F,
            (Util.getMillis() - transitionStartedAt) / (float) duration));
        if (progress >= 1.0F) return false;

        ItemStack atlasStack = minecraft.player.getMainHandItem().getItem()
            instanceof com.worldsbeyond.core.ExplorerAtlasItem
                ? minecraft.player.getMainHandItem()
                : (minecraft.player.getOffhandItem().getItem()
                    instanceof com.worldsbeyond.core.ExplorerAtlasItem
                    ? minecraft.player.getOffhandItem() : ItemStack.EMPTY);
        if (atlasStack.isEmpty()) return false;

        int centerX = width / 2;
        int centerY = height / 2;
        float eased = progress * progress * (3.0F - 2.0F * progress);
        float scale = transitionAnimation.equals("page_turn")
            ? 10.0F - eased * 1.5F : 11.5F - eased * 2.0F;
        float yaw = transitionAnimation.equals("page_turn")
            ? 28.0F * (1.0F - eased) : 52.0F * (1.0F - eased);

        // A soft leather-coloured stage keeps the 3D model readable during the transition.
        graphics.fill(0, 0, width, height, 0xE51A120D);
        graphics.fill(centerX - 150, centerY + 92, centerX + 150, centerY + 100, 0x663B2414);
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 180.0F);
        graphics.pose().mulPose(Axis.YP.rotationDegrees(yaw));
        graphics.pose().mulPose(Axis.XP.rotationDegrees(-12.0F));
        graphics.pose().scale(scale, scale, scale);
        graphics.renderItem(atlasStack, -8, -8);
        graphics.pose().popPose();
        graphics.drawCenteredString(font, transitionAnimation.equals("page_turn")
            ? "Перелистываем страницы…" : "Открываем атлас…", centerX, centerY + 116, 0xFFEAD9B4);
        return true;
    }

    /**
     * Ages the paper progressively with the floor number. The wear is deterministic,
     * so stains, foxing and torn edges do not flicker between frames.
     */
    private void drawPageWear(GuiGraphics graphics, int left, int top) {
        int age = Math.max(0, Math.min(100, floor - 1));
        if (age == 0) return;
        Random wear = new Random(0x41A71A5L + age * 7919L);
        int marks = 3 + age / 2;
        int stainAlpha = Math.min(92, 12 + age * 3 / 4);
        int stain = (stainAlpha << 24) | 0x76512B;
        for (int i = 0; i < marks; i++) {
            boolean rightPage = wear.nextBoolean();
            int pageLeft = rightPage ? left + 266 : left + 10;
            int x = pageLeft + 8 + wear.nextInt(228);
            int y = top + 18 + wear.nextInt(296);
            int radius = 2 + wear.nextInt(3 + age / 18);
            graphics.fill(x, y, Math.min(pageLeft + 238, x + radius * 2),
                Math.min(top + 330, y + radius), stain);
            if (age > 24 && i % 3 == 0) {
                graphics.fill(x + 2, y + radius, Math.min(pageLeft + 238, x + radius * 2),
                    Math.min(top + 330, y + radius + 2), 0x3370442A);
            }
        }
        // Increasingly softened and chipped outer paper edges.
        int chips = age / 5;
        for (int i = 0; i < chips; i++) {
            int y = top + 18 + wear.nextInt(294);
            int width = 1 + wear.nextInt(1 + age / 22);
            graphics.fill(left + 7, y, left + 7 + width, y + 1 + wear.nextInt(2), 0xFFB88A4E);
            graphics.fill(left + 513 - width, y, left + 513, y + 1 + wear.nextInt(2), 0xFFB88A4E);
        }
        if (age > 15) {
            int fold = Math.min(9, 1 + age / 12);
            graphics.fill(left + 10, top + 10, left + 10 + fold, top + 11, 0x55714B2D);
            graphics.fill(left + 510 - fold, top + 329, left + 510, top + 330, 0x66714B2D);
        }
        if (age > 45) {
            graphics.fill(left + 8, top + 7, left + 28, top + 9, 0x66714B2D);
            graphics.fill(left + 492, top + 331, left + 512, top + 333, 0x66714B2D);
        }
    }

    /**
     * Draws the real saved Antique Atlas tiles directly on the left page.
     * Antique Atlas remains the map-data and biome-texture backend; this screen
     * only supplies a clipped viewport inside the Worlds Beyond book.
     */
    private boolean drawAntiqueAtlasMap(GuiGraphics graphics, int x, int y, int w, int h) {
        if (minecraft == null || minecraft.level == null || minecraft.player == null) return false;
        ItemStack stack = minecraft.player.getMainHandItem().getItem()
            instanceof com.worldsbeyond.core.ExplorerAtlasItem
                ? minecraft.player.getMainHandItem()
                : (minecraft.player.getOffhandItem().getItem()
                    instanceof com.worldsbeyond.core.ExplorerAtlasItem
                    ? minecraft.player.getOffhandItem() : ItemStack.EMPTY);
        if (stack.isEmpty()) return false;

        try {
            int atlasId = hunternif.mc.impl.atlas.item.AtlasItem.getAtlasID(stack);
            int centerChunkX = Math.floorDiv(playerX, 16);
            int centerChunkZ = Math.floorDiv(playerZ, 16);
            int chunksAcross = 28;
            int minChunkX = centerChunkX - chunksAcross / 2;
            int minChunkZ = centerChunkZ - chunksAcross / 2;
            hunternif.mc.impl.atlas.util.Rect scope = new hunternif.mc.impl.atlas.util.Rect(
                minChunkX, minChunkZ, minChunkX + chunksAcross - 1, minChunkZ + chunksAcross - 1);

            graphics.fill(x, y, x + w, y + h, 0xFF49331F);
            graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFE8D6A8);
            graphics.drawString(font, "КАРТА ПУТЕШЕСТВЕННИКА", x + 9, y + 8, 0xFF49371F, false);

            int innerX = x + 5;
            int innerY = y + 22;
            int innerW = w - 10;
            int innerH = h - 45;
            graphics.fill(innerX, innerY, innerX + innerW, innerY + innerH, 0xFFD5C294);
            graphics.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);

            hunternif.mc.api.client.AtlasClientAPI.getTileAPI()
                .getTiles(minecraft.level, atlasId, scope, 1)
                .forEach(quartet -> {
                    for (hunternif.mc.impl.atlas.client.SubTile subtile : quartet) {
                        if (subtile.tile == null) continue;
                        int drawX = innerX + (subtile.x + 1) * 4;
                        int drawY = innerY + (subtile.y + 1) * 4;
                        if (drawX + 4 < innerX || drawY + 4 < innerY
                            || drawX >= innerX + innerW || drawY >= innerY + innerH) continue;
                        hunternif.mc.impl.atlas.client.texture.ITexture texture =
                            hunternif.mc.impl.atlas.client.TileTextureMap.instance().getTexture(subtile);
                        if (texture != null) {
                            texture.draw(graphics, drawX, drawY, 4, 4,
                                subtile.getTextureU() * 8, subtile.getTextureV() * 8, 8, 8);
                        }
                    }
                });
            graphics.disableScissor();

            int playerMapX = innerX + (centerChunkX - minChunkX) * 8 + 4;
            int playerMapY = innerY + (centerChunkZ - minChunkZ) * 8 + 4;
            graphics.fill(playerMapX - 4, playerMapY - 4, playerMapX + 5, playerMapY + 5, 0xFFFFD34F);
            graphics.fill(playerMapX - 1, playerMapY - 7, playerMapX + 2, playerMapY - 4, 0xFFFFD34F);
            graphics.fill(playerMapX - 1, playerMapY + 5, playerMapX + 2, playerMapY + 8, 0xFFFFD34F);
            graphics.drawString(font, "МАСШТАБ • 28 × 28 ЧАНКОВ", x + 9, y + h - 15, 0xFF49371F, false);
            drawCompassRose(graphics, x + w - 22, y + 34);
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    /** Draws sampled Minecraft terrain as a safe fallback when no Antique Atlas data is available. */
    private void drawFloorMap(GuiGraphics graphics, int x, int y, int w, int h) {
        // A traveler's field map: worn leather edge, warm parchment and inked cartography.
        graphics.fill(x, y, x + w, y + h, 0xFF49331F);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFD8C08A);
        graphics.fill(x + 4, y + 4, x + w - 4, y + h - 4, 0xFFE8D6A8);
        graphics.fill(x + 6, y + 6, x + w - 6, y + h - 6, 0xFFB69A68);
        int innerX = x + 9, innerY = y + 23;
        int innerW = w - 18, innerH = h - 46;
        graphics.fill(innerX, innerY, innerX + innerW, innerY + innerH, 0xFFD5C294);
        int size = 33;
        for (int row = 0; row < size; row++) {
            int y0 = innerY + row * innerH / size;
            int y1 = innerY + (row + 1) * innerH / size;
            for (int column = 0; column < size; column++) {
                int index = row * size + column;
                int x0 = innerX + column * innerW / size;
                int x1 = innerX + (column + 1) * innerW / size;
                int type = index < terrainBiomes.length ? terrainBiomes[index] & 255 : 0;
                if (type == 0) {
                    graphics.fill(x0, y0, x1, y1, ((row + column) % 2 == 0)
                        ? 0xFFBDAA7D : 0xFFC9B98F);
                    if ((row * 3 + column * 5) % 7 == 0) {
                        graphics.fill(x0 + 1, y0 + 1, Math.min(x1, x0 + 3),
                            Math.min(y1, y0 + 2), 0x66866F4D);
                    }
                    continue;
                }
                int base = switch (type) {
                    case 1 -> 0xFF426F86;
                    case 2 -> 0xFF679EAA;
                    case 3 -> 0xFF9EAD69;
                    case 4 -> 0xFF547B45;
                    case 5 -> 0xFFC7A05E;
                    case 6 -> 0xFFD4E0DF;
                    case 7 -> 0xFF77766E;
                    case 8 -> 0xFF66806A;
                    default -> 0xFF9A9879;
                };
                int height = index < terrainHeights.length ? terrainHeights[index] & 255 : 128;
                int shade = (height - 96) / 9;
                graphics.fill(x0, y0, x1, y1, shade(base, shade));
                if (height > 175 && type != 1 && type != 2) {
                    graphics.fill(x0, y0, x1, Math.min(y1, y0 + 1), 0x558C8170);
                }
            }
        }
        drawCartographerInk(graphics, innerX, innerY, innerW, innerH);
        // Double-line engraved frame and corner registration marks.
        graphics.fill(x + 5, y + 19, x + w - 5, y + 20, 0x99533E27);
        graphics.fill(x + 5, y + h - 20, x + w - 5, y + h - 19, 0x99533E27);
        graphics.drawString(font, "КАРТА ПУТЕШЕСТВЕННИКА", x + 9, y + 8, 0xFF49371F, false);
        graphics.drawString(font, "МАСШТАБ • 128 × 128 ЧАНКОВ", x + 9, y + h - 15, 0xFF49371F, false);
        drawCompassRose(graphics, x + w - 22, y + 34);
        graphics.fill(x + 5, y + 21, x + 7, y + 23, 0xFF765333);
        graphics.fill(x + w - 7, y + 21, x + w - 5, y + 23, 0xFF765333);
        graphics.fill(x + 5, y + h - 23, x + 7, y + h - 21, 0xFF765333);
        graphics.fill(x + w - 7, y + h - 23, x + w - 5, y + h - 21, 0xFF765333);
    }

    /** Adds subtle hand-inked relief lines and explorer's route marks over the sampled terrain. */
    private void drawCartographerInk(GuiGraphics graphics, int x, int y, int w, int h) {
        // Fine contour strokes imitate elevation lines on a printed hiking map.
        for (int band = 0; band < 7; band++) {
            int previousX = x;
            int previousY = y + 10 + band * Math.max(8, h / 8);
            for (int step = 1; step <= 36; step++) {
                int nextX = x + step * w / 36;
                double wave = Math.sin(step * 0.34 + band * 0.91) * 5.0
                    + Math.sin(step * 0.13 + band * 1.7) * 3.0;
                int nextY = y + 10 + band * Math.max(8, h / 8) + (int) wave;
                if (nextY >= y + 2 && nextY < y + h - 2) {
                    drawMapLine(graphics, previousX, previousY, nextX, nextY, 0x553F684A);
                }
                previousX = nextX;
                previousY = nextY;
            }
        }
        // Light inked trail dashes radiate from the explorer's current position.
        int cx = x + w / 2;
        int cy = y + h / 2;
        for (int i = 0; i < 10; i++) {
            int px = cx + (i - 5) * 3;
            graphics.fill(px, cy + 14 + (i % 3), px + 2, cy + 16 + (i % 3), 0x886B5635);
        }
    }

    /** Traditional eight-point compass rose, drawn directly onto the parchment. */
    private void drawCompassRose(GuiGraphics graphics, int cx, int cy) {
        graphics.drawCenteredString(font, "N", cx, cy - 21, 0xFF49371F);
        graphics.fill(cx - 1, cy - 15, cx + 2, cy + 15, 0xFF6B4426);
        graphics.fill(cx - 15, cy - 1, cx + 15, cy + 2, 0xFF6B4426);
        graphics.fill(cx - 1, cy - 15, cx + 2, cy - 1, 0xFFB13F2E);
        graphics.fill(cx - 1, cy + 2, cx + 2, cy + 15, 0xFFE8D6A8);
        graphics.fill(cx - 15, cy - 1, cx - 1, cy + 2, 0xFFE8D6A8);
        graphics.fill(cx + 2, cy - 1, cx + 15, cy + 2, 0xFFB13F2E);
        graphics.fill(cx - 3, cy - 3, cx + 4, cy + 4, 0xFF49371F);
    }

    private int shade(int color, int amount) {
        int red = Math.max(0, Math.min(255, ((color >> 16) & 255) + amount));
        int green = Math.max(0, Math.min(255, ((color >> 8) & 255) + amount));
        int blue = Math.max(0, Math.min(255, (color & 255) + amount));
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private void drawMountain(GuiGraphics graphics, int x, int y, int size, int color, boolean snow) {
        for (int row = 0; row < size; row++) {
            int half = row;
            graphics.fill(x - half, y + row - size, x + half + 1, y + row - size + 1, color);
        }
        if (snow) {
            graphics.fill(x - 2, y - size + 2, x + 3, y - size + 4, 0xFFE8E8D8);
        } else {
            graphics.fill(x - 1, y - size + 2, x + 2, y - size + 3, 0xFFD8C69A);
        }
    }

    private void drawTree(GuiGraphics graphics, int x, int y, int color) {
        graphics.fill(x - 1, y - 2, x + 2, y + 5, 0xFF65462B);
        graphics.fill(x - 4, y - 5, x + 5, y, color);
        graphics.fill(x - 3, y - 8, x + 4, y - 3, 0xFF3D5A36);
    }

    private void drawRuinsSymbol(GuiGraphics graphics, int x, int y, int color) {
        graphics.fill(x - 4, y - 5, x - 1, y + 4, color);
        graphics.fill(x + 2, y - 5, x + 5, y + 4, color);
        graphics.fill(x - 4, y - 6, x + 5, y - 4, color);
        graphics.fill(x - 5, y + 4, x + 6, y + 6, color);
    }

    private void drawMapLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int dx = Math.abs(x2 - x1), sx = x1 < x2 ? 1 : -1;
        int dy = -Math.abs(y2 - y1), sy = y1 < y2 ? 1 : -1;
        int error = dx + dy;
        while (true) {
            graphics.fill(x1, y1, x1 + 2, y1 + 2, color);
            if (x1 == x2 && y1 == y2) break;
            int twice = 2 * error;
            if (twice >= dy) { error += dy; x1 += sx; }
            if (twice <= dx) { error += dx; y1 += sy; }
        }
    }

    private void drawMapMarkers(GuiGraphics graphics, int x, int y, int w, int h) {
        final double radius = 1024.0D;
        for (AtlasDiscovery.Marker marker : markers) {
            double dx = marker.x() - playerX;
            double dz = marker.z() - playerZ;
            if (Math.abs(dx) > radius || Math.abs(dz) > radius) continue;
            int px = x + w / 2 + (int) Math.round((dx / radius) * (w / 2 - 5));
            int pz = y + h / 2 + (int) Math.round((dz / radius) * (h / 2 - 5));
            String kind = marker.kind();
            if (kind.equals("BOSS_ARENA")) {
                // Red diamond: discovered boss arena.
                graphics.fill(px - 1, pz - 4, px + 2, pz - 1, 0xFFFF5148);
                graphics.fill(px - 4, pz - 1, px + 5, pz + 2, 0xFFFF5148);
                graphics.fill(px - 1, pz + 2, px + 2, pz + 5, 0xFFFF5148);
                graphics.fill(px - 1, pz - 1, px + 2, pz + 2, 0xFF7A1717);
            } else if (kind.equals("STORY_SITE")) {
                // Blue cross: discovered story entrance.
                graphics.fill(px - 2, pz - 4, px + 3, pz + 5, 0xFF62B7FF);
                graphics.fill(px - 4, pz - 2, px + 5, pz + 3, 0xFF62B7FF);
                graphics.fill(px - 1, pz - 1, px + 2, pz + 2, 0xFF173B75);
            } else {
                graphics.fill(px - 3, pz - 3, px + 4, pz + 4,
                    kind.equals("MAIN_STORY") ? 0xFFFFD34F : 0xFF59442B);
            }
        }
        int cx = x + w / 2;
        int cz = y + h / 2;
        graphics.fill(cx - 4, cz - 4, cx + 5, cz + 5, 0xFFFFD34F);
        graphics.fill(cx - 1, cz - 7, cx + 2, cz - 4, 0xFFFFD34F);
        graphics.fill(cx - 1, cz + 5, cx + 2, cz + 8, 0xFFFFD34F);
        graphics.fill(cx - 7, cz - 1, cx - 4, cz + 2, 0xFFFFD34F);
        graphics.fill(cx + 5, cz - 1, cx + 8, cz + 2, 0xFFFFD34F);
    }

    private static String difficultyName(AdditionalStoryCatalog.Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> "Лёгкая";
            case MEDIUM -> "Средняя";
            case HARD -> "Высокая";
            case VERY_HARD -> "Очень высокая";
        };
    }

    private static String stateName(AdditionalStoryProgress.State state) {
        return switch (state) {
            case NOT_STARTED -> "Не начата";
            case ACTIVE -> "В процессе";
            case COMPLETED -> "Завершена";
        };
    }

    @Override
    public void onClose() {
        WorldsBeyondNetwork.requestAtlasCloseAnimation();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
