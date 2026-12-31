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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.resources.ResourceLocation;
import com.worldsbeyond.core.WorldsBeyond;
import com.worldsbeyond.client.anim.AtlasTracks;
import com.worldsbeyond.client.anim.HandRenderer;
import com.worldsbeyond.client.particles.AtlasParticles;

public final class AtlasScreen extends Screen {
    private final List<AtlasDiscovery.Marker> markers;
    private final List<AdditionalStoryCatalog.Story> stories;
    private final List<AdditionalStoryProgress.State> storyStates;
    private final int floor;
    private final int highestUnlockedFloor;
    private int explorationPercent;
    private final String patronName;
    private final int favor;
    private final int points;
    private final int pathLevel;
    private final int playerX;
    private final int playerZ;
    private byte[] terrainBiomes;
    private byte[] terrainHeights;
    private int terrainRefreshTicks;
    private String transitionAnimation;
    private long transitionStartedAt;
    private boolean closing;
    private boolean transitionAnimationTriggered;
    private Runnable pendingBookmarkAction;
    private String selectedMarkerId = "";
    private boolean lastAntiqueAtlasRendered;
    private boolean lastMapRendered;
    // Antique Atlas tile lookup is cached between render frames. Re-query once per
    // second, when the player crosses a chunk, or when the atlas/world changes.
    private List<hunternif.mc.impl.atlas.client.SubTile> cachedAntiqueAtlasTiles = List.of();
    private net.minecraft.client.multiplayer.ClientLevel cachedAtlasLevel;
    private int cachedAtlasId = Integer.MIN_VALUE;
    private int cachedAtlasChunkX = Integer.MIN_VALUE;
    private int cachedAtlasChunkZ = Integer.MIN_VALUE;
    private long cachedAtlasTileTime = Long.MIN_VALUE;
    private long cachedAtlasFailureTime = Long.MIN_VALUE;
    private double antiqueMapPanX;
    private double antiqueMapPanY;
    private double antiqueMapZoom = 1.0D;
    private boolean antiqueMapDragging;
    private double antiqueMapLastMouseX;
    private double antiqueMapLastMouseY;
    private int antiqueMapViewportX;
    private int antiqueMapViewportY;
    private int antiqueMapViewportW;
    private int antiqueMapViewportH;
    private boolean antiqueMapViewRestored;
    // Short parchment reveal after the physical book-opening animation finishes.
    private long atlasRevealStartedAt = -1L;
    private int atlasParticleTicks;
    private String lastSparkleMarkerId = "";
    private long lastSparkleAt;

    public AtlasScreen(List<AtlasDiscovery.Marker> markers, String patronName, int favor, int points,
                       int pathLevel, int floor, int playerX, int playerZ,
                       int highestUnlockedFloor, int explorationPercent,
                       byte[] terrainBiomes, byte[] terrainHeights,
                       List<AdditionalStoryCatalog.Story> stories,
                       List<AdditionalStoryProgress.State> storyStates, String transitionAnimation) {
        super(Component.literal("Атлас искателя"));
        this.markers = List.copyOf(markers);
        this.patronName = patronName;
        this.favor = favor;
        this.points = Math.max(0, Math.min(729, points));
        this.pathLevel = Math.max(1, Math.min(364, pathLevel));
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
                            int favor, int points, int pathLevel, int floor,
                            int playerX, int playerZ,
                            int highestUnlockedFloor, int explorationPercent,
                            byte[] terrainBiomes, byte[] terrainHeights,
                            List<AdditionalStoryCatalog.Story> stories,
                            List<AdditionalStoryProgress.State> storyStates) {
        boolean existingSession = AtlasSession.hasAtlas();
        boolean returningToOpenAtlas = AtlasSession.isAtlasVisible();
        AtlasScreen screen = new AtlasScreen(markers, patronName, favor, points, pathLevel,
            floor, playerX, playerZ,
            highestUnlockedFloor, explorationPercent, terrainBiomes, terrainHeights, stories, storyStates,
            returningToOpenAtlas ? "page_turn" : "open");

        // A server refresh (for example after starting a side story) must not
        // replace the journal, inventory or another bookmarked section on screen.
        if (existingSession && !returningToOpenAtlas) {
            AtlasSession.refreshAtlas(screen);
            return;
        }

        AtlasSession.remember(screen);
        net.minecraft.client.Minecraft.getInstance().setScreen(screen);
    }

