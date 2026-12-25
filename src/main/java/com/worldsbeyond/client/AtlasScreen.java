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

import java.util.List;
import java.util.Random;

public final class AtlasScreen extends Screen {
    private final List<AtlasDiscovery.Marker> markers;
    private final List<AdditionalStoryCatalog.Story> stories;
    private final List<AdditionalStoryProgress.State> storyStates;
    private final int floor;
    private final int highestUnlockedFloor;
    private final String patronName;
    private final int favor;
    private final int points;
    private final int playerX;
    private final int playerZ;

    public AtlasScreen(List<AtlasDiscovery.Marker> markers, String patronName, int favor, int points,
                       int floor, int playerX, int playerZ, int highestUnlockedFloor,
                       List<AdditionalStoryCatalog.Story> stories,
                       List<AdditionalStoryProgress.State> storyStates) {
        super(Component.literal("Атлас искателя"));
        this.markers = List.copyOf(markers);
        this.patronName = patronName;
        this.favor = favor;
        this.points = points;
        this.floor = Math.max(1, Math.min(100, floor));
        this.highestUnlockedFloor = Math.max(this.floor, Math.min(100, highestUnlockedFloor));
        this.playerX = playerX;
        this.playerZ = playerZ;
        this.stories = List.copyOf(stories);
        this.storyStates = List.copyOf(storyStates);
    }

