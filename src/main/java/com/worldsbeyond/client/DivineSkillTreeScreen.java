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

        for (int i = 0; i < SKILLS.size(); i++) {
            Skill skill = SKILLS.get(i);
            int y = top + 45 + i * 25;
            addRenderableWidget(Button.builder(Component.literal("Открыть"),
                button -> {
                    if (minecraft != null && minecraft.player != null
                        && minecraft.player.connection != null) {
                        minecraft.player.connection.sendCommand("worldsbeyond skills unlock " + skill.id());
                    }
                }).bounds(left + 410, y, 76, 19).build());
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

        for (int i = 0; i < SKILLS.size(); i++) {
            Skill skill = SKILLS.get(i);
            int y = top + 45 + i * 25;
            graphics.fill(left + 10, y, left + PAGE_W - 10, y + 22, 0x887B6547);
            graphics.fill(left + 10, y, left + 14, y + 22, skill.color());
            graphics.fill(left + 18, y + 4, left + 34, y + 18, skill.color());
            graphics.drawCenteredString(font, "✦", left + 26, y + 7, 0xFF241B16);
            graphics.drawString(font, font.plainSubstrByWidth(skill.name(), 174),
                left + 40, y + 2, 0xFF302317, false);
            graphics.drawString(font, font.plainSubstrByWidth(skill.branch() + " • " + skill.detail(), 300),
                left + 40, y + 12, 0xFF55432F, false);
            String req = "Цена " + skill.cost() + " • Путь " + skill.level()
                + (skill.prerequisite().isBlank() ? "" : " • Нужно: " + skill.prerequisite());
            graphics.drawString(font, font.plainSubstrByWidth(req, 290),
                left + 235, y + 5, 0xFF665239, false);
            if (mouseX >= left + 10 && mouseX <= left + PAGE_W - 10
                && mouseY >= y && mouseY <= y + 22) {
                graphics.renderTooltip(font, List.of(Component.literal(skill.name()),
                    Component.literal(skill.detail()),
                    Component.literal("Ветка: " + skill.branch()),
                    Component.literal("Требуется: " + (skill.prerequisite().isBlank() ? "нет" : skill.prerequisite())),
                    Component.literal("Цена: " + skill.cost() + " оч. • Уровень пути: " + skill.level())),
                    mouseX, mouseY);
            }
        }
        graphics.drawString(font, "Выбранный бог определяет особую способность в последнем узле.",
            left + 12, top + PAGE_H - 49, 0xFF49371F, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