    /** Apply a lightweight terrain-only update without replacing the open book screen. */
    public static void updateTerrain(int floor, int explorationPercent,
                                    byte[] terrainBiomes, byte[] terrainHeights) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof AtlasScreen screen) || screen.floor != floor) return;
        screen.explorationPercent = Math.max(0, Math.min(100, explorationPercent));
        screen.terrainBiomes = terrainBiomes == null ? new byte[1089] : terrainBiomes.clone();
        screen.terrainHeights = terrainHeights == null ? new byte[1089] : terrainHeights.clone();
    }

    @Override
    public void tick() {
        super.tick();
        if (++terrainRefreshTicks >= 40 && !closing) {
            terrainRefreshTicks = 0;
            WorldsBeyondNetwork.requestAtlasTerrainRefresh(floor);
        }

        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || closing) return;
        atlasParticleTicks++;
        if (transitionAnimation != null) {
            // Paper flecks are limited to the opening and page-turn animations.
            if (atlasParticleTicks % 2 == 0) {
                AtlasParticles.emitPages(client, client.player,
                    "open".equals(transitionAnimation) ? 0.72F : 0.48F);
            }
        } else if (atlasParticleTicks % 5 == 0) {
            // Sparse ambient dust keeps the open book alive without filling the screen.
            AtlasParticles.emitDust(client, client.player, 1);
        }
    }

    @Override
    protected void init() {
        int left = width / 2 - 260;
        int top = height / 2 - 170;
        addRenderableWidget(Button.builder(Component.literal("‹"),
            button -> requestFloorWithAnimation(floor - 1))
            .bounds(left + 8, top + 8, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("›"),
            button -> requestFloorWithAnimation(floor + 1))
            .bounds(left + 36, top + 8, 24, 20).build());
        // Bookmark ribbons are rendered as cloth tabs and handled by mouseClicked;
        // deliberately do not register vanilla Button widgets for them.

        // The 10x10 index is drawn as engraved book cells and hit-tested in mouseClicked.
    }


    /** Leather cover and aged paper spread, rendered without external texture dependencies. */
    private void drawBookBase(GuiGraphics g, int x, int y) {
        g.fill(x + 5, y + 9, x + 519, y + 338, 0xAA080503);
        g.fill(x + 1, y + 4, x + 516, y + 335, 0xFF24170F);
        g.fill(x + 3, y + 6, x + 513, y + 331, 0xFF634126);
        g.fill(x + 6, y + 8, x + 510, y + 328, 0xFFB28A54);
        g.fill(x + 9, y + 10, x + 507, y + 325, 0xFF382417);
        g.fill(x + 12, y + 12, x + 254, y + 322, 0xFFD9C69D);
        g.fill(x + 256, y + 12, x + 503, y + 322, 0xFFD9C69D);
        for (int layer = 0; layer < 4; layer++) {
            int inset = 2 + layer * 2;
            int shade = layer % 2 == 0 ? 0xFFE9D9B6 : 0xFFCAB28A;
            g.fill(x + 13, y + 14 + inset, x + 253, y + 320 - inset, shade);
            g.fill(x + 259, y + 14 + inset, x + 501, y + 320 - inset, shade);
        }
        g.fill(x + 16, y + 17, x + 250, y + 316, 0xFFE8D8B5);
        g.fill(x + 262, y + 17, x + 498, y + 316, 0xFFE8D8B5);
        for (int line = 0; line < 18; line++) {
            int yy = y + 24 + line * 16;
            g.fill(x + 20, yy, x + 244 - (line % 4) * 3, yy + 1, 0x167C633F);
            g.fill(x + 268 + (line % 4) * 3, yy, x + 494, yy + 1, 0x167C633F);
        }
        g.fill(x + 15, y + 18, x + 17, y + 313, 0x66A17C4C);
        g.fill(x + 497, y + 18, x + 499, y + 313, 0x66A17C4C);
        g.fill(x + 248, y + 8, x + 272, y + 327, 0xFF3A2416);
        g.fill(x + 251, y + 10, x + 269, y + 325, 0xFF704629);
        g.fill(x + 255, y + 10, x + 258, y + 325, 0xFFB58A50);
        g.fill(x + 263, y + 10, x + 266, y + 325, 0xFF2A1B11);
        for (int stitch = 0; stitch < 23; stitch++) {
            int yy = y + 17 + stitch * 13;
            g.fill(x + 250, yy, x + 252, yy + 4, 0xFFD6B06C);
            g.fill(x + 268, yy, x + 270, yy + 4, 0xFFD6B06C);
        }
        g.fill(x + 8, y + 8, x + 510, y + 10, 0xFFB88C4B);
        g.fill(x + 8, y + 328, x + 510, y + 330, 0xFFB88C4B);
        g.fill(x + 8, y + 8, x + 10, y + 330, 0xFFB88C4B);
        g.fill(x + 508, y + 8, x + 510, y + 330, 0xFFB88C4B);
        g.fill(x + 18, y + 18, x + 24, y + 20, 0xFF9A7646);
        g.fill(x + 18, y + 18, x + 20, y + 26, 0xFF9A7646);
        g.fill(x + 492, y + 18, x + 498, y + 20, 0xFF9A7646);
        g.fill(x + 496, y + 18, x + 498, y + 26, 0xFF9A7646);
        g.fill(x + 18, y + 318, x + 24, y + 320, 0xFF9A7646);
        g.fill(x + 18, y + 312, x + 20, y + 320, 0xFF9A7646);
        g.fill(x + 492, y + 318, x + 498, y + 320, 0xFF9A7646);
        g.fill(x + 496, y + 312, x + 498, y + 320, 0xFF9A7646);
    }

    /** Engraved icons for the six ribbon tabs; tab 2 stays the purple title section. */
    private void drawBookmarkIcon(GuiGraphics g, int cx, int cy, int index, int color) {
        switch (index) {
            case 0 -> { // Compass
                g.fill(cx - 1, cy - 8, cx + 2, cy + 8, color);
                g.fill(cx - 7, cy - 1, cx + 8, cy + 2, color);
                g.fill(cx - 2, cy - 5, cx + 3, cy + 6, 0xFF76502D);
                g.fill(cx, cy - 6, cx + 2, cy + 5, color);
            }
            case 1 -> { // Magical seal for title hall
                g.fill(cx - 7, cy - 7, cx + 8, cy - 6, color);
                g.fill(cx - 7, cy + 6, cx + 8, cy + 7, color);
                g.fill(cx - 7, cy - 6, cx - 6, cy + 7, color);
                g.fill(cx + 7, cy - 6, cx + 8, cy + 7, color);
                g.fill(cx - 1, cy - 5, cx + 2, cy + 6, color);
                g.fill(cx - 5, cy - 1, cx + 6, cy + 2, color);
                g.fill(cx, cy - 2, cx + 2, cy + 3, 0xFF7652A0);
            }
            case 2 -> { // Star
                g.fill(cx - 1, cy - 8, cx + 2, cy + 8, color);
                g.fill(cx - 7, cy - 2, cx + 8, cy + 3, color);
                g.fill(cx - 4, cy - 5, cx + 5, cy + 6, color);
                g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFF9A713B);
            }
            case 3 -> { // Scroll
                g.fill(cx - 5, cy - 6, cx + 5, cy + 6, color);
                g.fill(cx - 7, cy - 7, cx + 7, cy - 5, color);
                g.fill(cx - 7, cy + 5, cx + 7, cy + 7, color);
                g.fill(cx - 2, cy - 3, cx + 4, cy - 2, 0xFF9A4E48);
                g.fill(cx - 2, cy, cx + 4, cy + 1, 0xFF9A4E48);
                g.fill(cx - 2, cy + 3, cx + 2, cy + 4, 0xFF9A4E48);
            }
            case 4 -> { // Chest
                g.fill(cx - 7, cy - 5, cx + 7, cy + 6, color);
                g.fill(cx - 8, cy - 6, cx + 8, cy - 3, color);
                g.fill(cx - 6, cy - 2, cx + 6, cy, 0xFF477D91);
                g.fill(cx - 1, cy - 2, cx + 2, cy + 3, 0xFFE9D7A7);
            }
            default -> { // Gear
                g.fill(cx - 2, cy - 8, cx + 3, cy + 8, color);
                g.fill(cx - 8, cy - 2, cx + 9, cy + 3, color);
                g.fill(cx - 5, cy - 6, cx + 6, cy + 7, color);
                g.fill(cx - 3, cy - 3, cx + 4, cy + 4, 0xFFB18A42);
                g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFF302016);
            }
        }
    }

    private void drawMapZoomControls(GuiGraphics g, int mapX, int mapY,
                                     int mapW, int mouseX, int mouseY) {
        int baseX = mapX + mapW - 81;
        int y = mapY + 4;
        drawMapZoomButton(g, baseX, y, "−", mouseX, mouseY);
        drawMapZoomButton(g, baseX + 19, y, "+", mouseX, mouseY);
    }

    private void drawMapZoomButton(GuiGraphics g, int x, int y, String glyph,
                                   int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + 17 && mouseY >= y && mouseY < y + 17;
        g.fill(x, y, x + 17, y + 17, hovered ? 0xFF9B7542 : 0xFF77532E);
        g.fill(x + 1, y + 1, x + 16, y + 16, hovered ? 0xFFE8D39E : 0xFFD7C18D);
        g.drawCenteredString(font, glyph, x + 8, y + 3, 0xFF49301E);
        if (hovered) g.renderTooltip(font,
            Component.literal(glyph.equals("+") ? "Увеличить карту" : "Уменьшить карту"), mouseX, mouseY);
    }

    private boolean handleMapZoomClick(double mouseX, double mouseY) {
        int mapX = width / 2 - 260 + 12;
        int mapY = height / 2 - 170 + 62;
        int baseX = mapX + 238 - 81;
        int y = mapY + 4;
        if (mouseY < y || mouseY >= y + 17) return false;
        if (mouseX >= baseX && mouseX < baseX + 17) {
            changeMapZoom(-0.15D);
            return true;
        }
        if (mouseX >= baseX + 19 && mouseX < baseX + 36) {
            changeMapZoom(0.15D);
            return true;
        }
        return false;
    }

    private void changeMapZoom(double amount) {
        antiqueMapZoom = Math.max(0.75D, Math.min(2.5D, antiqueMapZoom + amount));
        antiqueMapPanX = Math.max(-antiqueMapViewportW * 0.65D,
            Math.min(antiqueMapViewportW * 0.65D, antiqueMapPanX));
        antiqueMapPanY = Math.max(-antiqueMapViewportH * 0.65D,
            Math.min(antiqueMapViewportH * 0.65D, antiqueMapPanY));
        if (minecraft != null && minecraft.level != null)
            AtlasSession.saveMapView(minecraft.level, antiqueMapZoom, antiqueMapPanX, antiqueMapPanY);
    }

    private void drawMapLegend(GuiGraphics g, int mapX, int y) {
        g.fill(mapX + 9, y + 1, mapX + 11, y + 12, 0xFF59442E);
        g.fill(mapX + 10, y + 1, mapX + 17, y + 6, 0xFF315D85);
        g.fill(mapX + 11, y + 2, mapX + 16, y + 5, 0xFF73B7E8);
        g.drawString(font, "История", mapX + 21, y + 2, 0xFF5C4A31, false);
        g.fill(mapX + 112, y + 1, mapX + 122, y + 8, 0xFFE9B94F);
        g.fill(mapX + 113, y + 3, mapX + 121, y + 9, 0xFFD49A35);
        g.fill(mapX + 116, y + 8, mapX + 119, y + 11, 0xFFD49A35);
        g.drawString(font, "Арена босса", mapX + 127, y + 2, 0xFF5C4A31, false);
        g.drawString(font, "ПКМ по метке — копировать координаты",
            mapX + 8, y + 14, 0xFF76502D, false);
    }

    /** Render the floor index as small engraved plaques matching the antique atlas reference. */
    private void drawFloorIndex(GuiGraphics graphics, int panelX, int gridY, int mouseX, int mouseY) {
        for (int number = 1; number <= 100; number++) {
            int column = (number - 1) % 10;
            int row = (number - 1) / 10;
            int x = panelX + column * 22;
            int y = gridY + row * 16;
            boolean unlocked = number <= highestUnlockedFloor;
            boolean selected = number == floor;
            boolean hovered = mouseX >= x && mouseX < x + 21 && mouseY >= y && mouseY < y + 15;
            int fill = selected ? 0xFF8A642F : unlocked ? 0xFF30271E : 0xFF51463A;
            int border = selected ? 0xFFFFD477 : hovered && unlocked ? 0xFFFFE6A3 : 0xFF9A774B;
            int text = selected ? 0xFFFFF1C8 : unlocked ? 0xFFE7D8BE : 0xFF9B9182;
            graphics.fill(x + 1, y + 2, x + 22, y + 16, 0x66301D10);
            graphics.fill(x, y, x + 21, y + 15, border);
            graphics.fill(x + 1, y + 1, x + 20, y + 14, fill);
            graphics.fill(x + 2, y + 2, x + 19, y + 3, 0x334F3A22);
            String label = selected ? "◆" + number : Integer.toString(number);
            graphics.drawCenteredString(font, label, x + 10, y + 3, text);
            if (hovered && unlocked) {
                graphics.fill(x + 1, y + 1, x + 20, y + 2, 0x66FFFFFF);
            }
        }
    }

    private void requestFloorWithAnimation(int targetFloor) {
        int boundedFloor = Math.max(1, Math.min(highestUnlockedFloor, targetFloor));
        if (boundedFloor == floor || closing) return;
        WorldsBeyondNetwork.requestAtlasFloor(boundedFloor);
    }

    /** Start a visible page turn before switching to the section selected by a ribbon bookmark. */
    private void beginBookmarkTurn(Runnable action) {
        if (closing || transitionAnimation != null || pendingBookmarkAction != null) return;
        pendingBookmarkAction = action;
        transitionAnimation = "page_turn";
        transitionStartedAt = Util.getMillis();
        // AtlasSession.openSection synchronizes the held-item page turn with the server
        // after this GUI leaf-turn completes. Do not trigger the same item animation here.
        transitionAnimationTriggered = true;
    }

    /** Play a matching leaf turn when returning from a bookmarked section. */
    public void playReturnPageTurn() {
        transitionAnimation = "page_turn";
        transitionStartedAt = Util.getMillis();
        transitionAnimationTriggered = true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.fill(0, 0, width, height, 0x220A0806);
        if (renderBookTransition(graphics)) return;
        if (atlasRevealStartedAt < 0L) atlasRevealStartedAt = Util.getMillis();
        float revealProgress = smoothStep(0.0F, 1.0F,
            (Util.getMillis() - atlasRevealStartedAt) / 420.0F);
        int revealCenterX = width / 2;
        int revealCenterY = height / 2;
        graphics.pose().pushPose();
        graphics.pose().translate(revealCenterX, revealCenterY + (1.0F - revealProgress) * 9.0F, 0.0F);
        float revealScale = 0.985F + revealProgress * 0.015F;
        graphics.pose().scale(revealScale, revealScale, 1.0F);
        graphics.pose().translate(-revealCenterX, -revealCenterY, 0.0F);
        int left = width / 2 - 260;
        int top = height / 2 - 170;
        // Draw the book from GUI primitives; no missing external texture is required.
        drawBookBase(graphics, left, top);
        // Cloth ribbons emerge from the fore-edge as folded, pointed fabric tabs.
        // Hover only brightens the cloth; these are never vanilla button widgets.
        int[] bookmarkColors = {0xFF477A65, 0xFF7652A0, 0xFF9A713B, 0xFF9A4E48, 0xFF477D91, 0xFFB18A42};
        String[] bookmarkNames = {"Карта", "Титулы", "Таланты", "Истории", "Инвентарь", "Божественный путь"};
        for (int i = 0; i < bookmarkColors.length; i++) {
            int by = top + 51 + i * 43;
            boolean hovered = mouseX >= left + 507 && mouseX <= left + 541
                && mouseY >= by - 2 && mouseY <= by + 27;
            int cloth = hovered ? brightenBookmark(bookmarkColors[i]) : bookmarkColors[i];
            graphics.fill(left + 509, by + 4, left + 539, by + 24, 0x66301D10);
            graphics.fill(left + 512, by + 2, left + 535, by + 21, 0xFF302016);
            graphics.fill(left + 510, by, left + 533, by + 19, cloth);
            graphics.fill(left + 510, by, left + 514, by + 19, 0x77FFFFFF);
            graphics.fill(left + 514, by + 19, left + 523, by + 23, cloth);
            graphics.fill(left + 523, by + 19, left + 532, by + 23, cloth);
            graphics.fill(left + 514, by + 23, left + 523, by + 27, 0xFF302016);
            graphics.fill(left + 523, by + 23, left + 532, by + 27, 0xFF302016);
            drawBookmarkIcon(graphics, left + 522, by + 10, i,
                hovered ? 0xFFFFFFFF : 0xFFEAD9B4);
            if (hovered) graphics.renderTooltip(font, Component.literal(bookmarkNames[i]), mouseX, mouseY);
            if (hovered) {
                graphics.fill(left + 506, by - 2, left + 508, by + 25, 0x88F6D58A);
            }
        }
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

        String floorHeading = "ЭТАЖ " + floor + "/100 • " + FloorCatalog.getZone(floor).title();
        graphics.drawString(font, font.plainSubstrByWidth(floorHeading, 230), left + 16, top + 13,
            0xFF68472A, false);
        graphics.drawString(font, "КАРТА ПУТЕШЕСТВИЙ", left + 16, top + 49, 0xFF76502D, false);
        graphics.drawString(font, "STORY INDEX", left + 278, top + 49, 0xFF76502D, false);
        if (!patronName.isBlank()) {
            String divineProgress = pathLevel >= 364 ? "MAX" : pathLevel + "/364";
            graphics.drawString(font, patronName + " • Путь " + divineProgress
                + " • " + points + "/729 оч. • " + favor + " благ.",
                left + 12, top + 30, 0xFF8A967F, false);
        } else {
            graphics.drawString(font, "Покровитель не выбран", left + 12, top + 30, 0xFF8A967F, false);
        }

        int mapX = left + 12, mapY = top + 62, mapW = 238, mapH = 242;
        boolean antiqueAtlasRendered = drawAntiqueAtlasMap(graphics, mapX, mapY, mapW, mapH);
        if (!antiqueAtlasRendered) {
            drawFloorMap(graphics, mapX, mapY, mapW, mapH);
        }
        lastAntiqueAtlasRendered = antiqueAtlasRendered;
        lastMapRendered = true;
        drawMapMarkers(graphics, mapX, mapY, mapW, mapH, antiqueAtlasRendered, mouseX, mouseY);
        drawMapReturnControl(graphics, mapX, mapY, mapW, mouseX, mouseY);
        drawMapZoomControls(graphics, mapX, mapY, mapW, mouseX, mouseY);
        if (markers.isEmpty()) {
            graphics.drawCenteredString(font, "Пока нет открытых отметок",
                mapX + mapW / 2, mapY + mapH / 2, 0xFF5C4A31);
        }
        graphics.drawString(font, "Твоя позиция: " + playerX + ", " + playerZ,
            mapX + 8, mapY + mapH - 17, 0xFF49371F, false);
        drawMapLegend(graphics, mapX, mapY + mapH + 2);

        int panelX = left + 272;
        drawFloorIndex(graphics, panelX, top + 76, mouseX, mouseY);
        graphics.drawString(font, "ЭТАЖИ • 1—100", panelX, top + 65, 0xFF76502D, false);
        graphics.drawString(font, "ИССЛЕДОВАНО  " + explorationPercent + "%", panelX, top + 245, 0xFF76502D, false);
        graphics.fill(panelX, top + 258, panelX + 214, top + 264, 0xFF493B2A);
        graphics.fill(panelX, top + 258,
            panelX + Math.max(0, Math.min(214, 214 * explorationPercent / 100)), top + 264,
            0xFF78A85B);
        graphics.drawString(font, "Найденные места: " + markers.size(), panelX, top + 270, 0xFFE7D8A5, false);
        graphics.drawString(font, "Открыто: " + highestUnlockedFloor + "/100",
            panelX + 142, top + 65, 0xFFB8C7B8, false);
        graphics.drawString(font, "◆ — выбранный; серые — закрыты",
            panelX, top + 277, 0xFFBBBBBB, false);

        AtlasDiscovery.Marker selectedMarker = selectedMarker();
        if (selectedMarker != null) {
            graphics.drawString(font, "ВЫБРАННАЯ ОТМЕТКА", panelX, top + 290, 0xFFFFD98A, false);
            graphics.drawString(font, selectedMarker.name(), panelX, top + 304, 0xFFFFFFFF, false);
            graphics.drawString(font, "X: " + selectedMarker.x() + "  Y: " + selectedMarker.y()
                + "  Z: " + selectedMarker.z(), panelX, top + 317, 0xFFE7D8A5, false);
            graphics.drawString(font, markerKindName(selectedMarker.kind()) + " • ПКМ: копировать координаты",
                panelX, top + 330, 0xFFB8C7B8, false);
        } else {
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
                String storyLine = story.title() + " — " + difficultyName(story.difficulty())
                    + " • " + stateName(state);
                graphics.drawString(font, font.plainSubstrByWidth(storyLine, 214),
                    panelX, top + 304 + i * 10, color, false);
            }
            if (stories.size() > shown) {
                graphics.drawString(font, "И ещё " + (stories.size() - shown) + " историй в журнале.",
                    panelX, top + 334, 0xFFBBBBBB, false);
            }
        }
        int parchmentShade = Math.round((1.0F - revealProgress) * 92.0F);
        if (parchmentShade > 0) {
            graphics.fill(left, top, left + 520, top + 340,
                (parchmentShade << 24) | 0x00140C07);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        // Keep the player's hands on the book after the opening transition ends.
        // The reveal alpha prevents them from popping in as a separate layer.
        HandRenderer.renderPair(graphics, width / 2, height / 2, 520, 340,
            70.0F, 0.0F, Util.getMillis(), revealProgress);
        graphics.pose().popPose();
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
    /**
     * GUI-side flipbook transition. The old implementation covered the entire screen
     * with an opaque brown panel and rendered only the tiny inventory icon. This pass
     * instead draws a large open book and animates the cover/page around the spine.
     * The atlas contents are revealed after the transition completes.
     */
    private ItemStack getHeldAtlasStack() {
        if (minecraft == null || minecraft.player == null) return ItemStack.EMPTY;
        ItemStack main = minecraft.player.getMainHandItem();
        if (main.getItem() instanceof com.worldsbeyond.core.ExplorerAtlasItem) return main;
        ItemStack off = minecraft.player.getOffhandItem();
        return off.getItem() instanceof com.worldsbeyond.core.ExplorerAtlasItem ? off : ItemStack.EMPTY;
    }

    /** Render the real GeckoLib atlas item at book scale instead of a flat placeholder. */
    private void renderAtlasModel(GuiGraphics graphics, int centerX, int centerY,
                                  float scale, float rotation, float yOffset) {
        ItemStack atlas = getHeldAtlasStack();
        if (atlas.isEmpty()) return;
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY + yOffset, 220.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(rotation));
        graphics.pose().scale(scale, scale, scale);
        graphics.pose().translate(-8.0F, -8.0F, 0.0F);
        graphics.renderItem(atlas, 0, 0);
        graphics.pose().popPose();
    }

    /**
     * Draws the player's actual skinned 3D right arm and sleeve over the atlas transition.
     * The model parts and texture come from the active player renderer, so custom skins
     * and the slim/wide arm variant are respected.
     */
    private void renderPlayerAtlasArm(GuiGraphics graphics, int anchorX, int anchorY,
                                      float reach, float fade) {
        if (minecraft == null || minecraft.player == null || fade <= 0.01F) return;
        net.minecraft.client.renderer.entity.EntityRenderer<?> entityRenderer =
            minecraft.getEntityRenderDispatcher().getRenderer(minecraft.player);
        if (!(entityRenderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer playerRenderer))
            return;

        net.minecraft.client.model.PlayerModel<?> playerModel = playerRenderer.getModel();
        net.minecraft.client.model.geom.ModelPart arm = playerModel.rightArm;
        net.minecraft.client.model.geom.ModelPart sleeve = playerModel.rightSleeve;
        float oldArmX = arm.xRot, oldArmY = arm.yRot, oldArmZ = arm.zRot;
        float oldSleeveX = sleeve.xRot, oldSleeveY = sleeve.yRot, oldSleeveZ = sleeve.zRot;
        arm.xRot = -1.05F + reach * 0.22F;
        arm.yRot = -0.12F;
        arm.zRot = 0.52F - reach * 0.12F;
        sleeve.xRot = arm.xRot;
        sleeve.yRot = arm.yRot;
        sleeve.zRot = arm.zRot;

        net.minecraft.client.renderer.RenderType renderType =
            net.minecraft.client.renderer.RenderType.entityCutoutNoCull(minecraft.player.getSkinTextureLocation());
        net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers =
            minecraft.renderBuffers().bufferSource();
        com.mojang.blaze3d.vertex.VertexConsumer consumer = buffers.getBuffer(renderType);
        graphics.pose().pushPose();
        graphics.pose().translate(anchorX, anchorY, 230.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(18.0F - reach * 7.0F));
        graphics.pose().scale(3.35F, 3.35F, 3.35F);
        int alpha = Math.max(0, Math.min(255, Math.round(fade * 255.0F)));
        arm.render(graphics.pose(), consumer, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
            net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha / 255.0F);
        sleeve.render(graphics.pose(), consumer, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
            net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha / 255.0F);
        graphics.pose().popPose();
        buffers.endBatch(renderType);

        arm.xRot = oldArmX;
        arm.yRot = oldArmY;
        arm.zRot = oldArmZ;
        sleeve.xRot = oldSleeveX;
        sleeve.yRot = oldSleeveY;
        sleeve.zRot = oldSleeveZ;
    }

    private boolean renderBookTransition(GuiGraphics graphics) {
        if (minecraft == null || minecraft.player == null || transitionAnimation == null) return false;
        // Start the registered GeckoLib animation exactly once for this screen transition.
        // The GUI projection below remains the readable large-scale presentation, while
        // the held atlas model now receives the matching real item animation as well.
        if (!transitionAnimationTriggered) {
            // Opening is initiated locally when the item is first used. Page turns and
            // closing are synchronized by WorldsBeyondNetwork on the server; do not
            // trigger those a second time on the client.
            if ("open".equals(transitionAnimation)) triggerTransitionAnimation();
            transitionAnimationTriggered = true;
        }
        if (closing) return renderBookClosing(graphics);
        boolean opening = transitionAnimation.equals("open");
        long elapsed = Math.max(0L, Util.getMillis() - transitionStartedAt);
        long duration = opening ? AtlasTracks.total() : 820L;
        float progress = Math.min(1.0F, Math.max(0.0F, elapsed / (float) duration));
        if (progress >= 1.0F) {
            transitionAnimation = null;
            transitionAnimationTriggered = false;
            if (pendingBookmarkAction != null) {
                Runnable action = pendingBookmarkAction;
                pendingBookmarkAction = null;
                action.run();
                return true;
            }
            return false;
        }

        int cx = width / 2;
        int cy = height / 2;
        // Sample all opening properties from the same clock so the cover, hands,
        // glow, map and interface remain synchronized and deterministic.
        float bookScale = opening ? AtlasTracks.BOOK_SCALE.sample(elapsed)
            : Math.min(1.0F, 0.72F + progress * 0.28F);
        float tilt = opening ? AtlasTracks.BOOK_TILT.sample(elapsed) : 0.0F;
        float coverOpen = opening ? AtlasTracks.COVER_OPEN.sample(elapsed) : progress;
        float mapAlpha = opening ? AtlasTracks.MAP_ALPHA.sample(elapsed) : 1.0F;
        float uiAlpha = opening ? AtlasTracks.UI_ALPHA.sample(elapsed) : 1.0F;
        float glow = opening ? AtlasTracks.GLOW.sample(elapsed) : 0.0F;
        float handSpread = opening ? AtlasTracks.HAND_SPREAD.sample(elapsed) : 0.0F;
        float pageFlutter = opening ? AtlasTracks.PAGE_FLUTTER.sample(elapsed) : 0.0F;
        float eased = opening ? coverOpen : progress * progress * (3.0F - 2.0F * progress);
        graphics.fill(0, 0, width, height, 0x66090000);
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 180.0F);
        graphics.pose().mulPose(Axis.ZP.rotation(tilt));
        graphics.pose().scale(bookScale, bookScale, 1.0F);
        graphics.pose().translate(-cx, -cy, 0.0F);
        if (glow > 0.001F) {
            int glowAlpha = Math.round(glow * 54.0F);
            graphics.fill(cx - 194, cy - 128, cx + 194, cy + 128,
                (glowAlpha << 24) | 0x00F4C86A);
        }
        int halfW = Math.round(260 * bookScale);
        int halfH = Math.round(170 * bookScale);
        int spineX = cx;
        int top = cy - halfH;
        int bottom = cy + halfH;

        // Dim the world only slightly: the book itself, not a brown fullscreen card,
        // is the focus of the transition.
        graphics.fill(0, 0, width, height, 0x66090000);
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 180.0F);
        graphics.pose().scale(bookScale, bookScale, 1.0F);
        graphics.pose().translate(-cx, -cy, 0.0F);

        // During the initial opening, keep the book physically closed.
        // The open spread is drawn only for page turns, never underneath the cover-opening animation.
        if (opening) {
            // The rigid leather backing frames the complete open spread and extends
            // slightly beyond the paper on every side.
            int closedLeft = cx - halfW - 8;
            int closedRight = cx + halfW + 8;
            graphics.fill(closedLeft - 2, top - 8, closedRight + 2, bottom + 8, 0xFF21150F);
            graphics.fill(closedLeft + 1, top - 5, closedRight - 1, bottom + 5, 0xFF704426);
            graphics.fill(closedLeft + 5, top, closedRight - 5, bottom, 0xFF80502D);
            graphics.fill(closedLeft + 11, top + 6, closedRight - 11, bottom - 6, 0xFF9B6A3C);
            graphics.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFD8B66D);
        } else {
            // The book is already open: render the spread as a stable base for a page turn.
            graphics.fill(cx - halfW - 8, top - 8, cx + halfW + 8, bottom + 8, 0xFF21150F);
            graphics.fill(cx - halfW - 5, top - 5, cx + halfW + 5, bottom + 5, 0xFF704426);
            graphics.fill(cx - halfW, top, cx + halfW, bottom, 0xFFB88A4E);
            graphics.fill(cx - halfW + 5, top + 5, cx - 3, bottom - 5, 0xFFF0E2C3);
            graphics.fill(cx + 3, top + 5, cx + halfW - 5, bottom - 5, 0xFFF0E2C3);
            graphics.fill(cx - 2, top + 3, cx + 2, bottom - 3, 0xFF593A24);
            graphics.fill(cx - halfW + 8, bottom - 2, cx + halfW - 8, bottom + 2, 0xFFCEB77F);
            for (int i = 0; i < 7; i++) {
                int yy = top + 23 + i * 12;
                graphics.fill(cx - halfW + 13, yy, cx - 12, yy + 1, 0x33765A37);
                graphics.fill(cx + 12, yy, cx + halfW - 13, yy + 1, 0x33765A37);
            }
        }

        if (opening) {
            // Reveal the open spread while the single front board swings away.
            int pageAlpha = Math.round(mapAlpha * 255.0F);
            int pageColor = (pageAlpha << 24) | 0x00F0E2C3;
            graphics.fill(cx - halfW + 5, top + 5, cx - 3, bottom - 5, pageColor);
            graphics.fill(cx + 3, top + 5, cx + halfW - 5, bottom - 5, pageColor);
            for (int i = 0; i < 7; i++) {
                int yy = top + 23 + i * 12;
                int lineAlpha = Math.round(eased * 0x33);
                int lineColor = (lineAlpha << 24) | 0x00765A37;
                graphics.fill(cx - halfW + 13, yy, cx - 12, yy + 1, lineColor);
                graphics.fill(cx + 12, yy, cx + halfW - 13, yy + 1, lineColor);
            }

            // Project the rigid leather board around the spine in narrow strips.
            // This gives the cover a perspective swing instead of a shrinking rectangle.
            float coverAngle = eased * ((float)Math.PI * 0.5F);
            float coverFacing = (float)Math.cos(coverAngle);
            float coverDepth = (float)Math.sin(coverAngle);
            int strips = 24;
            for (int strip = 0; strip < strips; strip++) {
                float u0 = strip / (float) strips;
                float u1 = (strip + 1) / (float) strips;
                int x0 = cx + Math.round(u0 * halfW * coverFacing);
                int x1 = cx + Math.round(u1 * halfW * coverFacing);
                int stripLeft = Math.min(x0, x1);
                int stripRight = Math.max(stripLeft + 1, Math.max(x0, x1));
                float middle = (u0 + u1) * 0.5F;
                int light = Math.round(22.0F * coverDepth * (1.0F - middle));
                int leather = shade(0xFF80502D, light);
                int edge = shade(0xFF3B2418, light / 2);
                // The outer edge lifts slightly, while the hinge remains anchored.
                int lift = Math.round((float)Math.sin(middle * Math.PI) * coverDepth * 5.0F);
                graphics.fill(stripLeft, top - 3 - lift, stripRight, bottom + 3 - lift, edge);
                graphics.fill(stripLeft + 1, top - lift, stripRight, bottom - lift, leather);
                if (strip == 0 || strip == strips - 1) {
                    graphics.fill(stripLeft, top - lift, stripLeft + 1, bottom - lift, 0xFFD8B66D);
                }
            }
            // Warm contact shadow under the swinging cover and a fixed raised hinge.
            int shadowWidth = Math.max(1, Math.round(halfW * coverFacing * 0.18F));
            graphics.fill(cx, bottom + 2, cx + shadowWidth, bottom + 5, 0x55301D12);
            graphics.fill(cx - 3, top + 3, cx + 4, bottom - 3, 0xFF68472B);
        } else {
            // Three offset paper leaves turn in a short cascade. The rear leaves lag
            // slightly behind the leading sheet, exposing separate edges and shadows.
            for (int sheet = 2; sheet >= 0; sheet--) {
                float delay = sheet * 0.055F;
                float sheetProgress = Math.min(1.0F, Math.max(0.0F,
                    (eased - delay) / (1.0F - delay)));
                float angle = (float)Math.PI * sheetProgress;
                float facing = (float)Math.cos(angle);
                float depth = (float)Math.sin(angle);
                float flutter = (float)Math.sin(sheetProgress * Math.PI * 2.0F + sheet * 0.35F) * 1.8F
                    + pageFlutter * (1.0F - sheet * 0.2F) * 2.4F;
                // Keep the curved page silhouette while reducing per-frame GUI fill calls.
                // The previous 36x24 grid across three leaves produced 2,592 rectangles
                // per frame; 24x16 preserves a smooth fold at substantially lower cost.
                int rows = 24;
                int columns = 16;
                float sheetWidth = halfW - 8.0F - sheet * 2.0F;
                float sheetHeight = halfH * 2.0F - 14.0F;
                float startY = top + 7.0F + sheet * 1.15F;
                for (int row = 0; row < rows; row++) {
                float v0 = row / (float) rows;
                float v1 = (row + 1) / (float) rows;
                float midV = (v0 + v1) * 0.5F;
                float rowWave = (float)Math.sin(Math.PI * midV);
                float y0 = startY + v0 * sheetHeight;
                float y1 = startY + v1 * sheetHeight;
                for (int col = 0; col < columns; col++) {
                    float u0 = col / (float) columns;
                    float u1 = (col + 1) / (float) columns;
                    float midU = (u0 + u1) * 0.5F;
                    // The page bows outward most strongly at its centre and near the fold.
                    float edgeCurl0 = (float)Math.pow(u0, 3.0) * rowWave;
                    float edgeCurl1 = (float)Math.pow(u1, 3.0) * rowWave;
                    float bow0 = (float)Math.sin(Math.PI * u0) * depth;
                    float bow1 = (float)Math.sin(Math.PI * u1) * depth;
                    float curl0 = (float)Math.sin(Math.PI * u0) * rowWave * depth;
                    float curl1 = (float)Math.sin(Math.PI * u1) * rowWave * depth;
                    float x0 = cx + u0 * sheetWidth * facing + bow0 * 24.0F;
                    float x1 = cx + u1 * sheetWidth * facing + bow1 * 24.0F;
                    float projectedY0 = y0 + curl0 * 9.0F + edgeCurl0 * flutter;
                    float projectedY1 = y1 + curl1 * 9.0F + edgeCurl1 * flutter;
                    int leftX = Math.round(Math.min(x0, x1));
                    int rightX = Math.max(leftX + 1, Math.round(Math.max(x0, x1)));
                    int cellTop = Math.round(Math.min(projectedY0, projectedY1));
                    int cellBottom = Math.max(cellTop + 1, Math.round(Math.max(projectedY0, projectedY1)));

                    // The reverse side becomes visible after the sheet passes the spine.
                    int basePaper = facing >= 0.0F ? 0xFFFFF0D5 : 0xFFE6D2AA;
                    int shade = Math.round((float)Math.sin(Math.PI * midU) * depth * 38.0F);
                    int edgeDarkening = Math.round((float)Math.pow(midU, 5.0) * 24.0F);
                    int paper = shade(basePaper, -shade - edgeDarkening);
                    // A tiny offset shadow beneath each projected strip suggests real paper thickness.
                    if (depth > 0.02F) {
                        graphics.fill(leftX + 1, cellTop + 1, rightX + 1, cellBottom + 1, 0x332D1D12);
                    }
                    graphics.fill(leftX, cellTop, rightX, cellBottom, paper);

                    // A soft central fold and a narrow highlight sell the paper thickness.
                    int foldShade = Math.round((float)Math.sin(Math.PI * midU) * depth * 52.0F);
                    if (foldShade > 2) {
                        graphics.fill(leftX, cellTop, Math.min(rightX, leftX + 2 + foldShade / 8),
                            cellBottom, 0x33000000 | (foldShade << 16) | (foldShade << 8) | foldShade);
                    }
                    if (col == columns - 1 || col == 0) {
                        int edgeX = facing >= 0.0F ? rightX - 1 : leftX;
                        graphics.fill(edgeX, cellTop, edgeX + 1, cellBottom, 0xAA7B5A35);
                        if (col == columns - 1 && depth > 0.15F) {
                            graphics.fill(edgeX - 1, cellTop, edgeX, cellBottom, 0x66FFF0D5);
                        }
                    }
                }
                }
            }

            // The stationary page block is already drawn underneath the moving leaves.
            // Keep the spine on top so all three sheets remain visually attached to the binding.
            graphics.fill(cx - 2, top + 4, cx + 3, bottom - 4, 0xFF68472B);
        }
        graphics.pose().popPose();

        // Draw both hands after the paper so the fingers naturally overlap its lower edge.
        HandRenderer.renderPair(graphics, cx, cy, halfW * 2, halfH * 2,
            handSpread, tilt, Util.getMillis());

        int captionAlpha = Math.round((opening ? Math.max(mapAlpha, uiAlpha) : 1.0F) * 255.0F);
        graphics.drawCenteredString(font, opening ? "Атлас раскрывается…" : "Перелистывание страницы…",
            cx, bottom + 24, (captionAlpha << 24) | 0x00FFE7B5);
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

        // Floor-by-floor physical damage: softened corners, darkened page edges,
        // tiny tears and creases. The seeded pattern stays stable while browsing.
        int edgeShade = Math.min(118, 22 + age);
        int edgeColor = (edgeShade << 24) | 0x56391F;
        // Layered translucent strokes create a gradual foxed-paper gradient at both fore-edges.
        for (int band = 0; band < 5; band++) {
            int alpha = Math.max(8, edgeShade - band * 15);
            int tint = (alpha << 24) | (band < 2 ? 0x00613D22 : 0x00916D3F);
            graphics.fill(left + 7 + band, top + 18, left + 8 + band, top + 322, tint);
            graphics.fill(left + 512 - band, top + 18, left + 513 - band, top + 322, tint);
        }
        // Fine foxing specks and tiny paper fibres become denser on deeper floors.
        int specks = 8 + age * 2;
        for (int i = 0; i < specks; i++) {
            boolean rightPage = wear.nextBoolean();
            int pageLeft = rightPage ? left + 266 : left + 10;
            int x = pageLeft + 5 + wear.nextInt(240);
            int y = top + 12 + wear.nextInt(316);
            int size = age > 70 && i % 5 == 0 ? 2 : 1;
            int color = i % 4 == 0 ? 0x3370442A : (i % 3 == 0 ? 0x22A77B45 : 0x1E654329);
            graphics.fill(x, y, x + size, y + 1, color);
        }
        // Short fibres along the cut edge break the perfectly straight paper silhouette.
        if (age >= 25) {
            int fibres = 4 + age / 3;
            for (int i = 0; i < fibres; i++) {
                int y = top + 20 + wear.nextInt(300);
                int offset = 1 + wear.nextInt(1 + age / 35);
                int color = i % 2 == 0 ? 0x66D1B47B : 0x557A5835;
                graphics.fill(left + 9, y, left + 9 + offset, y + 1, color);
                graphics.fill(left + 511 - offset, y, left + 511, y + 1, color);
            }
        }
        if (age >= 10) {
            int cornerWear = Math.min(18, 3 + age / 5);
            graphics.fill(left + 7, top + 7, left + 7 + cornerWear, top + 10, 0x66805A35);
            graphics.fill(left + 513 - cornerWear, top + 330, left + 513, top + 333, 0x66805A35);
            graphics.fill(left + 7, top + 7, left + 10, top + 7 + cornerWear, 0x55714B2D);
            graphics.fill(left + 510, top + 333 - cornerWear, left + 513, top + 333, 0x55714B2D);
        }
        if (age >= 20) {
            int creaseCount = 1 + age / 20;
            for (int i = 0; i < creaseCount; i++) {
                int x = left + 22 + wear.nextInt(220);
                int y = top + 24 + wear.nextInt(278);
                graphics.fill(x, y, x + 1 + age / 35, y + 8 + wear.nextInt(12), 0x26724D2E);
                graphics.fill(x + 2, y + 2, x + 3 + age / 35, y + 7, 0x22FFFFFF);
            }
        }
        if (age >= 35) {
            // Small irregular tears on the fore-edge, becoming more frequent on later floors.
            int tears = 1 + age / 12;
            for (int i = 0; i < tears; i++) {
                int y = top + 30 + wear.nextInt(270);
                int depth = 1 + wear.nextInt(1 + age / 24);
                graphics.fill(left + 510, y, left + 513 - depth, y + 1, 0xFFB88A4E);
                graphics.fill(left + 510, y + 1, left + 512, y + 2, 0x66714B2D);
            }
        }
        if (age >= 60) {
            // Old parchment develops a warmer, uneven outer patina.
            for (int i = 0; i < 7; i++) {
                int x = left + 14 + wear.nextInt(492);
                int y = top + 14 + wear.nextInt(310);
                graphics.fill(x, y, x + 2 + age / 30, y + 1, 0x1E754A26);
            }
        }
    }

    /**
     * Draws the real saved Antique Atlas tiles directly on the left page.
     * Antique Atlas remains the map-data and biome-texture backend; this screen
     * only supplies a clipped viewport inside the Worlds Beyond book.
     */
    private boolean drawAntiqueAtlasMap(GuiGraphics graphics, int x, int y, int w, int h) {
        if (minecraft == null || minecraft.level == null || minecraft.player == null) return false;

        // Antique Atlas tile data belongs to the currently loaded ClientLevel.
        // When another floor is selected, draw the server-sampled floor map instead.
        ResourceLocation selectedFloorDimension = ResourceLocation.fromNamespaceAndPath(
            WorldsBeyond.MOD_ID, "floor_" + floor);
        if (!selectedFloorDimension.equals(minecraft.level.dimension().location())) {
            cachedAntiqueAtlasTiles = List.of();
            cachedAtlasLevel = null;
            cachedAtlasTileTime = Long.MIN_VALUE;
            return false;
        }

        ItemStack stack = minecraft.player.getMainHandItem().getItem()
            instanceof com.worldsbeyond.core.ExplorerAtlasItem
                ? minecraft.player.getMainHandItem()
                : (minecraft.player.getOffhandItem().getItem()
                    instanceof com.worldsbeyond.core.ExplorerAtlasItem
                    ? minecraft.player.getOffhandItem() : ItemStack.EMPTY);
        if (stack.isEmpty()) return false;

        boolean scissorEnabled = false;
        boolean mapPosePushed = false;
        try {
            restoreMapViewIfNeeded();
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

            long gameTime = minecraft.level.getGameTime();
            if (cachedAtlasLevel == minecraft.level
                && cachedAtlasFailureTime != Long.MIN_VALUE
                && gameTime >= cachedAtlasFailureTime
                && gameTime - cachedAtlasFailureTime < 20L) {
                return false;
            }
            boolean refreshTiles = cachedAtlasLevel != minecraft.level
                || cachedAtlasId != atlasId
                || cachedAtlasChunkX != centerChunkX
                || cachedAtlasChunkZ != centerChunkZ
                || cachedAtlasTileTime == Long.MIN_VALUE
                || gameTime < cachedAtlasTileTime
                || gameTime - cachedAtlasTileTime >= 20L;
            if (refreshTiles) {
                List<hunternif.mc.impl.atlas.client.SubTile> refreshedTiles = new ArrayList<>();
                hunternif.mc.api.client.AtlasClientAPI.getTileAPI()
                    .getTiles(minecraft.level, atlasId, scope, 1)
                    .forEach(quartet -> {
                        for (hunternif.mc.impl.atlas.client.SubTile subtile : quartet) {
                            if (subtile.tile != null) refreshedTiles.add(subtile);
                        }
                    });
                cachedAntiqueAtlasTiles = List.copyOf(refreshedTiles);
                cachedAtlasLevel = minecraft.level;
                cachedAtlasId = atlasId;
                cachedAtlasChunkX = centerChunkX;
                cachedAtlasChunkZ = centerChunkZ;
                cachedAtlasTileTime = gameTime;
                cachedAtlasFailureTime = Long.MIN_VALUE;
            }

            // An empty tile set is not a successful map render. Allow the sampled
            // Worlds Beyond terrain map to draw instead of leaving blank parchment.
            if (cachedAntiqueAtlasTiles.isEmpty()) return false;

            antiqueMapViewportX = innerX;
            antiqueMapViewportY = innerY;
            antiqueMapViewportW = innerW;
            antiqueMapViewportH = innerH;
            graphics.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);
            scissorEnabled = true;

            // Antique Atlas SubTile.x/y are GLOBAL map-grid coordinates in subtile
            // units (two subtiles per chunk), not offsets relative to the requested Rect.
            // Subtract the scope origin before converting each 4px subtile to screen space.
            double mapCenterX = innerX + 116.0D;
            double mapCenterY = innerY + 116.0D;
            graphics.pose().pushPose();
            mapPosePushed = true;
            graphics.pose().translate(mapCenterX, mapCenterY, 0.0D);
            graphics.pose().scale((float) antiqueMapZoom, (float) antiqueMapZoom, 1.0F);
            graphics.pose().translate(-mapCenterX + antiqueMapPanX,
                -mapCenterY + antiqueMapPanY, 0.0D);

            boolean drewTile = false;
            for (hunternif.mc.impl.atlas.client.SubTile subtile : cachedAntiqueAtlasTiles) {
                int drawX = innerX + AtlasMapCoordinates.subtilePixelOffset(subtile.x, minChunkX);
                int drawY = innerY + AtlasMapCoordinates.subtilePixelOffset(subtile.y, minChunkZ);
                if (drawX + 4 < innerX || drawY + 4 < innerY
                    || drawX >= innerX + innerW || drawY >= innerY + innerH) continue;
                hunternif.mc.impl.atlas.client.texture.ITexture texture =
                    hunternif.mc.impl.atlas.client.TileTextureMap.instance().getTexture(subtile);
                if (texture != null) {
                    texture.draw(graphics, drawX, drawY, 4, 4,
                        subtile.getTextureU() * 8, subtile.getTextureV() * 8, 8, 8);
                    drewTile = true;
                }
            }

            if (!drewTile) {
                graphics.pose().popPose();
                mapPosePushed = false;
                graphics.disableScissor();
                scissorEnabled = false;
                return false;
            }

            int playerMapX = innerX + AtlasMapCoordinates.chunkCenterPixelOffset(centerChunkX, minChunkX);
            int playerMapY = innerY + AtlasMapCoordinates.chunkCenterPixelOffset(centerChunkZ, minChunkZ);
            graphics.fill(playerMapX - 4, playerMapY - 4, playerMapX + 5, playerMapY + 5, 0xFFFFD34F);
            graphics.fill(playerMapX - 1, playerMapY - 7, playerMapX + 2, playerMapY - 4, 0xFFFFD34F);
            graphics.fill(playerMapX - 1, playerMapY + 5, playerMapX + 2, playerMapY + 8, 0xFFFFD34F);
            graphics.pose().popPose();
            mapPosePushed = false;
            graphics.disableScissor();
            scissorEnabled = false;
            graphics.drawString(font, Math.round(antiqueMapZoom * 100.0D) + "%",
                x + w - 55, y + 8, 0xFF49371F, false);
            drawCompassRose(graphics, x + w - 22, y + 34);
            return true;
        } catch (RuntimeException exception) {
            if (mapPosePushed) graphics.pose().popPose();
            if (scissorEnabled) graphics.disableScissor();
            cachedAntiqueAtlasTiles = List.of();
            cachedAtlasLevel = minecraft.level;
            cachedAtlasTileTime = minecraft.level.getGameTime();
            cachedAtlasFailureTime = cachedAtlasTileTime;
            WorldsBeyond.LOGGER.warn("Antique Atlas tile rendering failed; using the sampled Worlds Beyond map.", exception);
            return false;
        }
    }

    private void restoreMapViewIfNeeded() {
        if (antiqueMapViewRestored || minecraft == null || minecraft.level == null) return;
        double[] view = AtlasSession.getMapView(minecraft.level);
        antiqueMapZoom = view[0];
        antiqueMapPanX = view[1];
        antiqueMapPanY = view[2];
        antiqueMapViewRestored = true;
    }

    /** Draw a small reset-to-player control in the map's upper-right frame. */
    private void drawMapReturnControl(GuiGraphics graphics, int mapX, int mapY,
                                      int mapW, int mouseX, int mouseY) {
        int x = mapX + mapW - 31;
        int y = mapY + 4;
        boolean hovered = mouseX >= x && mouseX < x + 23 && mouseY >= y && mouseY < y + 17;
        graphics.fill(x, y, x + 23, y + 17, hovered ? 0xFF9B7542 : 0xFF77532E);
        graphics.fill(x + 1, y + 1, x + 22, y + 16, hovered ? 0xFFE8D39E : 0xFFD7C18D);
        graphics.drawCenteredString(font, "↺", x + 11, y + 3, 0xFF49301E);
        if (hovered) {
            graphics.renderTooltip(font, Component.literal("Вернуться к позиции игрока"), mouseX, mouseY);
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
        restoreMapViewIfNeeded();
        antiqueMapViewportX = innerX;
        antiqueMapViewportY = innerY;
        antiqueMapViewportW = innerW;
        antiqueMapViewportH = innerH;

        graphics.fill(x + 5, y + 19, x + w - 5, y + h - 19, 0xFFD5C294);
        graphics.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);
        double mapCenterX = innerX + innerW / 2.0D;
        double mapCenterY = innerY + innerH / 2.0D;
        graphics.pose().pushPose();
        graphics.pose().translate(mapCenterX, mapCenterY, 0.0D);
        graphics.pose().scale((float) antiqueMapZoom, (float) antiqueMapZoom, 1.0F);
        graphics.pose().translate(-mapCenterX + antiqueMapPanX,
            -mapCenterY + antiqueMapPanY, 0.0D);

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
                int terrainHeight = index < terrainHeights.length ? terrainHeights[index] & 255 : 128;
                int shade = (terrainHeight - 96) / 9;
                graphics.fill(x0, y0, x1, y1, shade(base, shade));
                if (terrainHeight > 175 && type != 1 && type != 2) {
                    graphics.fill(x0, y0, x1, Math.min(y1, y0 + 1), 0x558C8170);
                }
            }
        }
        drawCartographerInk(graphics, innerX, innerY, innerW, innerH);
        graphics.pose().popPose();
        graphics.disableScissor();

        // Double-line engraved frame and corner registration marks stay fixed while
        // the terrain, inked contours and discovery pins move beneath the viewport.
        graphics.fill(x + 5, y + 19, x + w - 5, y + 20, 0x99533E27);
        graphics.fill(x + 5, y + h - 20, x + w - 5, y + h - 19, 0x99533E27);
        graphics.drawString(font, "КАРТА ПУТЕШЕСТВЕННИКА", x + 9, y + 8, 0xFF49371F, false);
        graphics.drawString(font, Math.round(antiqueMapZoom * 100.0D) + "%",
            x + w - 55, y + 8, 0xFF49371F, false);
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

    /** Draw markers in the same world-to-pixel coordinate space as the visible map tiles. */
    private void drawMapMarkers(GuiGraphics graphics, int mapX, int mapY, int mapW, int mapH,
                                boolean antiqueAtlas, int mouseX, int mouseY) {
        int innerX = antiqueAtlas ? mapX + 5 : mapX + 9;
        int innerY = antiqueAtlas ? mapY + 22 : mapY + 23;
        int innerW = antiqueAtlas ? mapW - 10 : mapW - 18;
        int innerH = antiqueAtlas ? mapH - 45 : mapH - 46;
        double pixelsPerBlockX = antiqueAtlas ? 0.5D : innerW / (double) (33 * 62);
        double pixelsPerBlockZ = antiqueAtlas ? 0.5D : innerH / (double) (33 * 62);
        int centerX = antiqueAtlas ? innerX + 116 : innerX + innerW / 2;
        int centerY = antiqueAtlas ? innerY + 116 : innerY + innerH / 2;
        graphics.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0.0D);
        graphics.pose().scale((float) antiqueMapZoom, (float) antiqueMapZoom, 1.0F);
        graphics.pose().translate(-centerX + antiqueMapPanX,
            -centerY + antiqueMapPanY, 0.0D);
        AtlasDiscovery.Marker hovered = null;
        double mapCenterX = innerX + innerW / 2.0D;
        double mapCenterY = innerY + innerH / 2.0D;
        for (AtlasDiscovery.Marker marker : markers) {
            int px = centerX + (int) Math.round((marker.x() - playerX) * pixelsPerBlockX);
            int py = centerY + (int) Math.round((marker.z() - playerZ) * pixelsPerBlockZ);
            // The Antique Atlas tile grid is anchored at inner + 116 px, not
            // at the viewport midpoint. Use the same pivot as its rendered map
            // and markerAt() so pins remain glued to their underlying map tiles.
            double screenX = centerX + (px - centerX + antiqueMapPanX) * antiqueMapZoom;
            double screenY = centerY + (py - centerY + antiqueMapPanY) * antiqueMapZoom;
            if (screenX < innerX || screenX >= innerX + innerW
                || screenY < innerY || screenY >= innerY + innerH) continue;
            boolean selected = marker.id().equals(selectedMarkerId);
            boolean over = Math.abs(mouseX - screenX) <= 7 && Math.abs(mouseY - screenY) <= 7;
            if (over) {
                hovered = marker;
                if (marker.kind() != null && marker.kind().contains("BOSS")) {
                    long now = Util.getMillis();
                    if (!marker.id().equals(lastSparkleMarkerId) || now - lastSparkleAt >= 700L) {
                        Minecraft client = Minecraft.getInstance();
                        if (client.player != null) {
                            var player = client.player;
                            AtlasParticles.emitSparkle(client, player,
                                player.getX(), player.getY() + 1.0D, player.getZ());
                        }
                        lastSparkleMarkerId = marker.id();
                        lastSparkleAt = now;
                    }
                }
            }
            int color = markerColor(marker.kind());
            if (selected) graphics.fill(px - 7, py - 7, px + 8, py + 8, 0x88FFF0A0);
            if (marker.kind() != null && marker.kind().contains("BOSS")) {
                // Golden shield marks a boss arena.
                graphics.fill(px - 5, py - 6, px + 5, py + 4, 0x88301F16);
                graphics.fill(px - 4, py - 6, px + 4, py + 2, 0xFFFFD16A);
                graphics.fill(px - 5, py - 3, px + 5, py + 2, 0xFFE9B94F);
                graphics.fill(px - 4, py + 2, px + 4, py + 5, 0xFFD49A35);
                graphics.fill(px - 2, py + 5, px + 2, py + 7, 0xFFD49A35);
                graphics.fill(px - 1, py - 4, px + 2, py + 1, 0xFF80552A);
            } else if (marker.kind() != null && marker.kind().contains("STORY")) {
                // Blue flag points to a story or quest entrance.
                graphics.fill(px - 1, py - 7, px + 1, py + 6, 0xFF59442E);
                graphics.fill(px, py - 7, px + 7, py - 2, 0xFF315D85);
                graphics.fill(px + 1, py - 6, px + 6, py - 3, 0xFF73B7E8);
                graphics.fill(px - 2, py + 5, px + 3, py + 7, 0xFF59442E);
            } else {
                graphics.fill(px - 3, py - 1, px + 4, py + 5, 0x88301F16);
                graphics.fill(px - 3, py - 4, px + 4, py + 3, 0xFFF3E7C8);
                graphics.fill(px - 2, py - 3, px + 3, py + 2, color);
                graphics.fill(px - 1, py + 2, px + 2, py + 6, color);
                graphics.fill(px - 1, py - 2, px + 1, py, 0x99FFFFFF);
            }
        }
        graphics.fill(centerX - 4, centerY - 4, centerX + 5, centerY + 5, 0xFF3B3024);
        graphics.fill(centerX - 2, centerY - 2, centerX + 3, centerY + 3, 0xFFFFD34F);
        graphics.fill(centerX - 1, centerY - 7, centerX + 2, centerY - 4, 0xFFFFD34F);
        graphics.pose().popPose();
        graphics.disableScissor();
        if (hovered != null) {
            graphics.renderTooltip(font, Component.literal(hovered.name() + "\n"
                + markerKindName(hovered.kind()) + "\nX: " + hovered.x() + " Y: " + hovered.y()
                + " Z: " + hovered.z()), mouseX, mouseY);
        }
    }

    private AtlasDiscovery.Marker markerAt(double mouseX, double mouseY) {
        int mapX = width / 2 - 260 + 12;
        int mapY = height / 2 - 170 + 62;
        int mapW = 238, mapH = 242;
        int innerX = lastAntiqueAtlasRendered ? mapX + 5 : mapX + 9;
        int innerY = lastAntiqueAtlasRendered ? mapY + 22 : mapY + 23;
        int innerW = lastAntiqueAtlasRendered ? mapW - 10 : mapW - 18;
        int innerH = lastAntiqueAtlasRendered ? mapH - 45 : mapH - 46;
        if (mouseX < innerX || mouseX >= innerX + innerW || mouseY < innerY || mouseY >= innerY + innerH)
            return null;
        double scaleX = lastAntiqueAtlasRendered ? 0.5D : innerW / (double) (33 * 62);
        double scaleZ = lastAntiqueAtlasRendered ? 0.5D : innerH / (double) (33 * 62);
        int centerX = lastAntiqueAtlasRendered ? innerX + 116 : innerX + innerW / 2;
        int centerY = lastAntiqueAtlasRendered ? innerY + 116 : innerY + innerH / 2;
        mouseX = centerX + (mouseX - centerX) / antiqueMapZoom - antiqueMapPanX;
        mouseY = centerY + (mouseY - centerY) / antiqueMapZoom - antiqueMapPanY;
        AtlasDiscovery.Marker nearest = null;
        double nearestDistance = 8.0D * 8.0D;
        for (AtlasDiscovery.Marker marker : markers) {
            double px = centerX + (marker.x() - playerX) * scaleX;
            double py = centerY + (marker.z() - playerZ) * scaleZ;
            double dx = mouseX - px, dy = mouseY - py;
            double distance = dx * dx + dy * dy;
            if (distance <= nearestDistance) {
                nearest = marker;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private AtlasDiscovery.Marker selectedMarker() {
        for (AtlasDiscovery.Marker marker : markers) {
            if (marker.id().equals(selectedMarkerId)) return marker;
        }
        return null;
    }

    private int markerColor(String kind) {
        if (kind != null && kind.contains("BOSS")) return 0xFFE9B94F;
        if (kind != null && kind.contains("SECRET")) return 0xFFB58A36;
        if (kind != null && kind.contains("STORY")) return 0xFF4D94CE;
        return 0xFF557A50;
    }

    private String markerKindName(String kind) {
        if (kind == null) return "Место";
        if (kind.contains("BOSS")) return "Арена босса";
        if (kind.contains("SECRET")) return "Тайное место";
        if (kind.contains("STORY")) return "Сюжетное место";
        return "Открытое место";
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (antiqueMapDragging && button == 0) {
            antiqueMapPanX = Math.max(-antiqueMapViewportW * 0.65D,
                Math.min(antiqueMapViewportW * 0.65D, antiqueMapPanX + dragX));
            antiqueMapPanY = Math.max(-antiqueMapViewportH * 0.65D,
                Math.min(antiqueMapViewportH * 0.65D, antiqueMapPanY + dragY));
            antiqueMapLastMouseX = mouseX;
            antiqueMapLastMouseY = mouseY;
            if (minecraft != null && minecraft.level != null)
                AtlasSession.saveMapView(minecraft.level, antiqueMapZoom, antiqueMapPanX, antiqueMapPanY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && antiqueMapDragging) {
            antiqueMapDragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollDelta) {
        if (lastMapRendered && scrollDelta != 0.0D
            && mouseX >= antiqueMapViewportX && mouseX < antiqueMapViewportX + antiqueMapViewportW
            && mouseY >= antiqueMapViewportY && mouseY < antiqueMapViewportY + antiqueMapViewportH) {
            double nextZoom = Math.max(0.75D, Math.min(2.5D,
                antiqueMapZoom + (scrollDelta > 0.0D ? 0.15D : -0.15D)));
            if (nextZoom != antiqueMapZoom) {
                antiqueMapZoom = nextZoom;
                antiqueMapPanX = Math.max(-antiqueMapViewportW * 0.65D,
                    Math.min(antiqueMapViewportW * 0.65D, antiqueMapPanX));
                antiqueMapPanY = Math.max(-antiqueMapViewportH * 0.65D,
                    Math.min(antiqueMapViewportH * 0.65D, antiqueMapPanY));
                if (minecraft != null && minecraft.level != null)
                    AtlasSession.saveMapView(minecraft.level, antiqueMapZoom, antiqueMapPanX, antiqueMapPanY);
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollDelta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Click the narrow cloth tabs themselves; they are not rectangular GUI buttons.
        // Keep the clickable region aligned with the full visible cloth ribbon,
        // including its folded pointed tip (rendered from +0 through +27 pixels).
        int bookmarkLeft = width / 2 - 260 + 510;
        int bookmarkTop = height / 2 - 170 + 51;
        if (button == 0 && mouseX >= bookmarkLeft && mouseX <= bookmarkLeft + 25) {
            int index = (int) ((mouseY - bookmarkTop) / 43.0D);
            if (index >= 0 && index < 6) {
                int localY = (int) (mouseY - bookmarkTop) - index * 43;
                if (localY >= 0 && localY <= 27) {
                    switch (index) {
                        case 0 -> { /* Map is already the active atlas section. */ }
                        case 1 -> beginBookmarkTurn(TitleScreen::open);
                        case 2 -> beginBookmarkTurn(TalentBookScreen::open);
                        case 3 -> beginBookmarkTurn(() -> StoryJournalScreen.open(floor, stories, storyStates));
                        case 4 -> beginBookmarkTurn(() -> {
                            if (minecraft != null && minecraft.player != null)
                                AtlasSession.openSection(new ExplorerInventoryScreen(minecraft.player));
                        });
                        case 5 -> beginBookmarkTurn(DivineSkillTreeScreen::open);
                    }
                    return true;
                }
            }
        }
        // Hit-test the engraved 10x10 floor index. Locked plaques remain visible but inert.
        int indexLeft = width / 2 - 260 + 272;
        int indexTop = height / 2 - 170 + 76;
        if (button == 0 && mouseX >= indexLeft && mouseX < indexLeft + 220
            && mouseY >= indexTop && mouseY < indexTop + 160) {
            int column = (int) ((mouseX - indexLeft) / 22.0D);
            int row = (int) ((mouseY - indexTop) / 16.0D);
            int cellX = (int) (mouseX - indexLeft) % 22;
            int cellY = (int) (mouseY - indexTop) % 16;
            if (column < 10 && row < 10 && cellX < 21 && cellY < 15) {
                int targetFloor = row * 10 + column + 1;
                if (targetFloor <= highestUnlockedFloor) {
                    if (minecraft != null && minecraft.player != null) {
                        var player = minecraft.player;
                        AtlasParticles.emitSparkle(minecraft, player,
                            player.getX(), player.getY() + 1.0D, player.getZ());
                    }
                    requestFloorWithAnimation(targetFloor);
                }
                return true;
            }
        }
        int mapResetX = width / 2 - 260 + 12 + 238 - 31;
        int mapResetY = height / 2 - 170 + 62 + 4;
        if (button == 0 && handleMapZoomClick(mouseX, mouseY)) return true;
        if (button == 0 && mouseX >= mapResetX && mouseX < mapResetX + 23
            && mouseY >= mapResetY && mouseY < mapResetY + 17) {
            antiqueMapZoom = 1.0D;
            antiqueMapPanX = 0.0D;
            antiqueMapPanY = 0.0D;
            if (minecraft != null && minecraft.level != null) {
                AtlasSession.saveMapView(minecraft.level, antiqueMapZoom, antiqueMapPanX, antiqueMapPanY);
            }
            return true;
        }

        AtlasDiscovery.Marker marker = markerAt(mouseX, mouseY);
        if (marker != null) {
            selectedMarkerId = marker.id();
            if (button == 1 && minecraft != null) {
                minecraft.keyboardHandler.setClipboard("X: " + marker.x() + " Y: " + marker.y()
                    + " Z: " + marker.z());
            }
            return true;
        }
        int mapX = width / 2 - 260 + 12;
        int mapY = height / 2 - 170 + 62;
        if (lastMapRendered && mouseX >= antiqueMapViewportX
            && mouseX < antiqueMapViewportX + antiqueMapViewportW
            && mouseY >= antiqueMapViewportY && mouseY < antiqueMapViewportY + antiqueMapViewportH
            && button == 0) {
            antiqueMapDragging = true;
            antiqueMapLastMouseX = mouseX;
            antiqueMapLastMouseY = mouseY;
            selectedMarkerId = "";
            return true;
        }
        if (mouseX >= mapX && mouseX <= mapX + 238 && mouseY >= mapY && mouseY <= mapY + 242) {
            selectedMarkerId = "";
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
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

    /**
     * Reverse the pickup/open sequence when the player closes the atlas:
     * pages settle, the cover shuts, then the book is lowered out of view.
     */
    private boolean renderBookClosing(GuiGraphics graphics) {
        long elapsed = Util.getMillis() - transitionStartedAt;
        float progress = Math.min(1.0F, Math.max(0.0F, elapsed / 1180.0F));
        if (progress >= 1.0F) {
            closing = false;
            AtlasSession.clear();
            if (minecraft != null) minecraft.setScreen(null);
            return true;
        }

        int cx = width / 2;
        int cy = height / 2;
        float settle = smoothStep(0.0F, 0.18F, progress);
        float cover = smoothStep(0.16F, 0.66F, progress);
        float pickup = smoothStep(0.57F, 0.78F, progress);
        float lower = smoothStep(0.76F, 1.0F, progress);
        float pageFlutter = (float)Math.sin(progress * Math.PI * 11.0F) * (1.0F - cover) * 5.0F;

        graphics.fill(0, 0, width, height, 0x66090000);
        if (progress < 0.78F) {
            float scale = 1.0F - pickup * 0.10F;
            float lift = -settle * 5.0F - pickup * 8.0F;
            graphics.pose().pushPose();
            graphics.pose().translate(cx, cy + lift, 180.0F);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees((float)Math.sin(progress * Math.PI) * 1.4F));
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.pose().translate(-cx, -cy, 0.0F);

            int halfW = 178;
            int halfH = 116;
            int top = cy - halfH;
            int bottom = cy + halfH;
            graphics.fill(cx - halfW - 10, top - 9, cx + halfW + 10, bottom + 10, 0xAA120C08);
            graphics.fill(cx - halfW - 6, top - 6, cx + halfW + 6, bottom + 7, 0xFF49301D);
            graphics.fill(cx - halfW, top, cx + halfW, bottom, 0xFFB88A4E);

            // The paper stack compresses toward the spine; staggered edges suggest several leaves.
            for (int leaf = 0; leaf < 5; leaf++) {
                int inset = 5 + leaf * 2;
                int edge = Math.round((1.0F - cover) * (halfW - 12) + cover * 7.0F);
                int yOffset = Math.round(pageFlutter * (leaf + 1) / 5.0F);
                int paper = leaf % 2 == 0 ? 0xFFF0E3C5 : 0xFFE5D4B2;
                graphics.fill(cx - edge, top + inset + yOffset, cx - 4, bottom - inset + yOffset, paper);
                graphics.fill(cx + 4, top + inset - yOffset, cx + edge, bottom - inset - yOffset, paper);
                graphics.fill(cx - edge, top + inset, cx - edge + 2, bottom - inset, 0x66916F48);
                graphics.fill(cx + edge - 2, top + inset, cx + edge, bottom - inset, 0x66916F48);
            }

            // Leather front cover closes around the fixed spine, with a narrowing projected face.
            float openWidth = 170.0F * (1.0F - cover) + 7.0F;
            int coverLeft = Math.round(cx - openWidth);
            int coverRight = cx;
            graphics.fill(coverLeft - 4, top - 5, coverRight + 3, bottom + 5, 0xFF302016);
            graphics.fill(coverLeft, top, coverRight, bottom, 0xFF704426);
            graphics.fill(coverLeft + 4, top + 4, coverRight - 2, bottom - 4, 0xFF93643A);
            graphics.fill(coverLeft + 7, top + 7, coverLeft + 9, bottom - 7, 0xFFB88A4E);
            graphics.fill(coverRight - 3, top - 2, coverRight + 2, bottom + 2, 0xFF4A2E1C);
            graphics.fill(cx - 3, top - 7, cx + 4, bottom + 7, 0xFF3B2517);
            graphics.fill(cx - 1, top - 7, cx + 1, bottom + 7, 0xFFC49A5C);
            graphics.fill(coverLeft + 20, cy - 2, coverLeft + 44, cy + 2, 0xFFD8B66D);

            // Hand reaches under the fore-edge and takes the book's weight before lowering it.
            int handAlpha = Math.round(Math.min(1.0F, pickup * (1.0F - lower)) * 255.0F);
            int skin = (handAlpha << 24) | 0x00C58A62;
            int sleeve = (handAlpha << 24) | 0x003D5360;
            int handBaseY = cy + 54;
            int handY = handBaseY + 7 - Math.round(pickup * 5.0F);
            graphics.fill(cx + 45, handY + 13, cx + 91, handY + 39, sleeve);
            graphics.fill(cx + 52, handY + 3, cx + 87, handY + 22, skin);
            graphics.fill(cx + 40, handY - 5, cx + 66, handY + 12, skin);
            graphics.fill(cx + 60, handY - 7, cx + 88, handY + 9, skin);
            graphics.fill(cx + 75, handY + 1, cx + 94, handY + 10, skin);
            // Separate curled fingertips and a small highlight make the grip read as a hand,
            // rather than a single flat palm silhouette.
            graphics.fill(cx + 83, handY - 5, cx + 101, handY + 2, skin);
            graphics.fill(cx + 88, handY + 3, cx + 103, handY + 10, skin);
            graphics.fill(cx + 58, handY + 4, cx + 83, handY + 7, 0x44F4C39A);
            graphics.fill(cx + 94, handY + 4, cx + 99, handY + 6, 0x66F4D6B8);
            graphics.pose().popPose();
            renderPlayerAtlasArm(graphics, cx + 58, cy + 8 + Math.round(pickup * 12.0F),
                pickup, pickup * (1.0F - lower));
        } else {
            float scale = 6.2F - lower * 2.8F;
            float bookY = lower * 185.0F;
            int bottom = cy + 54;
            renderAtlasModel(graphics, cx, cy, scale, -3.0F - lower * 9.0F, bookY);
            int alpha = Math.round((1.0F - lower) * 255.0F);
            int skin = (alpha << 24) | 0x00C58A62;
            int sleeve = (alpha << 24) | 0x003D5360;
            graphics.fill(cx + 44, bottom + 10, cx + 91, bottom + 38, sleeve);
            graphics.fill(cx + 51, bottom + 1, cx + 88, bottom + 23, skin);
            graphics.fill(cx + 39, bottom - 7, cx + 67, bottom + 12, skin);
            graphics.fill(cx + 62, bottom - 8, cx + 91, bottom + 10, skin);
            graphics.fill(cx + 82, bottom - 13, cx + 101, bottom - 5, skin);
            graphics.fill(cx + 88, bottom - 5, cx + 103, bottom + 2, skin);
            graphics.fill(cx + 56, bottom - 2, cx + 81, bottom + 1, 0x44F4C39A);
            renderPlayerAtlasArm(graphics, cx + 58, cy + 12 + Math.round(lower * 45.0F),
                pickup, 1.0F - lower);
        }
        float textAlpha = 1.0F - lower;
        int textColor = (Math.round(textAlpha * 255.0F) << 24) | 0x00FFE7B5;
        graphics.drawCenteredString(font, progress < 0.57F ? "Закрываете страницы…" : "Убираете атлас…",
            cx, cy + 151, textColor);
        return true;
    }

    private static float smoothStep(float edge0, float edge1, float value) {
        float t = Math.max(0.0F, Math.min(1.0F, (value - edge0) / (edge1 - edge0)));
        return t * t * (3.0F - 2.0F * t);
    }
    @Override
    public void removed() {
        antiqueMapDragging = false;
        super.removed();
    }

    @Override
    public void onClose() {
        if (closing) return;
        closing = true;
        transitionAnimation = "close";
        transitionAnimationTriggered = false;
        transitionStartedAt = Util.getMillis();
        WorldsBeyondNetwork.requestAtlasCloseAnimation();
    }

    private static int brightenBookmark(int color) {
        int red = Math.min(255, ((color >> 16) & 255) + 35);
        int green = Math.min(255, ((color >> 8) & 255) + 35);
        int blue = Math.min(255, (color & 255) + 35);
        return (color & 0xFF000000) | (red << 16) | (green << 8) | blue;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
