package com.worldsbeyond.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Passive Skill Tree-inspired patron skill tree presented as an atlas chapter. */
public final class DivineSkillTreeScreen extends Screen {
    private record Skill(String id, String name, String branch, String detail,
                         int cost, int level, String prerequisite, int x, int y, int color) {}

    private static final List<Skill> SKILLS = List.of(
        new Skill("combat_edge", "Клинок покровителя", "БОЙ", "Урон Epic Fight +8%", 1, 2, "", 0, 0, 0xFFB65B45),
        new Skill("combat_flow", "Поток битвы", "БОЙ", "Ещё +7% урона", 1, 7, "combat_edge", 1, 1, 0xFFB65B45),
        new Skill("divine_guard", "Божественный заслон", "ЗАЩИТА", "Получаемый урон −8%", 1, 2, "", 0, 1, 0xFF648C9A),
        new Skill("unyielding_soul", "Несгибаемая душа", "ЗАЩИТА", "Ещё −7% получаемого урона", 2, 8, "divine_guard", 1, 2, 0xFF648C9A),
        new Skill("swift_step", "Шаг избранного", "ПУТЬ", "Периодическое ускорение", 1, 3, "", 0, 2, 0xFF70A66D),
        new Skill("wind_dancer", "Танец ветра", "ПУТЬ", "Усиление скорости и прыжка", 2, 9, "swift_step", 1, 3, 0xFF70A66D),
        new Skill("arcane_resonance", "Магический резонанс", "ARS NOUVEAU", "Щит после сотворения заклинания", 1, 2, "", 0, 3, 0xFF9875C2),
        new Skill("arcane_mastery", "Мастерство глифов", "ARS NOUVEAU", "Усиленный магический резонанс", 2, 9, "arcane_resonance", 1, 4, 0xFF9875C2),
        new Skill("vital_spark", "Искра жизни", "ВОССТАНОВЛЕНИЕ", "Периодическая регенерация", 1, 4, "", 0, 4, 0xFFB18A42),
        new Skill("patron_awakening", "Пробуждение покровителя", "БОЖЕСТВЕННОЕ", "Активная способность выбранного бога", 2, 10, "combat_edge", 2, 2, 0xFFFFD36A)
    );

    private static final int PAGE_W = 500;
    private static final int PAGE_H = 330;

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
            int nodeX = left + 78 + skill.x() * 164;
            int nodeY = top + 79 + skill.y() * 48;
            addRenderableWidget(Button.builder(Component.literal("✦"),
                button -> {
                    if (minecraft != null && minecraft.player != null
                        && minecraft.player.connection != null) {
                        minecraft.player.connection.sendCommand("worldsbeyond skills unlock " + skill.id());
                    }
                }).bounds(nodeX - 15, nodeY - 11, 30, 22).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Призвать способность"),
            button -> {
                if (minecraft != null && minecraft.player != null
                    && minecraft.player.connection != null) {
                    minecraft.player.connection.sendCommand("worldsbeyond skills invoke");
                }
            }).bounds(left + 315, top + PAGE_H - 28, 170, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = width / 2 - PAGE_W / 2;
        int top = height / 2 - PAGE_H / 2;
        graphics.fill(left, top, left + PAGE_W, top + PAGE_H, 0xF0D8C49B);
        graphics.fill(left + 3, top + 3, left + PAGE_W - 3, top + 29, 0xFF49331F);
        graphics.drawCenteredString(font, "ДРЕВО НАВЫКОВ ПОКРОВИТЕЛЯ",
            width / 2, top + 11, 0xFFFFE7B0);
        graphics.drawString(font, "Узлы открываются очками и связаны требованиями предыдущих узлов.",
            left + 12, top + 34, 0xFF49371F, false);

        // Draw prerequisite links first so every skill node sits visibly above its path.
        for (Skill skill : SKILLS) {
            if (skill.prerequisite().isBlank()) continue;
            Skill parent = SKILLS.stream()
                .filter(candidate -> candidate.id().equals(skill.prerequisite()))
                .findFirst().orElse(null);
            if (parent != null) {
                int x1 = left + 78 + parent.x() * 164;
                int y1 = top + 79 + parent.y() * 48;
                int x2 = left + 78 + skill.x() * 164;
                int y2 = top + 79 + skill.y() * 48;
                drawConnection(graphics, x1, y1, x2, y2, 0xFF8A704C);
            }
        }

        for (Skill skill : SKILLS) {
            int nodeX = left + 78 + skill.x() * 164;
            int nodeY = top + 79 + skill.y() * 48;
            graphics.fill(nodeX - 19, nodeY - 15, nodeX + 19, nodeY + 16, 0xAA59432B);
            graphics.fill(nodeX - 17, nodeY - 13, nodeX + 17, nodeY + 14, skill.color());
            graphics.drawCenteredString(font, skill.name(), nodeX, nodeY + 19,
                0xFF302317);
            graphics.drawCenteredString(font, skill.branch(), nodeX, nodeY + 29,
                0xFF665239);
            if (mouseX >= nodeX - 21 && mouseX <= nodeX + 21
                && mouseY >= nodeY - 16 && mouseY <= nodeY + 16) {
                graphics.renderTooltip(font, Component.literal(skill.name() + "\\n"
                    + skill.detail() + "\\nВетка: " + skill.branch()
                    + "\\nТребуется: " + (skill.prerequisite().isBlank() ? "нет" : skill.prerequisite())
                    + "\\nБазовая цена: " + skill.cost() + " оч. • Надбавка: +1 за каждые 10 уровней пути • Требуемый уровень: " + skill.level()),
                    mouseX, mouseY);
            }
        }
        graphics.drawString(font, "Выбранный бог определяет особую способность в последнем узле.",
            left + 12, top + PAGE_H - 49, 0xFF49371F, false);
        super.render(graphics, mouseX, mouseY, partialTick);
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
