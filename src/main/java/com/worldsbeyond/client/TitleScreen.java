package com.worldsbeyond.client;

import com.worldsbeyond.core.TitleCatalog;
import com.worldsbeyond.core.WorldsBeyondNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Parchment title cabinet opened through the atlas' purple ribbon. */
public final class TitleScreen extends Screen {
    private static final int VISIBLE_ROWS = 13;
    private static final int ROW_HEIGHT = 17;
    private final List<TitleCatalog.Title> titles = TitleCatalog.all();
    private int selectedIndex;
    private int firstVisible;

    private TitleScreen() {
        super(Component.literal("Титулы странника"));
    }

    public static void open() {
        AtlasSession.openSection(new TitleScreen());
        WorldsBeyondNetwork.requestTitles();
    }

    @Override
    protected void init() {
        int left = width / 2 - 245;
        int top = height / 2 - 165;
        addRenderableWidget(Button.builder(Component.literal("← Атлас"),
            button -> AtlasSession.returnToAtlas())
            .bounds(left + 10, top + 8, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Надеть"),
            button -> selectedTitle().ifPresent(title ->
                WorldsBeyondNetwork.setActiveTitle(title.id())))
            .bounds(left + 274, top + 294, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Снять"),
            button -> WorldsBeyondNetwork.setActiveTitle(""))
            .bounds(left + 356, top + 294, 66, 20).build());
        addRenderableWidget(Button.builder(Component.literal("‹"),
            button -> scrollList(-1))
            .bounds(left + 190, top + 294, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("›"),
            button -> scrollList(1))
            .bounds(left + 218, top + 294, 24, 20).build());
    }

    private java.util.Optional<TitleCatalog.Title> selectedTitle() {
        return selectedIndex >= 0 && selectedIndex < titles.size()
            ? java.util.Optional.of(titles.get(selectedIndex)) : java.util.Optional.empty();
    }

    private void scrollList(int delta) {
        int maxFirst = Math.max(0, titles.size() - VISIBLE_ROWS);
        firstVisible = Math.max(0, Math.min(maxFirst, firstVisible + delta));
        selectedIndex = Math.max(firstVisible, Math.min(titles.size() - 1,
            selectedIndex < firstVisible ? firstVisible : selectedIndex));
    }

