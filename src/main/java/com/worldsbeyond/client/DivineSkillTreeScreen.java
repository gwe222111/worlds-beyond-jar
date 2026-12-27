package com.worldsbeyond.client;

import net.minecraft.client.gui.GuiGraphics;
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
    private static final int[] COLUMN_X = {88, 260, 432};
    private static final int FIRST_NODE_Y = 116;
    private static final int ROW_GAP = 40;
    private static final int[] GEM_OUTER = {10, 17, 23, 27, 30, 27, 23, 17, 10};
    private static final int[] GEM_INNER = {6, 12, 17, 21, 23, 21, 17, 12, 6};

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

    private void requestUnlock(String id) {
        sendCommand("worldsbeyond skills unlock " + id);
    }

    private void sendCommand(String command) {
        if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.sendCommand(command);
        }
    }

    private Skill skillAt(double mouseX, double mouseY) {
        int left = width / 2 - PAGE_W / 2;
        int top = height / 2 - PAGE_H / 2;
        for (Skill skill : SKILLS) {
            int nodeX = left + COLUMN_X[skill.x()];
            int nodeY = top + FIRST_NODE_Y + skill.y() * ROW_GAP;
            if (mouseX >= nodeX - 16 && mouseX <= nodeX + 16
                && mouseY >= nodeY - 13 && mouseY <= nodeY + 13) return skill;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int left = width / 2 - PAGE_W / 2;
            int top = height / 2 - PAGE_H / 2;
            int buttonY = top + PAGE_H - 27;
            if (inside(mouseX, mouseY, left + 12, buttonY, 104, 20)) {
                AtlasSession.returnToAtlas();
                return true;
            }
            if (inside(mouseX, mouseY, left + PAGE_W - 154, buttonY, 142, 20)) {
                sendCommand("worldsbeyond skills invoke");
                return true;
            }
            Skill selected = skillAt(mouseX, mouseY);
            if (selected != null) {
                requestUnlock(selected.id());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = width / 2 - PAGE_W / 2;
        int top = height / 2 - PAGE_H / 2;

        drawParchment(graphics, left, top);
        drawHeader(graphics, left, top);
        drawBranchPanels(graphics, left, top);
        drawConnections(graphics, left, top);

        Skill hoveredSkill = skillAt(mouseX, mouseY);
        for (Skill skill : SKILLS) {
            int nodeX = left + COLUMN_X[skill.x()];
            int nodeY = top + FIRST_NODE_Y + skill.y() * ROW_GAP;
            drawGemNode(graphics, skill, nodeX, nodeY, skill == hoveredSkill);
        }

        drawFooter(graphics, left, top, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (hoveredSkill != null) {
            graphics.renderTooltip(font, List.of(
                Component.literal(hoveredSkill.name()).getVisualOrderText(),
                Component.literal(hoveredSkill.detail()).getVisualOrderText(),
                Component.literal("Направление: " + hoveredSkill.branch()).getVisualOrderText(),
                Component.literal("Цена: " + hoveredSkill.cost() + " очков").getVisualOrderText(),
                Component.literal("Требуемый уровень пути: " + hoveredSkill.level()).getVisualOrderText(),
                Component.literal("Предыдущий узел: "
                    + (hoveredSkill.prerequisite().isBlank() ? "не требуется" : hoveredSkill.prerequisite()))
                    .getVisualOrderText(),
                Component.literal("ЛКМ — запросить открытие").getVisualOrderText()
            ), mouseX, mouseY);
        }
    }

    /** Layered leather, gilt edging and a lightly mottled paper surface. */
    private void drawParchment(GuiGraphics graphics, int left, int top) {
        graphics.fill(left - 5, top - 4, left + PAGE_W + 5, top + PAGE_H + 6, 0xAA100A06);
        graphics.fill(left - 3, top - 3, left + PAGE_W + 3, top + PAGE_H + 3, 0xFF342215);
        graphics.fill(left - 1, top - 1, left + PAGE_W + 1, top + PAGE_H + 1, 0xFFB78A4D);
        graphics.fill(left + 3, top + 3, left + PAGE_W - 3, top + PAGE_H - 3, 0xFFE7D6B2);
        graphics.fill(left + 6, top + 6, left + PAGE_W - 6, top + PAGE_H - 6, 0xFFEEDFBF);

        // A double engraved border with small corner studs.
        graphics.fill(left + 8, top + 8, left + PAGE_W - 8, top + 9, 0xFF8C693D);
        graphics.fill(left + 8, top + PAGE_H - 9, left + PAGE_W - 8, top + PAGE_H - 8, 0xFF8C693D);
        graphics.fill(left + 8, top + 8, left + 9, top + PAGE_H - 8, 0xFF8C693D);
        graphics.fill(left + PAGE_W - 9, top + 8, left + PAGE_W - 8, top + PAGE_H - 8, 0xFF8C693D);
        graphics.fill(left + 11, top + 11, left + PAGE_W - 11, top + 12, 0x66FFFFFF);
        graphics.fill(left + 11, top + PAGE_H - 12, left + PAGE_W - 11, top + PAGE_H - 11, 0x55805B32);

        // Fixed flecks give the paper a subtle handmade texture without external assets.
        for (int i = 0; i < 54; i++) {
            int x = left + 15 + (i * 73 + i * i * 11) % (PAGE_W - 30);
            int y = top + 15 + (i * 47 + i * i * 7) % (PAGE_H - 30);
            int color = (i % 3 == 0) ? 0x22815D34 : 0x18FFFFFF;
            graphics.fill(x, y, x + (i % 4 == 0 ? 3 : 1), y + 1, color);
        }

        // Tiny metal corner studs.
        int[] cornerX = {left + 13, left + PAGE_W - 16};
        int[] cornerY = {top + 13, top + PAGE_H - 16};
        for (int x : cornerX) for (int y : cornerY) {
            graphics.fill(x - 2, y - 2, x + 3, y + 3, 0xFF76502D);
            graphics.fill(x - 1, y - 1, x + 2, y + 2, 0xFFFFD98A);
            graphics.fill(x, y, x + 1, y + 1, 0xFFFFFFFF);
        }
    }

    private void drawHeader(GuiGraphics graphics, int left, int top) {
        graphics.fill(left + 13, top + 13, left + PAGE_W - 13, top + 42, 0xFF49311E);
        graphics.fill(left + 16, top + 16, left + PAGE_W - 16, top + 17, 0xFFB68A4E);
        graphics.fill(left + 16, top + 38, left + PAGE_W - 16, top + 39, 0xFFB68A4E);
        graphics.drawCenteredString(font, "✦  ДРЕВО БОЖЕСТВЕННОГО ПУТИ  ✦",
            width / 2, top + 22, 0xFFFFE6B0);
        graphics.drawCenteredString(font, "ХРОНИКИ ПОКРОВИТЕЛЕЙ  •  14 ЗНАКОВ СИЛЫ",
            width / 2, top + 48, 0xFF76502D);
        graphics.fill(left + 96, top + 61, left + PAGE_W - 96, top + 62, 0x997D5A34);
        graphics.fill(width / 2 - 3, top + 59, width / 2 + 3, top + 64, 0xFFD8B16A);
    }

    private void drawBranchPanels(GuiGraphics graphics, int left, int top) {
        drawBranchPanel(graphics, left + 15, top + 72, 146, 237,
            "ВОИНСКИЕ ИСКУССТВА", "КЛИНОК  •  ЗАЩИТА", 0xFF9B5948);
        drawBranchPanel(graphics, left + 187, top + 72, 146, 237,
            "ПУТЬ И МАСТЕРСТВО", "ДВИЖЕНИЕ  •  МАГИЯ", 0xFF648B65);
        drawBranchPanel(graphics, left + 359, top + 72, 146, 237,
            "БОЖЕСТВЕННЫЙ ДАР", "ПРОБУЖДЕНИЕ  •  РОСТ", 0xFFC09243);
    }

    private void drawBranchPanel(GuiGraphics graphics, int x, int y, int w, int h,
                                 String title, String subtitle, int accent) {
        graphics.fill(x, y, x + w, y + h, 0x33704E2C);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0x227F613C);
        graphics.fill(x + 5, y + 7, x + w - 5, y + 8, accent);
        graphics.drawCenteredString(font, title, x + w / 2, y + 13, accent);
        graphics.drawCenteredString(font, subtitle, x + w / 2, y + 25, 0xFF806744);
        graphics.fill(x + 13, y + 34, x + w - 13, y + 35, 0x55805F3C);
        graphics.fill(x + 7, y + h - 8, x + w - 7, y + h - 7, 0x337B5733);
    }

    private void drawConnections(GuiGraphics graphics, int left, int top) {
        for (Skill skill : SKILLS) {
            if (skill.prerequisite().isBlank()) continue;
            Skill parent = SKILLS.stream()
                .filter(candidate -> candidate.id().equals(skill.prerequisite()))
                .findFirst().orElse(null);
            if (parent == null) continue;

            int x1 = left + COLUMN_X[parent.x()];
            int y1 = top + FIRST_NODE_Y + parent.y() * ROW_GAP;
            int x2 = left + COLUMN_X[skill.x()];
            int y2 = top + FIRST_NODE_Y + skill.y() * ROW_GAP;
            drawConnection(graphics, x1, y1, x2, y2, 0x995B4329, 0xFFD0AE70);
        }
    }

    private void drawGemNode(GuiGraphics graphics, Skill skill, int x, int y, boolean hovered) {
        if (hovered) {
            fillDiamond(graphics, x, y, new int[] {18, 27, 34, 39, 42, 39, 34, 27, 18}, 0x449D7D4A);
        }

        // Cut-stone silhouette, bevel, colored enamel and a bright central rune.
        fillDiamond(graphics, x, y, GEM_OUTER, hovered ? 0xFFFFE8A6 : 0xFF644728);
        fillDiamond(graphics, x, y, new int[] {7, 13, 19, 23, 25, 23, 19, 13, 7}, 0xFFD9B66F);
        fillDiamond(graphics, x, y, GEM_INNER, skill.color());
        graphics.fill(x - 4, y - 5, x + 4, y - 4, 0x66FFFFFF);
        graphics.fill(x - 2, y - 1, x + 3, y + 2, 0x44502D1A);
        graphics.drawCenteredString(font, "✦", x, y - 4, 0xFFFFF3D0);
        graphics.drawCenteredString(font, font.plainSubstrByWidth(skill.name(), 154),
            x, y + 16, 0xFF382719);
        graphics.drawCenteredString(font, "УР. " + skill.level() + "  •  " + skill.cost() + " ОЧ.",
            x, y + 27, 0xFF80633D);

        if (hovered) {
            graphics.fill(x - 18, y + 38, x + 18, y + 39, 0x887B5A34);
        }
    }

    private static void fillDiamond(GuiGraphics graphics, int centerX, int centerY,
                                    int[] rowWidths, int color) {
        int firstY = centerY - rowWidths.length / 2;
        for (int row = 0; row < rowWidths.length; row++) {
            int halfWidth = rowWidths[row] / 2;
            graphics.fill(centerX - halfWidth, firstY + row,
                centerX + halfWidth + 1, firstY + row + 1, color);
        }
    }

    private void drawFooter(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        graphics.fill(left + 20, top + PAGE_H - 42, left + PAGE_W - 20, top + PAGE_H - 41, 0x997D5A34);
        graphics.drawCenteredString(font, "УСЛОВИЯ ОТКРЫТИЯ ПРОВЕРЯЮТСЯ ХРАНИТЕЛЕМ АТЛАСА",
            width / 2, top + PAGE_H - 34, 0xFF806744);

        int buttonY = top + PAGE_H - 27;
        drawInscribedButton(graphics, left + 12, buttonY, 104, 20,
            "‹  К АТЛАСУ", inside(mouseX, mouseY, left + 12, buttonY, 104, 20), 0xFF76502D);
        int invokeX = left + PAGE_W - 154;
        drawInscribedButton(graphics, invokeX, buttonY, 142, 20,
            "ПРИЗВАТЬ ДАР  ✦", inside(mouseX, mouseY, invokeX, buttonY, 142, 20), 0xFF98743A);
    }

    private void drawInscribedButton(GuiGraphics graphics, int x, int y, int w, int h,
                                     String label, boolean hovered, int accent) {
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF49311E);
        graphics.fill(x, y, x + w, y + h, hovered ? 0xFFFFE5A0 : 0xFFC39A5B);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, hovered ? 0xFF70502D : 0xFF49331F);
        graphics.fill(x + 4, y + 3, x + w - 4, y + 4, 0x66FFFFFF);
        graphics.fill(x + 5, y + h - 4, x + w - 5, y + h - 3, accent);
        graphics.drawCenteredString(font, label, x + w / 2, y + 6,
            hovered ? 0xFFFFFFFF : 0xFFFFE6B0);
    }

    private static void drawConnection(GuiGraphics graphics, int x1, int y1, int x2, int y2,
                                       int shadow, int highlight) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int step = 0; step <= steps; step++) {
            double progress = steps == 0 ? 0.0D : (double) step / steps;
            int x = (int) Math.round(x1 + (x2 - x1) * progress);
            int y = (int) Math.round(y1 + (y2 - y1) * progress);
            graphics.fill(x - 2, y - 2, x + 3, y + 3, shadow);
            if (step % 4 != 0) graphics.fill(x, y, x + 1, y + 1, highlight);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
