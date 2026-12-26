package com.worldsbeyond.client;

import com.worldsbeyond.core.AdditionalStoryCatalog;
import com.worldsbeyond.core.AdditionalStoryProgress;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Journal tab showing the current floor's side stories and their persistent states. */
public final class StoryJournalScreen extends Screen {
    private final int floor;
    private final List<AdditionalStoryCatalog.Story> stories;
    private final List<AdditionalStoryProgress.State> states;

    private StoryJournalScreen(int floor, List<AdditionalStoryCatalog.Story> stories,
                               List<AdditionalStoryProgress.State> states) {
        super(Component.literal("Журнал историй"));
        this.floor = floor;
        this.stories = List.copyOf(stories);
        this.states = List.copyOf(states);
    }

    public static void open(int floor, List<AdditionalStoryCatalog.Story> stories,
                            List<AdditionalStoryProgress.State> states) {
        Minecraft.getInstance().setScreen(new StoryJournalScreen(floor, stories, states));
    }

    @Override
    public void onClose() {
        AtlasSession.returnToAtlas();
    }

    @Override
    protected void init() {
        int left = width / 2 - 180;
        int top = height / 2 - 170;
        addRenderableWidget(Button.builder(Component.literal("← Атлас"),
            button -> AtlasSession.returnToAtlas())
            .bounds(left + 8, top + 8, 72, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Бож. путь"),
            button -> DivineClientScreens.openSelection())
            .bounds(left + 84, top + 8, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Книги"),
            button -> TalentBookScreen.open())
            .bounds(left + 164, top + 8, 58, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Инвентарь"),
            button -> {
                if (minecraft != null && minecraft.player != null)
                    minecraft.setScreen(new ExplorerInventoryScreen(minecraft.player));
            }).bounds(left + 226, top + 8, 86, 20).build());

        for (int i = 0; i < stories.size(); i++) {
            final int index = i;
            AdditionalStoryProgress.State state = stateAt(i);
            if (state == AdditionalStoryProgress.State.NOT_STARTED) {
                addRenderableWidget(Button.builder(Component.literal("Начать"),
                    button -> WorldsBeyondNetwork.startAdditionalStory(stories.get(index).id()))
                    .bounds(left + 270, top + 70 + i * 58, 68, 20).build());
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = width / 2 - 180;
        int top = height / 2 - 170;
        graphics.fill(left, top, left + 360, top + 340, 0xF01B211F);
        graphics.fill(left + 2, top + 2, left + 358, top + 31, 0xFF344C3A);
        graphics.drawCenteredString(font, "Журнал историй • Этаж " + floor, width / 2, top + 11, 0xFFFFFFFF);

        if (stories.isEmpty()) {
            graphics.drawCenteredString(font, "На этом этаже пока нет дополнительных историй.",
                width / 2, top + 112, 0xFFE7D8A5);
        }
        for (int i = 0; i < stories.size(); i++) {
            AdditionalStoryCatalog.Story story = stories.get(i);
            AdditionalStoryProgress.State state = stateAt(i);
            int y = top + 42 + i * 58;
            int color = switch (story.difficulty()) {
                case EASY -> 0xFF83D58B;
                case MEDIUM -> 0xFFFFD166;
                case HARD -> 0xFFFF7777;
                case VERY_HARD -> 0xFFCE66FF;
            };
            graphics.fill(left + 8, y, left + 352, y + 52, 0x884A4436);
            graphics.drawString(font, font.plainSubstrByWidth(story.title(), 230),
                left + 16, y + 5, color, false);
            graphics.drawString(font, font.plainSubstrByWidth(story.description(), 238),
                left + 16, y + 18, 0xFFE0D8C8, false);
            graphics.drawString(font, font.plainSubstrByWidth("Цель: " + story.objective(), 238),
                left + 16, y + 30, 0xFFB8C7B8, false);
            graphics.drawString(font, font.plainSubstrByWidth("Награда: " + story.reward(), 238),
                left + 16, y + 41, 0xFFFFDFA0, false);
            graphics.drawString(font, stateName(state), left + 270, y + 34, color, false);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private AdditionalStoryProgress.State stateAt(int index) {
        return index >= 0 && index < states.size()
            ? states.get(index) : AdditionalStoryProgress.State.NOT_STARTED;
    }

    private static String stateName(AdditionalStoryProgress.State state) {
        return switch (state) {
            case NOT_STARTED -> "Не начата";
            case ACTIVE -> "В процессе";
            case COMPLETED -> "Завершена";
        };
    }

    @Override public boolean isPauseScreen() { return false; }
}
