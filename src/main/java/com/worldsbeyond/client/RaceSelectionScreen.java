package com.worldsbeyond.client;

import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Native, server-validated selection of one permanent character race. */
public final class RaceSelectionScreen extends Screen {
    private record RaceOption(String id, String name, String trait, String description, int accent) {}

    private static final List<RaceOption> RACES = List.of(
        new RaceOption("human", "Человек", "Адаптивность", "Универсальная удача и гибкость.", 0xD6B77B),
        new RaceOption("elf", "Эльф", "Лесная связь", "Ускорение и преимущество в лесных биомах.", 0x78B887),
        new RaceOption("dwarf", "Дварф", "Глубинная кузня", "Улучшенная добыча в глубине и темноте.", 0xB58B61),
        new RaceOption("orc", "Орк", "Боевая ярость", "Усиливается в бою при низком здоровье.", 0xA7A65A),
        new RaceOption("beastfolk", "Зверолюд", "Звериный инстинкт", "Скорость и усиленный прыжок.", 0xC58B58),
        new RaceOption("dragonborn", "Драконорождённый", "Драконья кровь", "Врождённая защита от огня.", 0xD06C4F),
        new RaceOption("fairy", "Фея", "Крылья феи", "Мягкое падение и повышенная подвижность.", 0xC18BC9),
        new RaceOption("undead", "Нежить", "Неведомая смерть", "Стойкость и восстановление во тьме.", 0x89949A),
        new RaceOption("construct", "Конструкт", "Живой механизм", "Повышенная стойкость и эффективность добычи.", 0x8B9FA8),
        new RaceOption("sea_folk", "Морской народ", "Морское дыхание", "Дыхание и свобода движения под водой.", 0x63B6C5),
        new RaceOption("winged", "Крылатый", "Небесное рождение", "Мягкое падение и усиленный прыжок.", 0xA7C6E5),
        new RaceOption("giant_descendant", "Потомок великанов", "Кровь великанов", "Стойкость и мощный прыжок.", 0xC28D69),
        new RaceOption("shadowborn", "Рождённый тенью", "Шаг тени", "Ночное зрение и скорость в темноте.", 0x8B79BA),
        new RaceOption("demonborn", "Демонорождённый", "Адское сердце", "Огнестойкость и сила в Незере.", 0xC35F58)
    );

    private final Set<String> allowedRaceIds;
    private String selectedRaceId;

    public RaceSelectionScreen(List<String> allowedRaceIds) {
        super(Component.literal("Выбор расы"));
        this.allowedRaceIds = allowedRaceIds == null || allowedRaceIds.isEmpty()
            ? RACES.stream().map(RaceOption::id).collect(Collectors.toUnmodifiableSet())
            : Set.copyOf(allowedRaceIds);
        this.selectedRaceId = RACES.stream().filter(r -> this.allowedRaceIds.contains(r.id()))
            .map(RaceOption::id).findFirst().orElse("human");
    }

    @Override
    protected void init() {
        clearWidgets();
        List<RaceOption> available = RACES.stream()
            .filter(race -> allowedRaceIds.contains(race.id())).toList();
        int columns = 2;
        int buttonWidth = Math.min(232, Math.max(130, (width - 54) / columns));
        int gapX = 8;
        int totalWidth = buttonWidth * columns + gapX;
        int left = (width - totalWidth) / 2;
        int top = Math.max(72, (height - 258) / 2 + 20);
        int rowStep = 27;
        int buttonHeight = 24;

        for (int i = 0; i < available.size(); i++) {
            RaceOption race = available.get(i);
            int column = i / 7;
            int row = i % 7;
            int x = left + column * (buttonWidth + gapX);
            int y = top + row * rowStep;
            boolean selected = race.id().equals(selectedRaceId);
            String label = (selected ? "◆ " : "◇ ") + race.name() + "  ·  " + race.trait();
            Button button = Button.builder(Component.literal(label), b -> {
                selectedRaceId = race.id();
                init();
            }).bounds(x, y, buttonWidth, buttonHeight)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                    Component.literal(race.description())))
                .build();
            addRenderableWidget(button);
        }

        int confirmWidth = Math.min(240, width - 32);
        addRenderableWidget(Button.builder(Component.literal("Подтвердить расу"), b -> {
            WorldsBeyondNetwork.submitRaceChoice(selectedRaceId);
            Minecraft.getInstance().setScreen(null);
        }).bounds((width - confirmWidth) / 2, height - 34, confirmWidth, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, width, height, 0xFF090E18, 0xFF182333);
        int panelWidth = Math.min(520, width - 20);
        int panelLeft = (width - panelWidth) / 2;
        graphics.fill(panelLeft, 18, panelLeft + panelWidth, height - 12, 0xCC101927);
        graphics.fill(panelLeft, 18, panelLeft + panelWidth, 20, 0xFFD4B06C);
        graphics.drawCenteredString(font, "ПРОБУЖДЕНИЕ НАСЛЕДИЯ", width / 2, 31, 0xFFE7C985);
        graphics.drawCenteredString(font, "Выбери расу — решение закрепится за персонажем навсегда",
            width / 2, 47, 0xFFD4DCE8);

        RaceOption selected = RACES.stream().filter(r -> r.id().equals(selectedRaceId))
            .findFirst().orElse(RACES.get(0));
        graphics.drawCenteredString(font, selected.trait() + "  —  " + selected.description(),
            width / 2, Math.max(59, height - 58), selected.accent());

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }
}