    public static void open(List<AtlasDiscovery.Marker> markers, String patronName,
                            int favor, int points, int floor, int playerX, int playerZ,
                            int highestUnlockedFloor,
                            List<AdditionalStoryCatalog.Story> stories,
                            List<AdditionalStoryProgress.State> storyStates) {
        net.minecraft.client.Minecraft.getInstance().setScreen(
            new AtlasScreen(markers, patronName, favor, points, floor, playerX, playerZ,
                highestUnlockedFloor, stories, storyStates));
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
        addRenderableWidget(Button.builder(Component.literal("Книги"),
            button -> TalentBookScreen.open())
            .bounds(left + 438, top + 8, 72, 20).build());

        // Ten-by-ten floor index. Locked floors are visible as silhouettes but cannot be opened.
        int panelX = left + 272;
        int gridY = top + 82;
        for (int number = 1; number <= 100; number++) {
            final int targetFloor = number;
            int column = (number - 1) % 10;
            int row = (number - 1) / 10;
            String label = number == floor ? "◆" + number : Integer.toString(number);
            Button button = Button.builder(Component.literal(label),
                click -> WorldsBeyondNetwork.requestAtlasFloor(targetFloor))
                .bounds(panelX + column * 22, gridY + row * 18, 21, 17).build();
            button.active = number <= highestUnlockedFloor;
            addRenderableWidget(button);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = width / 2 - 260;
        int top = height / 2 - 170;
        graphics.fill(left, top, left + 520, top + 340, 0xE8202924);
        graphics.fill(left + 4, top + 4, left + 516, top + 32, 0xFF344C3A);
        graphics.drawCenteredString(font, title, width / 2, top + 13, 0xFFFFFF);

        graphics.drawString(font, "Этаж " + floor + "/100", left + 70, top + 13, 0xFFFFD56A, false);
        graphics.drawString(font, FloorCatalog.getZone(floor).title(), left + 135, top + 13,
            0xFFE7D8A5, false);
        if (!patronName.isBlank()) {
            graphics.drawString(font, "Покровитель: " + patronName + " • Благосклонность: "
                + favor + " • Очки: " + points, left + 12, top + 40, 0xFFB8C7B8, false);
        } else {
            graphics.drawString(font, "Покровитель не выбран", left + 12, top + 40, 0xFFDDDDDD, false);
        }

        int mapX = left + 12, mapY = top + 62, mapW = 245, mapH = 242;
        drawFloorMap(graphics, mapX, mapY, mapW, mapH);
        drawMapMarkers(graphics, mapX + 10, mapY + 27, mapW - 20, mapH - 39);
        if (markers.isEmpty()) {
            graphics.drawCenteredString(font, "Пока нет открытых отметок",
                mapX + mapW / 2, mapY + mapH / 2, 0xFF5C4A31);
        }
        graphics.drawString(font, "Твоя позиция: " + playerX + ", " + playerZ,
            mapX + 8, mapY + mapH - 17, 0xFF49371F, false);

        int panelX = left + 272;
        graphics.drawString(font, "Этажи Атласа", panelX, top + 65, 0xFFE7D8A5, false);
        graphics.drawString(font, "Открыто: " + highestUnlockedFloor + "/100",
            panelX + 142, top + 65, 0xFFB8C7B8, false);
        graphics.drawString(font, "◆ — выбранный этаж; серые — ещё закрыты",
            panelX, top + 265, 0xFFBBBBBB, false);

        graphics.drawString(font, "Истории этого этажа", panelX, top + 283, 0xFFE7D8A5, false);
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
                + " • " + stateName(state), panelX, top + 297 + i * 12, color, false);
        }
        if (stories.size() > shown) {
            graphics.drawString(font, "И ещё " + (stories.size() - shown) + " историй в журнале.",
                panelX, top + 333, 0xFFBBBBBB, false);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** Draws a parchment-style illustrated map. Terrain motifs are deterministic per floor. */
    private void drawFloorMap(GuiGraphics graphics, int x, int y, int w, int h) {
        int land = floor <= 10 ? 0xFFB6B07B : floor <= 20 ? 0xFFC9A66C
            : floor <= 30 ? 0xFFB8C9C8 : floor <= 40 ? 0xFF91A66E
            : floor <= 60 ? 0xFF9B8974 : floor <= 80 ? 0xFFB09A72
            : floor <= 90 ? 0xFF9B8AAE : 0xFFC2AE82;
        int ink = 0xFF55452F;
        graphics.fill(x, y, x + w, y + h, 0xFF382A1C);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFE0C994);
        graphics.fill(x + 5, y + 5, x + w - 5, y + h - 5, land);
        graphics.fill(x + 7, y + 7, x + w - 7, y + h - 7, 0x22745C36);

        Random random = new Random(0x51A7L + floor * 7919L);
        // Faint contour strokes give the page the look of a hand-drawn terrain chart.
        for (int i = 0; i < 13; i++) {
            int yy = y + 22 + random.nextInt(Math.max(1, h - 44));
            int xx = x + 8 + random.nextInt(18);
            int length = 30 + random.nextInt(Math.max(1, w - 55));
            int previousY = yy;
            for (int step = 0; step < length; step += 3) {
                int nextY = previousY + random.nextInt(5) - 2;
                drawMapLine(graphics, xx + step, previousY, xx + step + 3, nextY, 0x3353422B);
                previousY = nextY;
            }
        }

        // A winding river or frozen ravine is a visual landmark on the floor chart.
        int riverColor = floor >= 21 && floor <= 30 ? 0xFF7FAEBB : 0xFF638F9A;
        int riverX = x + w / 3;
        int riverY = y + 35;
        for (int i = 0; i < 42; i++) {
            int nextX = riverX + (i % 3 == 0 ? 2 : -1);
            int nextY = riverY + 4;
            drawMapLine(graphics, riverX, riverY, nextX, nextY, riverColor);
            drawMapLine(graphics, riverX + 1, riverY, nextX + 1, nextY, 0x668FD0D5);
            riverX = nextX;
            riverY = nextY;
            if (riverY > y + h - 18) break;
        }

        // Mountains, forests and dunes are drawn as map symbols, not raw grid lines.
        int features = floor >= 21 && floor <= 30 ? 17 : 22;
        for (int i = 0; i < features; i++) {
            int px = x + 15 + random.nextInt(Math.max(1, w - 30));
            int py = y + 28 + random.nextInt(Math.max(1, h - 42));
            if (floor <= 20 || (floor >= 61 && floor <= 70) || floor >= 81) {
                drawMountain(graphics, px, py, random.nextInt(5) + 5, ink,
                    floor >= 21 && floor <= 30);
            } else if (floor >= 31 && floor <= 40 || floor >= 1 && floor <= 10) {
                drawTree(graphics, px, py, ink);
            } else if (floor >= 21 && floor <= 30) {
                drawMountain(graphics, px, py, random.nextInt(5) + 5, 0xFF536B72, true);
            } else {
                drawRuinsSymbol(graphics, px, py, ink);
            }
        }

        // Map border, compass and scale.
        graphics.fill(x + 5, y + 5, x + w - 5, y + 6, 0x99533E27);
        graphics.fill(x + 5, y + h - 6, x + w - 5, y + h - 5, 0x99533E27);
        graphics.drawString(font, "N", x + w - 19, y + 10, ink, false);
        graphics.fill(x + w - 18, y + 20, x + w - 16, y + 31, ink);
        graphics.fill(x + w - 21, y + 23, x + w - 13, y + 25, ink);
        graphics.drawString(font, "МАСШТАБ 1:8192", x + 9, y + h - 15, ink, false);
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
        final double radius = 4096.0D;
        for (AtlasDiscovery.Marker marker : markers) {
            double dx = marker.x() - playerX;
            double dz = marker.z() - playerZ;
            if (Math.abs(dx) > radius || Math.abs(dz) > radius) continue;
            int px = x + w / 2 + (int) Math.round((dx / radius) * (w / 2 - 5));
            int pz = y + h / 2 + (int) Math.round((dz / radius) * (h / 2 - 5));
            int color = marker.kind().equals("MAIN_STORY") ? 0xFF9A2D25
                : marker.kind().equals("STORY_SITE") ? 0xFF285B9A : 0xFF59442B;
            graphics.fill(px - 3, pz - 3, px + 4, pz + 4, color);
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
    public boolean isPauseScreen() { return false; }
}
