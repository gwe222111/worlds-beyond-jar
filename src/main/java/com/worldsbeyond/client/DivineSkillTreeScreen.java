package com.worldsbeyond.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Atlas chapter for the server-authoritative Divine Path skill tree. */
public final class DivineSkillTreeScreen extends Screen {
    private record Skill(String id, String name, String branch, String detail,
                         int cost, int level, String prerequisite, int x, int y, int color) {}

    // Keep this presentation in sync with DivineSkillTree.BASE_NODES on the server.
    private static final List<Skill> SKILLS = List.of(
        new Skill("combat_edge", "Клинок покровителя", "БОЙ", "Урон в бою Epic Fight +8%", 1, 2, "", 0, 0, 0xFFB65B45),
        new Skill("combat_flow", "Поток битвы", "БОЙ", "Урон в бою Epic Fight ещё +7%", 1, 7, "combat_edge", 1, 0, 0xFFB65B45),
        new Skill("divine_guard", "Божественный заслон", "ЗАЩИТА", "Получаемый урон −8%", 1, 2, "", 0, 1, 0xFF648C9A),
        new Skill("unyielding_soul", "Несгибаемая душа", "ЗАЩИТА", "Получаемый урон ещё −7%", 2, 8, "divine_guard", 1, 1, 0xFF648C9A),
        new Skill("swift_step", "Шаг избранного", "ПУТЬ", "Периодическое ускорение", 1, 3, "", 0, 2, 0xFF70A66D),
        new Skill("wind_dancer", "Танец ветра", "ПУТЬ", "Усиление скорости и прыжка", 2, 9, "swift_step", 1, 2, 0xFF70A66D),
        new Skill("arcane_resonance", "Магический резонанс", "ARS NOUVEAU", "Синергия с Ars Nouveau", 1, 2, "", 0, 3, 0xFF9875C2),
        new Skill("arcane_mastery", "Мастерство глифов", "ARS NOUVEAU", "Усиленный магический резонанс", 2, 9, "arcane_resonance", 1, 3, 0xFF9875C2),
        new Skill("vital_spark", "Искра жизни", "ВОССТАНОВЛЕНИЕ", "Периодическое восстановление", 1, 4, "", 0, 4, 0xFFB18A42),
        new Skill("patron_awakening", "Пробуждение покровителя", "БОЖЕСТВЕННОЕ", "Открывает активную способность выбранного бога", 10, 2, "combat_edge", 2, 0, 0xFFFFD36A),
        new Skill("divine_resonance", "Резонанс божества", "БОЖЕСТВЕННОЕ", "Увеличивает длительность и радиус умения", 2, 5, "patron_awakening", 2, 1, 0xFFFFD36A),
        new Skill("divine_mastery", "Мастерство божества", "БОЖЕСТВЕННОЕ", "Усиливает эффекты способности", 3, 12, "divine_resonance", 2, 2, 0xFFFFD36A),
        new Skill("divine_transcendence", "Божественное превосходство", "БОЖЕСТВЕННОЕ", "Сокращает перезарядку способности", 4, 24, "divine_mastery", 2, 3, 0xFFFFD36A),
        new Skill("divine_avatar", "Аватар покровителя", "БОЖЕСТВЕННОЕ", "Максимальное усиление и исцеление при активации", 6, 36, "divine_transcendence", 2, 4, 0xFFFFD36A)
    );

    private static final int PAGE_W = 520;
    private static final int PAGE_H = 350;
    private static final int[] COLUMN_X = {86, 250, 414};
    private static final int FIRST_NODE_Y = 88;
    private static final int ROW_GAP = 49;

    public DivineSkillTreeScreen() {
        super(Component.literal("Древо навыков покровителя"));
    }

    public static void open() {
        AtlasSession.openSection(new DivineSkillTreeScreen());
    }

    @Override
    public void onClose() {
        AtlasSession.returnToAtlas();
    }

    @Override
    protected void init() {
        int left = width / 2 - PAGE_W / 2;
        int top = height / 2 - PAGE_H / 2;
        addRenderableWidget(Button.builder(Component.literal("← Атлас"),
            button -> AtlasSession.returnToAtlas())
            .bounds(left + 10, top + PAGE_H - 28, 76, 20).build());

        for (Skill skill : SKILLS) {
            int nodeX = left + COLUMN_X[skill.x()];
            int nodeY = top + FIRST_NODE_Y + skill.y() * ROW_GAP;
            addRenderableWidget(Button.builder(Component.literal("✦"),
                button -> requestUnlock(skill.id()))
                .bounds(nodeX - 13, nodeY - 11, 26, 22).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Активировать способность"),
            button -> sendCommand("worldsbeyond skills invoke"))
            .bounds(left + 333, top + PAGE_H - 28, 174, 20).build());
    }

