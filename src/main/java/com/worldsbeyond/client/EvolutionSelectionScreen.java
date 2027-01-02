package com.worldsbeyond.client;

import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Native three-branch chooser shared by race and deity evolution trees. */
public final class EvolutionSelectionScreen extends Screen {
    private static final String[] RACE_NAMES = {"Мощь", "Стойкость", "Проворство"};
    private static final String[] RACE_DESC = {
        "Укрепляй атакующую силу. Повторный выбор этой ветви усиливает бонус урона.",
        "Развивай защиту. Повторный выбор повышает получаемую броню.",
        "Увеличивай подвижность. Повторный выбор повышает скорость передвижения."
    };
    private static final String[] DIVINE_NAMES = {"Владычество", "Покров", "Милость"};
    private static final String[] DIVINE_DESC = {
        "Усиливает прямой урон божественной способности.",
        "Продлевает длительность божественной способности.",
        "Увеличивает радиус действия божественной способности."
    };

    private final boolean divine;
    private final int phase;
    private final String previousPath;
    private final String subject;

    private EvolutionSelectionScreen(boolean divine, int phase, String previousPath, String subject) {
        super(Component.literal(divine ? "Божественная эволюция" : "Расовая эволюция"));
        this.divine = divine;
        this.phase = Math.max(1, Math.min(4, phase));
        this.previousPath = previousPath == null ? "" : previousPath;
        this.subject = subject == null ? "" : subject;
    }

    public static void open(boolean divine, int phase, String previousPath, String subject) {
        Minecraft.getInstance().setScreen(
            new EvolutionSelectionScreen(divine, phase, previousPath, subject));
    }

    @Override
    protected void init() {
        clearWidgets();
        int panelWidth = Math.min(430, width - 24);
        int left = (width - panelWidth) / 2;
        int buttonWidth = panelWidth - 36;
        int buttonHeight = 42;
        int gap = 9;
        int totalHeight = buttonHeight * 3 + gap * 2;
        int top = Math.max(86, (height - totalHeight) / 2);

        for (int branch = 1; branch <= 3; branch++) {
            final int choice = branch;
            String name = (divine ? DIVINE_NAMES : RACE_NAMES)[branch - 1];
            String detail = (divine ? DIVINE_DESC : RACE_DESC)[branch - 1];
            addRenderableWidget(Button.builder(Component.literal(choice + ". " + name), b -> {
                String path = previousPath + choice;
                WorldsBeyondNetwork.submitEvolutionChoice(divine, phase, path);
                Minecraft.getInstance().setScreen(null);
            }).bounds(left + 18, top + (branch - 1) * (buttonHeight + gap),
                buttonWidth, buttonHeight)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(detail)))
                .build());
        }

        addRenderableWidget(Button.builder(Component.literal("Выбрать позже"), b ->
            Minecraft.getInstance().setScreen(null))
            .bounds((width - 130) / 2, height - 34, 130, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, width, height, 0xFF090E18, 0xFF1B2034);
        int panelWidth = Math.min(470, width - 16);
        int left = (width - panelWidth) / 2;
        graphics.fill(left, 18, left + panelWidth, height - 12, 0xCC101927);
        graphics.fill(left, 18, left + panelWidth, 20, divine ? 0xFFD3B16E : 0xFF83B995);
        graphics.drawCenteredString(font, divine ? "ПУТЬ ПОКРОВИТЕЛЯ" : "ПУТЬ НАСЛЕДИЯ",
            width / 2, 31, divine ? 0xFFE7C985 : 0xFFB5E4C4);
        String heading = divine && !subject.isBlank() ? subject
            : "Этап " + phase + " из 4";
        graphics.drawCenteredString(font, heading + "  •  этаж " + (phase * 15),
            width / 2, 48, 0xFFD4DCE8);
        graphics.drawCenteredString(font, "Предыдущая ветвь: " + (previousPath.isBlank() ? "начало пути" : previousPath),
            width / 2, 62, 0xFFAEBBCD);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
