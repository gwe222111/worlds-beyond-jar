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
    private final String patronName;
    private final int favor;
    private final int points;
    private final int playerX;
    private final int playerZ;

    public AtlasScreen(List<AtlasDiscovery.Marker> markers, String patronName, int favor, int points,
                       int floor, int playerX, int playerZ, List<AdditionalStoryCatalog.Story> stories,
                       List<AdditionalStoryProgress.State> storyStates) {
        super(Component.literal("Атлас искателя"));
        this.markers = List.copyOf(markers);
        this.patronName = patronName;
        this.favor = favor;
        this.points = points;
        this.floor = Math.max(1, Math.min(100, floor));
        this.playerX = playerX;
        this.playerZ = playerZ;
        this.stories = List.copyOf(stories);
        this.storyStates = List.copyOf(storyStates);
    }

    public static void open(List<AtlasDiscovery.Marker> markers, String patronName,
                            int favor, int points, int floor, int playerX, int playerZ,
                            List<AdditionalStoryCatalog.Story> stories,
                            List<AdditionalStoryProgress.State> storyStates) {
        net.minecraft.client.Minecraft.getInstance().setScreen(
            new AtlasScreen(markers, patronName, favor, points, floor, playerX, playerZ, stories, storyStates));
    }

    @Override
    protected void init() {
        int left = width / 2 - 260;
        int top = height / 2 - 170;
        addRenderableWidget(Button.builder(Component.literal("‹"),
            button -> WorldsBeyondNetwork.requestAtlasFloor(floor - 1))
            .bounds(left + 8, top + 8, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("›"),
            button -> WorldsBeyondNetwork.requestAtlasFloor(floor + 1))
            .bounds(left + 36, top + 8, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Книги"),
            button -> TalentBookScreen.open())
            .bounds(left + 438, top + 8, 72, 20).build());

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
        graphics.fill(mapX, mapY, mapX + mapW, mapY + mapH, 0xFFBDA77A);
        graphics.fill(mapX + 4, mapY + 4, mapX + mapW - 4, mapY + mapH - 4, 0xFFE0D0A2);
        for (int i = 1; i < 8; i++) {
            int gx = mapX + 4 + i * (mapW - 8) / 8;
            int gz = mapY + 4 + i * (mapH - 8) / 8;
            graphics.fill(gx, mapY + 4, gx + 1, mapY + mapH - 4, 0x33715B39);
            graphics.fill(mapX + 4, gz, mapX + mapW - 4, gz + 1, 0x33715B39);
        }
        graphics.drawString(font, "Карта этажа • радиус 4096 блоков", mapX + 8, mapY + 8, 0xFF49371F, false);
        drawMapMarkers(graphics, mapX + 10, mapY + 27, mapW - 20, mapH - 39);
        if (markers.isEmpty()) {
            graphics.drawCenteredString(font, "Исследуй этаж, чтобы открыть места",
                mapX + mapW / 2, mapY + mapH / 2, 0xFF5C4A31);
        }

        int panelX = left + 272;
        graphics.drawString(font, "Дополнительные истории", panelX, top + 65, 0xFFE7D8A5, false);
        for (int i = 0; i < stories.size() && i < 5; i++) {
            AdditionalStoryCatalog.Story story = stories.get(i);
            AdditionalStoryProgress.State state = storyStates.get(i);
            int y = top + 82 + i * 44;
            int color = switch (story.difficulty()) {
                case EASY -> 0xFF83D58B;
                case MEDIUM -> 0xFFFFD166;
                case HARD -> 0xFFFF7777;
                case VERY_HARD -> 0xFFCE66FF;
            };
            graphics.drawString(font, story.title() + " • " + typeName(story.type()) + " — " + difficultyName(story.difficulty()),
                panelX, y, color, false);
            graphics.drawString(font, story.description(), panelX, y + 14, 0xFFCCCCCC, false);
            graphics.drawString(font, "Статус: " + stateName(state), panelX, y + 29,
                0xFFAAAAAA, false);
        }

        graphics.drawString(font, "Отметок на карте: " + markers.size(),
            panelX, top + 310, 0xFFFFD56A, false);
        graphics.drawCenteredString(font, "Истории необязательны для прохождения этажей.",
            width / 2, top + 321, 0xFFBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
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

    private static String typeName(AdditionalStoryCatalog.StoryType type) {
        return switch (type) {
            case SURVIVORS -> "Выжившие";
            case MONSTER_HUNT -> "Охота";
            case DARK_CULT -> "Культ";
            case DUNGEON -> "Подземелье";
            case CIVILIZATION -> "Цивилизация";
            case DIVINE_TRIAL -> "Божественное испытание";
        };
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
