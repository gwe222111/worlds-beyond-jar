package com.worldsbeyond.client;

import com.worldsbeyond.core.AdditionalStoryCatalog;
import com.worldsbeyond.core.AdditionalStoryProgress;
import com.worldsbeyond.core.AtlasDiscovery;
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
        this.floor = floor;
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
        int left = width / 2 - 180;
        int top = height / 2 - 145;
        addRenderableWidget(Button.builder(Component.literal("Книги"),
            button -> TalentBookScreen.open())
            .bounds(left + 280, top + 7, 70, 18).build());
        for (int i = 0; i < stories.size() && i < 3; i++) {
            AdditionalStoryCatalog.Story story = stories.get(i);
            AdditionalStoryProgress.State state = storyStates.get(i);
            String label = state == AdditionalStoryProgress.State.COMPLETED ? "Завершена"
                : state == AdditionalStoryProgress.State.ACTIVE ? "Продолжить" : "Начать";
            addRenderableWidget(Button.builder(Component.literal(label),
                button -> WorldsBeyondNetwork.startAdditionalStory(story.id()))
                .bounds(left + 274, top + 157 + i * 42, 78, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = width / 2 - 180;
        int top = height / 2 - 145;
        graphics.fill(left, top, left + 360, top + 290, 0xE8202924);
        graphics.fill(left + 4, top + 4, left + 356, top + 30, 0xFF344C3A);
        graphics.drawCenteredString(font, title, width / 2, top + 13, 0xFFFFFF);

        graphics.drawString(font, "Этаж " + floor + "/100", left + 12, top + 39, 0xFFFFD56A, false);
        if (patronName.isBlank()) {
            graphics.drawString(font, "Покровитель не выбран", left + 105, top + 39, 0xFFDDDDDD, false);
        } else {
            graphics.drawString(font, "Покровитель: " + patronName + "  •  Благосклонность: " + favor
                + "  •  Очки: " + points, left + 105, top + 39, 0xFFB8C7B8, false);
        }

        graphics.drawString(font, "Дополнительные истории этого этажа", left + 12, top + 63, 0xFFE7D8A5, false);
        for (int i = 0; i < stories.size() && i < 3; i++) {
            AdditionalStoryCatalog.Story story = stories.get(i);
            AdditionalStoryProgress.State state = storyStates.get(i);
            int y = top + 83 + i * 42;
            int color = switch (story.difficulty()) {
                case EASY -> 0xFF83D58B;
                case MEDIUM -> 0xFFFFD166;
                case HARD -> 0xFFFF7777;
            };
            graphics.drawString(font, story.title() + " — " + difficultyName(story.difficulty()),
                left + 12, y, color, false);
            graphics.drawString(font, story.description(), left + 12, y + 13, 0xFFCCCCCC, false);
            graphics.drawString(font, "Статус: " + stateName(state), left + 12, y + 26, 0xFFAAAAAA, false);
        }

        AtlasDiscovery.Marker mainStory = markers.stream()
            .filter(marker -> marker.floor() == floor && marker.kind().equals("MAIN_STORY"))
            .findFirst().orElse(null);
        if (mainStory == null) {
            graphics.drawString(font, "Основной сюжет: место начала ещё не найдено.",
                left + 12, top + 210, 0xFFFFD56A, false);
        } else {
            graphics.drawString(font, "Начало основной истории: " + mainStory.x() + ", "
                + mainStory.y() + ", " + mainStory.z(), left + 12, top + 210,
                0xFFFFD56A, false);
        }
        List<AtlasDiscovery.Marker> storySites = markers.stream()
            .filter(marker -> marker.floor() == floor && marker.kind().equals("STORY_SITE"))
            .limit(3).toList();
        if (storySites.isEmpty()) {
            graphics.drawString(font, "Дополнительные истории: места появятся после начала заданий.",
                left + 12, top + 224, 0xFFB8C7B8, false);
        } else {
            graphics.drawString(font, "Дополнительные сюжетные места:", left + 12, top + 222, 0xFFE7D8A5, false);
            for (int i = 0; i < storySites.size(); i++) {
                AtlasDiscovery.Marker marker = storySites.get(i);
                graphics.drawString(font, marker.name() + ": " + marker.x() + ", "
                    + marker.y() + ", " + marker.z(), left + 12, top + 233 + i * 9,
                    0xFFB8C7B8, false);
            }
        }
        graphics.drawCenteredString(font, "Истории необязательны для прохождения этажей.",
            width / 2, top + 263, 0xFFBBBBBB);
        graphics.drawCenteredString(font, "M — открыть атлас   •   Esc — закрыть",
            width / 2, top + 279, 0xFFBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static String difficultyName(AdditionalStoryCatalog.Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> "Лёгкая";
            case MEDIUM -> "Средняя";
            case HARD -> "Высокая";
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
    public boolean isPauseScreen() {
        return false;
    }
}
