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

    public AtlasScreen(List<AtlasDiscovery.Marker> markers, String patronName, int favor, int points,
                       int floor, List<AdditionalStoryCatalog.Story> stories,
                       List<AdditionalStoryProgress.State> storyStates) {
        super(Component.literal("Атлас искателя"));
        this.markers = List.copyOf(markers);
        this.patronName = patronName;
        this.favor = favor;
        this.points = points;
        this.floor = Math.max(1, Math.min(100, floor));
        this.stories = List.copyOf(stories);
        this.storyStates = List.copyOf(storyStates);
    }

    public static void open(List<AtlasDiscovery.Marker> markers, String patronName,
                            int favor, int points, int floor,
                            List<AdditionalStoryCatalog.Story> stories,
                            List<AdditionalStoryProgress.State> storyStates) {
        net.minecraft.client.Minecraft.getInstance().setScreen(
            new AtlasScreen(markers, patronName, favor, points, floor, stories, storyStates));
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

        for (int i = 0; i < stories.size() && i < 5; i++) {
            AdditionalStoryCatalog.Story story = stories.get(i);
            AdditionalStoryProgress.State state = storyStates.get(i);
            String label = state == AdditionalStoryProgress.State.COMPLETED ? "Готово"
                : state == AdditionalStoryProgress.State.ACTIVE ? "Продолжить" : "Начать";
            addRenderableWidget(Button.builder(Component.literal(label),
                button -> WorldsBeyondNetwork.startAdditionalStory(story.id()))
                .bounds(left + 426, top + 112 + i * 39, 82, 20).build());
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
        graphics.fill(mapX, mapY, mapX + mapW, mapY + mapH, 0xFFBDA77A);
        graphics.fill(mapX + 4, mapY + 4, mapX + mapW - 4, mapY + mapH - 4, 0xFFE0D0A2);
        for (int i = 1; i < 8; i++) {
            int gx = mapX + 4 + i * (mapW - 8) / 8;
            int gz = mapY + 4 + i * (mapH - 8) / 8;
            graphics.fill(gx, mapY + 4, gx + 1, mapY + mapH - 4, 0x33715B39);
            graphics.fill(mapX + 4, gz, mapX + mapW - 4, gz + 1, 0x33715B39);
        }
        graphics.drawString(font, "Карта обнаруженных мест", mapX + 8, mapY + 8, 0xFF49371F, false);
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
            int y = top + 88 + i * 39;
            int color = switch (story.difficulty()) {
                case EASY -> 0xFF83D58B;
                case MEDIUM -> 0xFFFFD166;
                case HARD -> 0xFFFF7777;
                case VERY_HARD -> 0xFFCE66FF;
            };
            graphics.drawString(font, story.title() + " — " + difficultyName(story.difficulty()),
                panelX, y, color, false);
            graphics.drawString(font, story.description(), panelX, y + 14, 0xFFCCCCCC, false);
            graphics.drawString(font, "Статус: " + stateName(state), panelX, y + 29,
                0xFFAAAAAA, false);
        }

        int listY = top + 290;
        graphics.drawString(font, "Найдено отметок: " + markers.size(), panelX, listY, 0xFFFFD56A, false);
        for (int i = 0; i < markers.size() && i < 3; i++) {
            AtlasDiscovery.Marker marker = markers.get(i);
            graphics.drawString(font, marker.name() + " (" + marker.x() + ", " + marker.z() + ")",
                panelX, listY + 13 + i * 11, 0xFFB8C7B8, false);
        }
        graphics.drawCenteredString(font, "Истории необязательны для прохождения этажей.",
            width / 2, top + 321, 0xFFBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawMapMarkers(GuiGraphics graphics, int x, int y, int w, int h) {
        if (markers.isEmpty()) return;
        int minX = markers.stream().mapToInt(AtlasDiscovery.Marker::x).min().orElse(0);
        int maxX = markers.stream().mapToInt(AtlasDiscovery.Marker::x).max().orElse(0);
        int minZ = markers.stream().mapToInt(AtlasDiscovery.Marker::z).min().orElse(0);
        int maxZ = markers.stream().mapToInt(AtlasDiscovery.Marker::z).max().orElse(0);
        for (AtlasDiscovery.Marker marker : markers) {
            double nx = maxX == minX ? 0.5D : (marker.x() - minX) / (double) (maxX - minX);
            double nz = maxZ == minZ ? 0.5D : (marker.z() - minZ) / (double) (maxZ - minZ);
            int px = x + 5 + (int) Math.round(nx * (w - 10));
            int pz = y + 5 + (int) Math.round(nz * (h - 10));
            int color = marker.kind().equals("MAIN_STORY") ? 0xFF9A2D25
                : marker.kind().equals("STORY_SITE") ? 0xFF285B9A : 0xFF59442B;
            graphics.fill(px - 3, pz - 3, px + 4, pz + 4, color);
        }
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
