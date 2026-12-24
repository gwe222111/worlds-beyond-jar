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
            graphics.drawCenteredString(font, "Исследуй этаж, чтобы открыть места",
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

    private void drawFloorMap(GuiGraphics graphics, int x, int y, int w, int h) {
        int outer = floor <= 10 ? 0xFF6D8150 : floor <= 20 ? 0xFFB88C4F
            : floor <= 30 ? 0xFF789EAD : floor <= 40 ? 0xFF477A50
            : floor <= 60 ? 0xFF665B58 : floor <= 80 ? 0xFF77664E
            : floor <= 90 ? 0xFF66518A : 0xFF8A794E;
        graphics.fill(x, y, x + w, y + h, 0xFF342B20);
        graphics.fill(x + 3, y + 3, x + w - 3, y + h - 3, outer);
        graphics.fill(x + 7, y + 7, x + w - 7, y + h - 7, 0x668D9870);
        for (int i = 1; i < 8; i++) {
            int gx = x + 7 + i * (w - 14) / 8;
            int gz = y + 7 + i * (h - 14) / 8;
            graphics.fill(gx, y + 7, gx + 1, y + h - 7, 0x33715B39);
            graphics.fill(x + 7, gz, x + w - 7, gz + 1, 0x33715B39);
        }
        graphics.drawString(font, "Карта этажа • радиус 4096 блоков",
            x + 8, y + 8, 0xFFFFFFFF, false);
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