    private void requestUnlock(String id) {
        sendCommand("worldsbeyond skills unlock " + id);
    }

    private void sendCommand(String command) {
        if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.sendCommand(command);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = width / 2 - PAGE_W / 2;
        int top = height / 2 - PAGE_H / 2;
        graphics.fill(left, top, left + PAGE_W, top + PAGE_H, 0xF0D8C49B);
        graphics.fill(left + 3, top + 3, left + PAGE_W - 3, top + 30, 0xFF49331F);
        graphics.drawCenteredString(font, "ДРЕВО БОЖЕСТВЕННОГО ПУТИ",
            width / 2, top + 11, 0xFFFFE7B0);
        graphics.drawString(font, "Выбери узел: сервер проверит уровень, очки и предыдущие открытия.",
            left + 12, top + 37, 0xFF49371F, false);

        drawBranchHeader(graphics, left + COLUMN_X[0], top + 59, "БОЕВЫЕ ВЕТВИ", 0xFF7F3E31);
        drawBranchHeader(graphics, left + COLUMN_X[1], top + 59, "ПУТЬ И МАГИЯ", 0xFF426B4D);
        drawBranchHeader(graphics, left + COLUMN_X[2], top + 59, "СИЛА БОЖЕСТВА", 0xFF8A6929);

        for (Skill skill : SKILLS) {
            if (skill.prerequisite().isBlank()) continue;
            Skill parent = SKILLS.stream()
                .filter(candidate -> candidate.id().equals(skill.prerequisite()))
                .findFirst().orElse(null);
            if (parent != null) {
                int x1 = left + COLUMN_X[parent.x()];
                int y1 = top + FIRST_NODE_Y + parent.y() * ROW_GAP;
                int x2 = left + COLUMN_X[skill.x()];
                int y2 = top + FIRST_NODE_Y + skill.y() * ROW_GAP;
                drawConnection(graphics, x1, y1, x2, y2, 0xFF8A704C);
            }
        }

        for (Skill skill : SKILLS) {
            int nodeX = left + COLUMN_X[skill.x()];
            int nodeY = top + FIRST_NODE_Y + skill.y() * ROW_GAP;
            boolean hovered = mouseX >= nodeX - 18 && mouseX <= nodeX + 18
                && mouseY >= nodeY - 15 && mouseY <= nodeY + 15;
            int edge = hovered ? 0xFFFFE8A6 : 0xFF59432B;
            graphics.fill(nodeX - 19, nodeY - 15, nodeX + 19, nodeY + 16, edge);
            graphics.fill(nodeX - 17, nodeY - 13, nodeX + 17, nodeY + 14, skill.color());
            graphics.drawCenteredString(font, "✦", nodeX, nodeY - 4, 0xFFFFF2D2);
            String label = font.plainSubstrByWidth(skill.name(), 112);
            graphics.drawCenteredString(font, label, nodeX, nodeY + 17, 0xFF302317);
            graphics.drawCenteredString(font, skill.branch(), nodeX, nodeY + 27, 0xFF665239);
            if (hovered) {
                graphics.renderTooltip(font, List.of(
                    Component.literal(skill.name()),
                    Component.literal(skill.detail()),
                    Component.literal("Цена: " + skill.cost() + " очков"),
                    Component.literal("Уровень пути: " + skill.level()),
                    Component.literal("Предыдущий узел: "
                        + (skill.prerequisite().isBlank() ? "не требуется" : skill.prerequisite())),
                    Component.literal("Нажми ✦, чтобы запросить открытие")
                ), mouseX, mouseY);
            }
        }

        graphics.drawString(font, "14 узлов • 6 направлений • Прогресс и проверки хранятся на сервере",
            left + 12, top + PAGE_H - 48, 0xFF49371F, false);
        graphics.drawString(font, "Открытие узлов не сбрасывает выбранного бога и прогресс.",
            left + 12, top + PAGE_H - 37, 0xFF49371F, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawBranchHeader(GuiGraphics graphics, int centerX, int y, String label, int color) {
        graphics.drawCenteredString(font, label, centerX, y, color);
    }

    private static void drawConnection(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int step = 0; step <= steps; step++) {
            double progress = steps == 0 ? 0.0D : (double) step / steps;
            int x = (int) Math.round(x1 + (x2 - x1) * progress);
            int y = (int) Math.round(y1 + (y2 - y1) * progress);
            graphics.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