    @Override
    public void onClose() {
        AtlasSession.returnToAtlas();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button == 0) {
            int left = width / 2 - 245;
            int top = height / 2 - 165;
            int listX = left + 12;
            int listY = top + 49;
            int listW = 220;
            int listH = VISIBLE_ROWS * ROW_HEIGHT;
            if (mouseX >= listX && mouseX < listX + listW
                && mouseY >= listY && mouseY < listY + listH) {
                int row = (int) ((mouseY - listY) / ROW_HEIGHT);
                int index = firstVisible + row;
                if (index >= 0 && index < titles.size()) selectedIndex = index;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollDelta) {
        int left = width / 2 - 245;
        int top = height / 2 - 165;
        if (mouseX >= left + 12 && mouseX < left + 232
            && mouseY >= top + 49 && mouseY < top + 49 + VISIBLE_ROWS * ROW_HEIGHT) {
            if (scrollDelta != 0.0D) scrollList(scrollDelta > 0.0D ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollDelta);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = width / 2 - 245;
        int top = height / 2 - 165;

        graphics.fill(left, top, left + 490, top + 330, 0xFF49301E);
        graphics.fill(left + 3, top + 3, left + 487, top + 327, 0xFFD4B783);
        graphics.fill(left + 7, top + 7, left + 483, top + 323, 0xFFEADAB9);
        graphics.fill(left + 14, top + 37, left + 234, top + 284, 0xFFBFA477);
        graphics.fill(left + 240, top + 37, left + 476, top + 284, 0xFFD9C69E);
        graphics.fill(left + 237, top + 37, left + 240, top + 284, 0xFF77502E);
        graphics.drawCenteredString(font, "ЗАЛ ТИТУЛОВ", left + 245, top + 14, 0xFF49301E);
        graphics.drawString(font, "ТВОИ ЗНАКИ ПУТИ", left + 20, top + 39, 0xFF654527, false);
        graphics.drawString(font, "СВЕДЕНИЯ О ТИТУЛЕ", left + 250, top + 39, 0xFF654527, false);

        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = firstVisible + row;
            if (index >= titles.size()) break;
            TitleCatalog.Title title = titles.get(index);
            int y = top + 49 + row * ROW_HEIGHT;
            boolean unlocked = TitleClientState.isUnlocked(title.id());
            boolean active = TitleClientState.isActive(title.id());
            boolean selected = index == selectedIndex;
            if (selected) graphics.fill(left + 15, y, left + 231, y + 16, 0x886E4A2C);
            if (active) graphics.fill(left + 17, y + 1, left + 20, y + 15, 0xFFDBAC46);
            String prefix = unlocked ? (active ? "◆ " : "◇ ") : "· ";
            int color = unlocked ? title.rarity().color() : 0xFF837B6C;
            graphics.drawString(font, prefix + font.plainSubstrByWidth(title.name(), 192),
                left + 23, y + 4, color, false);
        }

        TitleCatalog.Title selected = selectedTitle().orElse(titles.get(0));
        boolean unlocked = TitleClientState.isUnlocked(selected.id());
        boolean active = TitleClientState.isActive(selected.id());
        graphics.drawString(font, selected.name(), left + 252, top + 53,
            selected.rarity().color(), false);
        graphics.drawString(font, selected.rarity().displayName(), left + 252, top + 67,
            selected.rarity().color(), false);
        graphics.drawString(font, "Состояние: " + (active ? "Надет" : unlocked ? "Открыт" : "Не открыт"),
            left + 252, top + 83, 0xFF49301E, false);
        drawWrapped(graphics, selected.description(), left + 252, top + 101, 214, 10, 0xFF49301E);

        graphics.drawString(font, "УСЛОВИЕ", left + 252, top + 149, 0xFF76502D, false);
        drawWrapped(graphics, selected.requirement(), left + 252, top + 162, 214, 10, 0xFF49301E);

        graphics.drawString(font, "ПАССИВНЫЙ БОНУС", left + 252, top + 204, 0xFF76502D, false);
        graphics.drawString(font, selected.bonus().displayName(), left + 252, top + 217,
            selected.rarity().color(), false);
        drawWrapped(graphics, selected.bonus().description(), left + 252, top + 230,
            214, 10, 0xFF49301E);
        if (!unlocked) {
            graphics.drawString(font, "Сначала выполни условие.", left + 252, top + 270,
                0xFF76502D, false);
        } else if (active) {
            graphics.drawString(font, "Титул надет и усиливает тебя.", left + 252, top + 270,
                0xFF76502D, false);
        } else {
            graphics.drawString(font, "Надень титул, чтобы получить бонус.", left + 252, top + 270,
                0xFF76502D, false);
        }

        graphics.drawString(font, "Открыто: " + TitleClientState.unlockedIds().size()
            + "/" + titles.size(), left + 18, top + 299, 0xFF49301E, false);
        graphics.drawString(font, "Выбери запись, чтобы посмотреть условие.",
            left + 18, top + 311, 0xFF654527, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawWrapped(GuiGraphics graphics, String text, int x, int y,
                             int maxWidth, int lineHeight, int color) {
        StringBuilder line = new StringBuilder();
        int lineY = y;
        for (String word : text.split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (font.width(candidate) > maxWidth && !line.isEmpty()) {
                graphics.drawString(font, line.toString(), x, lineY, color, false);
                line.setLength(0);
                lineY += lineHeight;
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        if (!line.isEmpty()) graphics.drawString(font, line.toString(), x, lineY, color, false);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
