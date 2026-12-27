package com.worldsbeyond.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Set;
import java.util.Map;

/** Atlas chapter for the server-authoritative Divine Path skill tree. */
public final class DivineSkillTreeScreen extends Screen {
    private record Skill(String id, String name, String branch, String detail,
                         int cost, int level, String prerequisite, int x, int y, int color) {}

    // Keep this presentation in sync with DivineSkillTree.BASE_NODES on the server.
    private static final List<Skill> SKILLS = List.of(
        new Skill("combat_edge", "Клинок покровителя", "БОЙ", "Урон в бою Epic Fight +8%", 1, 2, "", 2, 2, 0xFFB65B45),
        new Skill("combat_flow", "Поток битвы", "БОЙ", "Урон в бою Epic Fight ещё +7%", 1, 14, "combat_edge", 1, 1, 0xFFB65B45),
        new Skill("divine_guard", "Божественный заслон", "ЗАЩИТА", "Получаемый урон −8%", 1, 2, "", 3, 1, 0xFF648C9A),
        new Skill("unyielding_soul", "Несгибаемая душа", "ЗАЩИТА", "Получаемый урон ещё −7%", 2, 40, "divine_guard", 4, 0, 0xFF648C9A),
        new Skill("swift_step", "Шаг избранного", "ПУТЬ", "Периодическое ускорение", 1, 3, "", 1, 3, 0xFF70A66D),
        new Skill("wind_dancer", "Танец ветра", "ПУТЬ", "Усиление скорости и прыжка", 2, 30, "swift_step", 0, 4, 0xFF70A66D),
        new Skill("arcane_resonance", "Магический резонанс", "ARS NOUVEAU", "Синергия с Ars Nouveau", 1, 2, "", 3, 3, 0xFF9875C2),
        new Skill("arcane_mastery", "Мастерство глифов", "ARS NOUVEAU", "Усиленный магический резонанс", 2, 34, "arcane_resonance", 4, 4, 0xFF9875C2),
        new Skill("vital_spark", "Искра жизни", "ВОССТАНОВЛЕНИЕ", "Периодическое восстановление", 1, 4, "", 2, 4, 0xFFB18A42),
        new Skill("patron_awakening", "Пробуждение покровителя", "БОЖЕСТВЕННОЕ", "Открывает активную способность выбранного бога", 10, 4, "combat_edge", 2, 1, 0xFFFFD36A),
        new Skill("divine_resonance", "Резонанс божества", "БОЖЕСТВЕННОЕ", "Увеличивает длительность и радиус умения", 2, 12, "patron_awakening", 2, 0, 0xFFFFD36A),
        new Skill("divine_mastery", "Мастерство божества", "БОЖЕСТВЕННОЕ", "Усиливает эффекты способности", 3, 36, "divine_resonance", 3, 0, 0xFFFFD36A),
        new Skill("divine_transcendence", "Божественное превосходство", "БОЖЕСТВЕННОЕ", "Сокращает перезарядку способности", 4, 82, "divine_mastery", 4, 1, 0xFFFFD36A),
        new Skill("divine_avatar", "Аватар покровителя", "БОЖЕСТВЕННОЕ", "Максимальное усиление и исцеление при активации", 6, 120, "divine_transcendence", 4, 2, 0xFFFFD36A),

        // Twelve permanent passive upgrades. Their behavior is implemented server-side.
        new Skill("warrior_heart", "Сердце воина", "БОЙ", "Пассивно: физический урон +5%, включая Epic Fight", 1, 8, "combat_edge", 0, 0, 0xFFB65B45),
        new Skill("predator_instinct", "Инстинкт хищника", "БОЙ", "Пассивно: +12% урона целям с 35% здоровья или меньше", 3, 44, "warrior_heart", 0, 1, 0xFFB65B45),
        new Skill("bastion_skin", "Кожа бастиона", "ЗАЩИТА", "Пассивно: входящий урон дополнительно −5%", 1, 10, "divine_guard", 3, 2, 0xFF648C9A),
        new Skill("last_stand", "Последний рубеж", "ЗАЩИТА", "Пассивно: при здоровье ниже 30% входящий урон −12%", 3, 58, "bastion_skin", 0, 2, 0xFF648C9A),
        new Skill("pathfinder_stride", "Шаг следопыта", "ПУТЬ", "Пассивно: защита от падения при длительном падении", 1, 10, "swift_step", 1, 2, 0xFF70A66D),
        new Skill("evasive_instinct", "Инстинкт уклонения", "ПУТЬ", "Пассивно: во время бега входящий урон −6%", 3, 48, "pathfinder_stride", 1, 4, 0xFF70A66D),
        new Skill("arcane_efficiency", "Тайна экономии маны", "ARS NOUVEAU", "Пассивно: стоимость заклинаний Iron's Spells ещё −5%", 2, 16, "arcane_resonance", 3, 4, 0xFF9875C2),
        new Skill("spell_echo", "Эхо заклинаний", "ARS NOUVEAU", "Пассивно: урон заклинаний Iron's Spells +8%", 3, 62, "arcane_efficiency", 4, 3, 0xFF9875C2),
        new Skill("vital_surge", "Живительный поток", "ВОССТАНОВЛЕНИЕ", "Пассивно: усиленная регенерация от «Искры жизни»", 2, 18, "vital_spark", 2, 3, 0xFFB18A42),
        new Skill("sanctuary_pulse", "Пульс святилища", "ВОССТАНОВЛЕНИЕ", "Пассивно: поглощение урона ниже 50% здоровья", 4, 72, "vital_surge", 0, 3, 0xFFB18A42),
        new Skill("divine_bounty", "Божественная щедрость", "БОЖЕСТВЕННОЕ", "Пассивно: крупные награды благосклонности +10%", 2, 28, "divine_resonance", 1, 0, 0xFFFFD36A),
        new Skill("celestial_reserve", "Небесный резерв", "БОЖЕСТВЕННОЕ", "Пассивно: перезарядка способности покровителя −5%", 5, 129, "divine_avatar", 2, 5, 0xFFFFD36A)
    );

    private static final Set<String> PASSIVE_NODE_IDS = Set.of(
        "warrior_heart", "predator_instinct",
        "bastion_skin", "last_stand",
        "pathfinder_stride", "evasive_instinct",
        "arcane_efficiency", "spell_echo",
        "vital_surge", "sanctuary_pulse",
        "divine_bounty", "celestial_reserve"
    );

    private static final List<String> ATTRIBUTE_IDS = List.of(
        "strength", "physique", "agility", "intelligence",
        "memory", "charisma", "energy", "adventure"
    );
    private static final List<String> ATTRIBUTE_NAMES = List.of(
        "СИЛА", "ТЕЛОСЛОЖЕНИЕ", "ЛОВКОСТЬ", "ИНТЕЛЛЕКТ",
        "ПАМЯТЬ", "ХАРИЗМА", "ЭНЕРГИЯ", "АВАНТЮРИЗМ"
    );
    private static final List<String> ATTRIBUTE_EFFECTS = List.of(
        "Урон: до +11,88% в обычном бою и Epic Fight.",
        "Снижает получаемый урон до 11,88% в обычном бою и Epic Fight.",
        "Урон Epic Fight: до +5,94%; сохраняются бонусы скорости.",
        "Урон заклинаний Iron's Spells: до +19,8%; способность покровителя длится дольше.",
        "Получение божественного XP: до +18%; резонанс заклинаний также даёт XP.",
        "Крупные награды благосклонности: до +15%.",
        "Мана Iron's Spells: стоимость заклинаний ниже до 15%; перезарядка способности ниже до 18%.",
        "Ускоряет добычу: ранги эффекта на 25, 50 и 75 очках."
    );

    private static final int PAGE_W = 700;
    private static final int PAGE_H = 476;
    private static final int[] COLUMN_X = {82, 216, 350, 484, 618};
    private static final int FIRST_NODE_Y = 145;
    private static final int ROW_GAP = 48;

    private int playerPathLevel = 1;
    private int playerPoints;
    private String selectedPatron = "";
    private String selectedPatronId = "";
    private Set<String> unlockedNodes = Set.of();
    private Set<String> availableNodes = Set.of();
    private boolean serverStateLoaded;
    private boolean trainingTab;
    private int trainingXpBank;
    private int levelXpProgress;
    private int levelXpRequired;
    private int freeSkillRefunds;
    private List<Integer> attributeValues = List.of(0, 0, 0, 0, 0, 0, 0, 0);
    private List<Integer> attributeCosts = List.of(0, 0, 0, 0, 0, 0, 0, 0);

    /** Backward-compatible state hook for older callers. */
    public static void updateServerState(int pathLevel, int points, String patronName,
                                         List<String> unlocked, List<String> available) {
        updateServerState(pathLevel, points, "", patronName, unlocked, available,
            0, 0, 0, 0, List.of(0, 0, 0, 0, 0, 0, 0, 0),
            List.of(0, 0, 0, 0, 0, 0, 0, 0));
    }

    /** Called by the client packet handler after the server validates player progression. */
    public static void updateServerState(int pathLevel, int points, String patronId, String patronName,
                                         List<String> unlocked, List<String> available) {
        updateServerState(pathLevel, points, patronId, patronName, unlocked, available,
            0, 0, 0, 0, List.of(0, 0, 0, 0, 0, 0, 0, 0),
            List.of(0, 0, 0, 0, 0, 0, 0, 0));
    }

    /** Full server snapshot: XP reserve, training bar, refunds, and eight attribute prices. */
    public static void updateServerState(int pathLevel, int points, String patronId, String patronName,
                                         List<String> unlocked, List<String> available,
                                         int trainingXp, int levelProgressXp, int levelRequiredXp,
                                         int skillRefunds, List<Integer> attributeValues,
                                         List<Integer> attributeCosts) {
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof DivineSkillTreeScreen screen) {
            screen.playerPathLevel = Math.max(1, Math.min(129, pathLevel));
            screen.playerPoints = Math.max(0, points);
            screen.selectedPatronId = patronId == null ? "" : patronId;
            screen.selectedPatron = patronName == null ? "" : patronName;
            screen.unlockedNodes = Set.copyOf(unlocked);
            screen.availableNodes = Set.copyOf(available);
            screen.trainingXpBank = Math.max(0, trainingXp);
            screen.levelXpProgress = Math.max(0, levelProgressXp);
            screen.levelXpRequired = Math.max(0, levelRequiredXp);
            screen.freeSkillRefunds = Math.max(0, skillRefunds);
            if (attributeValues != null && attributeValues.size() == ATTRIBUTE_IDS.size()) {
                screen.attributeValues = List.copyOf(attributeValues);
            }
            if (attributeCosts != null && attributeCosts.size() == ATTRIBUTE_IDS.size()) {
                screen.attributeCosts = List.copyOf(attributeCosts);
            }
            screen.serverStateLoaded = true;
        }
    }

    private record PatronSigil(String glyph, int primary, int secondary, int auraStyle, int speed) {
        private static final Map<String, String> GLYPHS = Map.ofEntries(
            Map.entry("zeus", "⚡"), Map.entry("athena", "♜"), Map.entry("ares", "⚔"),
            Map.entry("poseidon", "♆"), Map.entry("apollo", "☼"), Map.entry("hephaestus", "⚒"),
            Map.entry("hermes", "☤"), Map.entry("hades", "♇"), Map.entry("hecate", "☾"),
            Map.entry("odin", "ᚨ"), Map.entry("thor", "ᚦ"), Map.entry("freya", "ᚠ"),
            Map.entry("tyr", "ᛏ"), Map.entry("heimdall", "ᛉ"), Map.entry("loki", "ᛚ"),
            Map.entry("baldr", "ᛒ"), Map.entry("hel", "ᚺ"),
            Map.entry("ra", "☀"), Map.entry("anubis", "☥"), Map.entry("isis", "♡"),
            Map.entry("set", "ϟ"), Map.entry("horus", "◉"), Map.entry("thoth", "ℵ"),
            Map.entry("hathor", "♀"), Map.entry("sobek", "♧"),
            Map.entry("amaterasu", "✺"), Map.entry("susanoo", "〰"), Map.entry("tsukuyomi", "☽"),
            Map.entry("izanagi", "⛩"), Map.entry("izanami", "伊"), Map.entry("inari", "狐"),
            Map.entry("raijin", "雷"), Map.entry("fuujin", "風"),
            Map.entry("perun", "☇"), Map.entry("veles", "⟁"), Map.entry("mokosh", "✣"),
            Map.entry("svarog", "♨"), Map.entry("dazhbog", "✷"), Map.entry("stribog", "≋"),
            Map.entry("mara", "❄"), Map.entry("yarilo", "✹"),
            Map.entry("dagda", "♣"), Map.entry("morrigan", "⚑"),
            Map.entry("lugh", "✚"), Map.entry("cernunnos", "⍟"),
            Map.entry("jade_emperor", "玉"), Map.entry("nezha", "哪"),
            Map.entry("dragon_king", "龍"), Map.entry("sun_wukong", "猴"),
            Map.entry("shiva", "ॐ"), Map.entry("vishnu", "श्री"),
            Map.entry("durga", "दु"), Map.entry("ganesha", "ग"),
            Map.entry("quetzalcoatl", "羽"), Map.entry("huitzilopochtli", "✴"),
            Map.entry("tezcatlipoca", "◐"), Map.entry("tlaloc", "☂"),
            Map.entry("marduk", "𒀭"), Map.entry("ishtar", "✶"),
            Map.entry("enki", "∿"), Map.entry("shamash", "☉"),
            Map.entry("maui", "⟟"), Map.entry("pele", "▲"),
            Map.entry("tangaroa", "♒"), Map.entry("tane", "❧")
        );

        static PatronSigil forPatron(String id) {
            String glyph = GLYPHS.getOrDefault(id, "✦");
            int primary;
            int secondary;
            switch (id) {
                case "zeus", "athena", "ares", "poseidon", "apollo", "hephaestus", "hermes", "hades", "hecate" -> {
                    primary = 0xFFFFD36A; secondary = 0xFF3F9BFF;
                }
                case "odin", "thor", "freya", "tyr", "heimdall", "loki", "baldr", "hel" -> {
                    primary = 0xFF9BCDE8; secondary = 0xFF315C83;
                }
                case "ra", "anubis", "isis", "set", "horus", "thoth", "hathor", "sobek" -> {
                    primary = 0xFFFFD36B; secondary = 0xFF9B532C;
                }
                case "amaterasu", "susanoo", "tsukuyomi", "izanagi", "izanami", "inari", "raijin", "fuujin" -> {
                    primary = 0xFFFF858A; secondary = 0xFF7C4C9B;
                }
                case "perun", "veles", "mokosh", "svarog", "dazhbog", "stribog", "mara", "yarilo" -> {
                    primary = 0xFFB7D66B; secondary = 0xFF477B4C;
                }
                case "dagda", "morrigan", "lugh", "cernunnos" -> {
                    primary = 0xFF9EE3A8; secondary = 0xFF397E64;
                }
                case "jade_emperor", "nezha", "dragon_king", "sun_wukong" -> {
                    primary = 0xFFFFD36A; secondary = 0xFFC64F43;
                }
                case "shiva", "vishnu", "durga", "ganesha" -> {
                    primary = 0xFFFFB45C; secondary = 0xFF8753B5;
                }
                case "quetzalcoatl", "huitzilopochtli", "tezcatlipoca", "tlaloc" -> {
                    primary = 0xFF54C7B4; secondary = 0xFFB66B3C;
                }
                case "marduk", "ishtar", "enki", "shamash" -> {
                    primary = 0xFF80C8E8; secondary = 0xFFB68A55;
                }
                case "maui", "pele", "tangaroa", "tane" -> {
                    primary = 0xFF65B9B0; secondary = 0xFFFF9872;
                }
                default -> { primary = 0xFFFFD36A; secondary = 0xFF8A6A42; }
            }
            int variation = Math.floorMod(id == null ? 0 : id.hashCode(), 7) - 3;
            primary = tint(primary, variation * 3);
            secondary = tint(secondary, -variation * 2);
            return new PatronSigil(glyph, primary, secondary,
                auraStyleFor(id),
                4 + Math.floorMod(id == null ? 0 : id.hashCode(), 5));
        }

        /** One signature animation per canonical pantheon. */
        private static int auraStyleFor(String id) {
            if (id == null) return 0;
            return switch (id) {
                case "zeus", "athena", "ares", "poseidon", "apollo", "hephaestus", "hermes", "hades", "hecate" -> 0;
                case "odin", "thor", "freya", "tyr", "heimdall", "loki", "baldr", "hel" -> 1;
                case "ra", "anubis", "isis", "set", "horus", "thoth", "hathor", "sobek" -> 2;
                case "amaterasu", "susanoo", "tsukuyomi", "izanagi", "izanami", "inari", "raijin", "fuujin" -> 3;
                case "perun", "veles", "mokosh", "svarog", "dazhbog", "stribog", "mara", "yarilo" -> 4;
                case "dagda", "morrigan", "lugh", "cernunnos" -> 5;
                case "jade_emperor", "nezha", "dragon_king", "sun_wukong" -> 6;
                case "shiva", "vishnu", "durga", "ganesha" -> 7;
                case "quetzalcoatl", "huitzilopochtli", "tezcatlipoca", "tlaloc" -> 8;
                case "marduk", "ishtar", "enki", "shamash" -> 9;
                case "maui", "pele", "tangaroa", "tane" -> 10;
                default -> Math.floorMod(id.hashCode(), 11);
            };
        }

        private static int tint(int color, int amount) {
            int r = Math.max(0, Math.min(255, ((color >> 16) & 255) + amount));
            int g = Math.max(0, Math.min(255, ((color >> 8) & 255) + amount));
            int b = Math.max(0, Math.min(255, (color & 255) + amount));
            return 0xFF000000 | (r << 16) | (g << 8) | b;
        }
    }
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

    @Override
    protected void init() {
        super.init();
        com.worldsbeyond.core.WorldsBeyondNetwork.requestDivineSkillTreeState();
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
            int tabY = top + 72;
            if (inside(mouseX, mouseY, left + 18, tabY, 120, 18)) {
                trainingTab = true;
                return true;
            }
            if (inside(mouseX, mouseY, left + 148, tabY, 120, 18)) {
                trainingTab = false;
                return true;
            }

            int buttonY = top + PAGE_H - 24;
            if (inside(mouseX, mouseY, left + 12, buttonY, 104, 18)) {
                AtlasSession.returnToAtlas();
                return true;
            }
            if (inside(mouseX, mouseY, left + 142, buttonY, 142, 18)) {
                sendCommand("worldsbeyond skills refund");
                return true;
            }
            if (inside(mouseX, mouseY, left + PAGE_W - 154, buttonY, 142, 18)) {
                sendCommand("worldsbeyond skills invoke");
                return true;
            }

            if (trainingTab) {
                int selected = attributeAt(mouseX, mouseY, left, top);
                if (selected >= 0) {
                    sendCommand("worldsbeyond divine train " + ATTRIBUTE_IDS.get(selected));
                    return true;
                }
            } else {
                Skill selected = skillAt(mouseX, mouseY);
                if (selected != null) {
                    requestUnlock(selected.id());
                    return true;
                }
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
        drawTabs(graphics, left, top);

        Skill hoveredSkill = null;
        int hoveredAttribute = -1;
        if (trainingTab) {
            hoveredAttribute = attributeAt(mouseX, mouseY, left, top);
            drawTrainingCards(graphics, left, top, hoveredAttribute);
        } else {
            if (!selectedPatronId.isBlank()) {
                drawPatronAura(graphics, left + COLUMN_X[2],
                    top + FIRST_NODE_Y, PatronSigil.forPatron(selectedPatronId));
            }
            drawBranchPanels(graphics, left, top);
            drawConstellationBackdrop(graphics, left, top);
            drawConnections(graphics, left, top);
            hoveredSkill = skillAt(mouseX, mouseY);
            for (Skill skill : SKILLS) {
                int nodeX = left + COLUMN_X[skill.x()];
                int nodeY = top + FIRST_NODE_Y + skill.y() * ROW_GAP;
                drawGemNode(graphics, skill, nodeX, nodeY, skill == hoveredSkill);
            }
        }

        drawFooter(graphics, left, top, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);

        if (hoveredSkill != null) {
            graphics.renderTooltip(font, List.of(
                Component.literal(hoveredSkill.name()).getVisualOrderText(),
                Component.literal(hoveredSkill.detail()).getVisualOrderText(),
                Component.literal(PASSIVE_NODE_IDS.contains(hoveredSkill.id())
                    ? "ТИП: ПАССИВНЫЙ НАВЫК — работает автоматически после открытия"
                    : "ТИП: ОСНОВНОЙ УЗЕЛ / УСИЛЕНИЕ").getVisualOrderText(),
                Component.literal("Направление: " + hoveredSkill.branch()).getVisualOrderText(),
                Component.literal("Цена: " + hoveredSkill.cost() + " очков").getVisualOrderText(),
                Component.literal("Требуемый уровень пути: " + hoveredSkill.level()).getVisualOrderText(),
                Component.literal("Предыдущий узел: " + prerequisiteName(hoveredSkill))
                    .getVisualOrderText(),
                Component.literal(availabilityHint(hoveredSkill)).getVisualOrderText(),
                Component.literal("ЛКМ — запросить открытие").getVisualOrderText()
            ), mouseX, mouseY);
        } else if (hoveredAttribute >= 0) {
            int value = attributeValues.get(hoveredAttribute);
            int cost = attributeCosts.get(hoveredAttribute);
            graphics.renderTooltip(font, List.of(
                Component.literal(ATTRIBUTE_NAMES.get(hoveredAttribute)).getVisualOrderText(),
                Component.literal("Уровень характеристики: " + value + "/99").getVisualOrderText(),
                Component.literal(value >= 99 ? "Достигнут максимум" : "Следующее вложение: " + cost + " очк. прокачки").getVisualOrderText(),
                Component.literal(ATTRIBUTE_EFFECTS.get(hoveredAttribute)).getVisualOrderText(),
                Component.literal("Всего получено божественного XP: " + trainingXpBank).getVisualOrderText(),
                Component.literal("ЛКМ — потратить очки прокачки и повысить характеристику").getVisualOrderText()
            ), mouseX, mouseY);
        }
    }

    private void drawTabs(GuiGraphics graphics, int left, int top) {
        int y = top + 72;
        drawInscribedButton(graphics, left + 18, y, 120, 18,
            "ХАРАКТЕРИСТИКИ", trainingTab, 0xFF8A6A39);
        drawInscribedButton(graphics, left + 148, y, 120, 18,
            "ДРЕВО НАВЫКОВ", !trainingTab, 0xFF98743A);
    }

    private int attributeAt(double mouseX, double mouseY, int left, int top) {
        for (int i = 0; i < ATTRIBUTE_IDS.size(); i++) {
            int x = left + 18 + (i % 4) * 121;
            int y = top + 108 + (i / 4) * 87;
            if (inside(mouseX, mouseY, x, y, 113, 78)) return i;
        }
        return -1;
    }

    private void drawTrainingCards(GuiGraphics graphics, int left, int top, int hovered) {
        if (!serverStateLoaded) {
            graphics.drawCenteredString(font, "ПОЛУЧАЕМ ДАННЫЕ ТРЕНИРОВКИ…",
                width / 2, top + 170, 0xFF76502D);
            return;
        }
        for (int i = 0; i < ATTRIBUTE_IDS.size(); i++) {
            int x = left + 18 + (i % 4) * 121;
            int y = top + 108 + (i / 4) * 87;
            boolean selected = i == hovered;
            int value = attributeValues.get(i);
            int cost = attributeCosts.get(i);
            int accent = 0xFFB88A4D + (i % 3) * 0x00090909;

            graphics.fill(x - 1, y - 1, x + 114, y + 79, 0xFF080A10);
            graphics.fill(x, y, x + 113, y + 78, selected ? 0xFFFFD98A : 0xFF79603B);
            graphics.fill(x + 2, y + 2, x + 111, y + 76,
                selected ? 0xFF343541 : 0xFF1C202A);
            graphics.fill(x + 5, y + 5, x + 108, y + 6, accent);
            graphics.fill(x + 5, y + 5, x + 6, y + 73, accent);
            graphics.drawCenteredString(font, ATTRIBUTE_NAMES.get(i),
                x + 56, y + 13, 0xFFFFE6B0);
            graphics.drawCenteredString(font, "УРОВЕНЬ " + value + "/99",
                x + 56, y + 31, 0xFFD5D7E0);
            graphics.drawCenteredString(font, value >= 99 ? "МАКСИМУМ" : cost + " ОЧ.",
                x + 56, y + 48, value >= 99 ? 0xFF9EE3A8 : 0xFFFFD27A);
            graphics.drawCenteredString(font, value >= 99 ? "Уже развито" : "НАЖМИ ДЛЯ ТРЕНИРОВКИ",
                x + 56, y + 63, 0xFFB7A58A);
            int barWidth = 97 * value / 99;
            graphics.fill(x + 8, y + 72, x + 105, y + 74, 0xFF414653);
            if (barWidth > 0) graphics.fill(x + 8, y + 72, x + 8 + barWidth, y + 74, accent);
        }

        String levelText = playerPathLevel >= 129 ? "МАКСИМАЛЬНЫЙ УРОВЕНЬ ПУТИ"
            : "ПРОГРЕСС УРОВНЯ: " + levelXpProgress + " / " + levelXpRequired + " XP";
        graphics.drawCenteredString(font, levelText, width / 2, top + 287, 0xFFFFE6B0);
        int barX = left + 32;
        int barY = top + 302;
        int barW = PAGE_W - 64;
        graphics.fill(barX, barY, barX + barW, barY + 7, 0xFF080A10);
        graphics.fill(barX + 1, barY + 1, barX + barW - 1, barY + 6, 0xFF343A47);
        if (levelXpRequired > 0) {
            int filled = Math.max(0, Math.min(barW - 2,
                (barW - 2) * levelXpProgress / levelXpRequired));
            if (filled > 0) graphics.fill(barX + 1, barY + 1, barX + 1 + filled, barY + 6, 0xFFD0A45D);
        }
        graphics.drawCenteredString(font, trainingTab
                ? "Каждый прирост характеристики покупается за очки прокачки."
                : "Боевой XP автоматически повышает уровень и выдаёт до 250 очков прокачки.",
            width / 2, top + 314, 0xFFB7A58A);
    }

    /** Layered leather, gilt edging and a lightly mottled paper surface. */
    private void drawParchment(GuiGraphics graphics, int left, int top) {
        graphics.fill(left - 5, top - 4, left + PAGE_W + 5, top + PAGE_H + 6, 0xDD050609);
        graphics.fill(left - 3, top - 3, left + PAGE_W + 3, top + PAGE_H + 3, 0xFF17151A);
        graphics.fill(left - 1, top - 1, left + PAGE_W + 1, top + PAGE_H + 1, 0xFF8C693D);
        graphics.fill(left + 2, top + 2, left + PAGE_W - 2, top + PAGE_H - 2, 0xFF111116);
        graphics.fill(left + 6, top + 6, left + PAGE_W - 6, top + PAGE_H - 6, 0xFF15141A);

        // A double engraved border with small corner studs.
        graphics.fill(left + 8, top + 8, left + PAGE_W - 8, top + 9, 0xFF8C693D);
        graphics.fill(left + 8, top + PAGE_H - 9, left + PAGE_W - 8, top + PAGE_H - 8, 0xFF8C693D);
        graphics.fill(left + 8, top + 8, left + 9, top + PAGE_H - 8, 0xFF8C693D);
        graphics.fill(left + PAGE_W - 9, top + 8, left + PAGE_W - 8, top + PAGE_H - 8, 0xFF8C693D);
        graphics.fill(left + 11, top + 11, left + PAGE_W - 11, top + 12, 0x44FFFFFF);
        graphics.fill(left + 11, top + PAGE_H - 12, left + PAGE_W - 11, top + PAGE_H - 11, 0x55805B32);

        // Fixed flecks give the paper a subtle handmade texture without external assets.
        for (int i = 0; i < 54; i++) {
            int x = left + 15 + (i * 73 + i * i * 11) % (PAGE_W - 30);
            int y = top + 15 + (i * 47 + i * i * 7) % (PAGE_H - 30);
            int color = (i % 3 == 0) ? 0x337F6845 : 0x228D9AB8;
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
        graphics.fill(left + 13, top + 13, left + PAGE_W - 13, top + 42, 0xFF201D25);
        graphics.fill(left + 16, top + 16, left + PAGE_W - 16, top + 17, 0xFFB68A4E);
        graphics.fill(left + 16, top + 38, left + PAGE_W - 16, top + 39, 0xFFB68A4E);
        graphics.drawCenteredString(font, "✦  АТЛАС БОЖЕСТВЕННЫХ НАВЫКОВ  ✦",
            width / 2, top + 22, 0xFFFFE6B0);
        String progressText = !serverStateLoaded ? "СИНХРОНИЗАЦИЯ С ХРАНИТЕЛЕМ АТЛАСА…"
            : PatronSigil.forPatron(selectedPatronId).glyph() + "  " + selectedPatron
                + "  •  ПУТЬ " + playerPathLevel + "/129  •  XP " + trainingXpBank
                + "  •  ОЧКИ " + playerPoints + "/250";
        graphics.drawCenteredString(font, font.plainSubstrByWidth(progressText, PAGE_W - 48),
            width / 2, top + 48, 0xFFB7A58A);
        graphics.fill(left + 96, top + 61, left + PAGE_W - 96, top + 62, 0x997D5A34);
        graphics.fill(width / 2 - 3, top + 59, width / 2 + 3, top + 64, 0xFFD8B16A);
    }

    private void drawBranchPanels(GuiGraphics graphics, int left, int top) {
        graphics.fill(left + 20, top + 91, left + 226, top + 423, 0x101A354B);
        graphics.fill(left + 228, top + 91, left + 470, top + 423, 0x0F80652F);
        graphics.fill(left + 472, top + 91, left + PAGE_W - 20, top + 423, 0x101D493B);
        graphics.drawString(font, "БОЕВОЙ ПУТЬ", left + 32, top + 96, 0xFF9B7662);
        graphics.drawCenteredString(font, "БОЖЕСТВЕННОЕ ПРОБУЖДЕНИЕ",
            left + PAGE_W / 2, top + 96, 0xFFCDAA65);
        graphics.drawString(font, "МАГИЯ И ЖИЗНЬ", left + PAGE_W - 145, top + 96, 0xFF789D91);

        int legendY = top + 116;
        graphics.fill(left + 250, legendY, left + 257, legendY + 7, 0xFFFFD98A);
        graphics.drawString(font, "ИЗУЧЕНО", left + 261, legendY - 1, 0xFFCCB88D);
        graphics.fill(left + 350, legendY, left + 357, legendY + 7, 0xFF80B5A0);
        graphics.drawString(font, "ДОСТУПНО", left + 361, legendY - 1, 0xFFCCB88D);
        graphics.fill(left + 458, legendY, left + 465, legendY + 7, 0xFF625C57);
        graphics.drawString(font, "ЗАКРЫТО", left + 469, legendY - 1, 0xFF9B9286);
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

    /** Fine celestial tracks and non-interactive satellite stars fill the negative space. */
    private void drawConstellationBackdrop(GuiGraphics graphics, int left, int top) {
        int cx = left + PAGE_W / 2;
        int cy = top + FIRST_NODE_Y + ROW_GAP * 2;
        // Two broad orbital ellipses and one small inner ring echo a celestial chart.
        drawOrbitEllipse(graphics, cx, cy, 322, 108, 0x3A8290A6, 16);
        drawOrbitEllipse(graphics, cx, cy, 260, 174, 0x265E6D82, 18);
        drawOrbitEllipse(graphics, cx, cy, 172, 82, 0x315A5142, 12);
        drawOrbitEllipse(graphics, cx, cy, 94, 44, 0x387F6845, 8);

        // A quiet central meridian and paired horizontal rails organise the whole map.
        drawFineLine(graphics, cx, top + 110, cx, top + PAGE_H - 56, 0x335E738A);
        drawFineLine(graphics, left + 28, cy - 9, left + PAGE_W - 28, cy - 9, 0x226E8195);
        drawFineLine(graphics, left + 28, cy + 9, left + PAGE_W - 28, cy + 9, 0x226E8195);

        // Fine radial spokes and little metal markers are decorative only.
        for (int i = 0; i < 28; i++) {
            double angle = Math.PI * 2.0D * i / 28.0D;
            int innerX = cx + (int) Math.round(Math.cos(angle) * 102.0D);
            int innerY = cy + (int) Math.round(Math.sin(angle) * 54.0D);
            int outerX = cx + (int) Math.round(Math.cos(angle) * 320.0D);
            int outerY = cy + (int) Math.round(Math.sin(angle) * 106.0D);
            if ((i & 1) == 0) {
                drawFineLine(graphics, innerX, innerY, outerX, outerY, 0x1F9D895F);
            }
            int markerX = cx + (int) Math.round(Math.cos(angle) * 324.0D);
            int markerY = cy + (int) Math.round(Math.sin(angle) * 109.0D);
            int marker = i % 4 == 0 ? 0x887E694B : 0x556B788A;
            graphics.fill(markerX - 2, markerY - 2, markerX + 3, markerY + 3, marker);
            graphics.fill(markerX - 1, markerY - 1, markerX + 2, markerY + 2,
                i % 4 == 0 ? 0x66D5B678 : 0x447F9BB8);
        }

        // Decorative side constellations resemble secondary skill routes in the reference.
        // They are purely visual and never appear in skillAt() or server unlock data.
        int[][][] satellitePaths = {
            {{28, 132}, {28, 174}, {40, 211}, {58, 232}, {104, 232}, {145, 232}},
            {{28, 286}, {50, 315}, {86, 340}, {130, 358}, {190, 370}},
            {{672, 132}, {672, 174}, {660, 211}, {642, 232}, {596, 232}, {555, 232}},
            {{672, 286}, {650, 315}, {614, 340}, {570, 358}, {510, 370}},
            {{175, 120}, {240, 112}, {292, 120}, {350, 130}, {408, 120}, {460, 112}, {525, 120}},
            {{175, 370}, {240, 376}, {292, 370}, {350, 360}, {408, 370}, {460, 376}, {525, 370}}
        };
        int satelliteIndex = 0;
        for (int[][] path : satellitePaths) {
            for (int i = 1; i < path.length; i++) {
                drawFineLine(graphics, left + path[i - 1][0], top + path[i - 1][1],
                    left + path[i][0], top + path[i][1], 0x557A8797);
            }
            for (int[] point : path) {
                int sx = left + point[0];
                int sy = top + point[1];
                int color = satelliteIndex++ % 5 == 0 ? 0xAAAE8955 : 0x777A8797;
                graphics.fill(sx - 3, sy - 3, sx + 4, sy + 4, 0x553C414D);
                graphics.fill(sx - 2, sy - 2, sx + 3, sy + 3, color);
                graphics.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0x99D5BE8A);
            }
        }
    }

    /** Sparse pixel line for background decoration; keeps the dense map inexpensive to render. */
    private static void drawFineLine(GuiGraphics graphics, int x1, int y1, int x2, int y2,
                                     int color) {
        int dx = x2 - x1;
        int dy = y2 - y1;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        for (int step = 0; step <= steps; step += 3) {
            double progress = steps == 0 ? 0.0D : (double) step / steps;
            int x = (int) Math.round(x1 + dx * progress);
            int y = (int) Math.round(y1 + dy * progress);
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    private static void drawOrbitEllipse(GuiGraphics graphics, int cx, int cy,
                                         int radiusX, int radiusY, int color, int markerEvery) {
        int steps = 144;
        for (int i = 1; i <= steps; i++) {
            double angle = Math.PI * 2.0D * i / steps;
            int x = cx + (int) Math.round(Math.cos(angle) * radiusX);
            int y = cy + (int) Math.round(Math.sin(angle) * radiusY);
            if ((i & 1) == 0) {
                graphics.fill(x, y, x + 1, y + 1, color);
            }
            if (i % markerEvery == 0) {
                graphics.fill(x - 2, y - 2, x + 3, y + 3, 0x554F5664);
                graphics.fill(x - 1, y - 1, x + 2, y + 2, 0x887E694B);
            }
            // The ellipse is rendered as tiny pixels to retain the atlas engraving style.
        }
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
            boolean childUnlocked = unlockedNodes.contains(skill.id());
            boolean parentUnlocked = unlockedNodes.contains(parent.id());
            boolean childAvailable = availableNodes.contains(skill.id());
            int shadow = childUnlocked ? 0xAA9A7438 : childAvailable && parentUnlocked
                ? 0x996F754E : 0x664D402F;
            int highlight = childUnlocked ? 0xFFFFE8A6 : childAvailable && parentUnlocked
                ? 0xFFB8C78A : 0x667B684C;
            drawConnection(graphics, x1, y1, x2, y2, shadow, highlight);
        }
    }

    private void drawGemNode(GuiGraphics graphics, Skill skill, int x, int y, boolean hovered) {
        boolean unlocked = unlockedNodes.contains(skill.id());
        boolean available = availableNodes.contains(skill.id());
        boolean patronRoot = skill.id().equals("patron_awakening") && !selectedPatronId.isBlank();
        PatronSigil sigil = PatronSigil.forPatron(selectedPatronId);
        int branchColor = skill.branch().equals("БОЖЕСТВЕННОЕ") && !selectedPatronId.isBlank()
            ? blendColor(skill.color(), sigil.primary(), 0.48F) : skill.color();
        int enamel = unlocked ? 0xFFE1B95F : available ? branchColor : muted(branchColor);
        int rim = unlocked ? 0xFFFFE4A0 : available
            ? (patronRoot ? sigil.secondary() : 0xFFC49A58) : 0xFF76664E;

        if (hovered || available) {
            fillDiamond(graphics, x, y,
                hovered ? new int[] {18, 27, 34, 39, 42, 39, 34, 27, 18}
                    : new int[] {12, 19, 25, 29, 32, 29, 25, 19, 12},
                unlocked ? 0x66F4D27D : 0x447F9B75);
        }

        // Unlocked gems shine gold; affordable gems inherit the chosen patron's colours.
        fillDiamond(graphics, x, y, GEM_OUTER, hovered ? 0xFFFFE8A6 : rim);
        fillDiamond(graphics, x, y, new int[] {7, 13, 19, 23, 25, 23, 19, 13, 7},
            unlocked ? 0xFFFFF0B8 : 0xFFD9B66F);
        fillDiamond(graphics, x, y, GEM_INNER, enamel);
        graphics.fill(x - 4, y - 5, x + 4, y - 4,
            unlocked || available || patronRoot ? 0x88FFFFFF : 0x338C8069);
        graphics.fill(x - 2, y - 1, x + 3, y + 2, 0x44502D1A);

        // The awakened-patron node bears the selected god's individual heraldic mark.
        String glyph = patronRoot ? sigil.glyph() : unlocked ? "✓" : available ? "✦" : "·";
        int glyphColor = patronRoot ? 0xFFFFF8E2
            : unlocked ? 0xFFFFF8D8 : available ? 0xFFFFF3D0 : 0xFFB6A88D;
        graphics.drawCenteredString(font, glyph, x, y - 4, glyphColor);
        if (PASSIVE_NODE_IDS.contains(skill.id())) {
            graphics.fill(x + 11, y - 16, x + 20, y - 7, unlocked ? 0xFF9B773E : 0xFF625C57);
            graphics.drawCenteredString(font, "П", x + 15, y - 15,
                unlocked ? 0xFFFFF1C8 : 0xFFCAC3B5);
        }
        if (patronRoot && unlocked) {
            graphics.fill(x + 11, y + 7, x + 15, y + 11, 0xFFFFF2B1);
            graphics.drawString(font, "✓", x + 10, y + 3, 0xFF503619, false);
        }

        int nameColor = unlocked ? 0xFF75501F : available ? 0xFF382719 : 0xFF786A54;
        graphics.drawCenteredString(font, font.plainSubstrByWidth(skill.name(), 126),
            x, y + 14, nameColor);
        graphics.drawCenteredString(font, "УР. " + skill.level() + "  •  " + skill.cost() + " ОЧ.",
            x, y + 24, unlocked ? 0xFF98702D : available ? 0xFF80633D : 0xFF92846C);

        if (hovered) {
            graphics.fill(x - 18, y + 35, x + 18, y + 36, 0x887B5A34);
        }
    }

    /** Pantheon-coloured animated halo, unique glyph, orbit speed and particle pattern per god. */
    private void drawPatronAura(GuiGraphics graphics, int x, int y, PatronSigil sigil) {
        double time = System.currentTimeMillis() / 1000.0D;
        double phase = time * sigil.speed() * 0.42D;
        int pulse = 42 + (int) Math.round((Math.sin(phase) + 1.0D) * 18.0D);
        fillDiamond(graphics, x, y,
            new int[] {4, 9, 14, 18, 21, 22, 21, 18, 14, 9, 4},
            withAlpha(sigil.primary(), pulse));

        // Orbiting sparks follow an individual rotation direction and cadence.
        int particles = 5 + sigil.auraStyle() % 4;
        double radiusX = 22.0D + sigil.auraStyle() % 3;
        double radiusY = 17.0D + sigil.auraStyle() % 4;
        for (int i = 0; i < particles; i++) {
            double angle = phase + (Math.PI * 2.0D * i / particles);
            int px = x + (int) Math.round(Math.cos(angle) * radiusX);
            int py = y + (int) Math.round(Math.sin(angle) * radiusY);
            int size = (i + sigil.auraStyle()) % 3 == 0 ? 2 : 1;
            int color = (i & 1) == 0 ? sigil.primary() : sigil.secondary();
            int alpha = 150 + (int) Math.round((Math.sin(angle * 2.0D) + 1.0D) * 48.0D);
            graphics.fill(px - size, py - size, px + size + 1, py + size + 1,
                withAlpha(color, alpha));
        }

        // Distinct visual motifs identify the selected deity's pantheon.
        switch (sigil.auraStyle()) {
            case 0 -> { // Greek lightning.
                drawSparkLine(graphics, x - 24, y - 15, x - 31, y - 23, sigil.secondary());
                drawSparkLine(graphics, x + 24, y + 15, x + 31, y + 23, sigil.primary());
                drawSparkLine(graphics, x - 2, y - 30, x + 3, y - 23, sigil.primary());
            }
            case 1 -> { // Norse runes.
                for (int s : new int[] {-1, 1}) {
                    int rx = x + s * 29, color = s < 0 ? sigil.secondary() : sigil.primary();
                    drawSparkLine(graphics, rx, y - 8, rx, y + 8, color);
                    drawSparkLine(graphics, rx, y - 2, rx - s * 6, y - 8, color);
                    drawSparkLine(graphics, rx, y + 2, rx + s * 6, y + 8, color);
                }
            }
            case 2 -> { // Egyptian solar rays.
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * 2.0D * i / 8.0D;
                    drawSparkLine(graphics, x + (int)(Math.cos(a) * 25), y + (int)(Math.sin(a) * 21),
                        x + (int)(Math.cos(a) * 32), y + (int)(Math.sin(a) * 27),
                        (i & 1) == 0 ? sigil.primary() : sigil.secondary());
                }
            }
            case 3 -> { // Japanese petals.
                int[][] p = {{-25,-17},{25,-17},{-25,17},{25,17}};
                for (int i = 0; i < p.length; i++)
                    fillDiamond(graphics, x + p[i][0], y + p[i][1], new int[] {1,3,5,3,1},
                        withAlpha((i & 1) == 0 ? sigil.primary() : sigil.secondary(), 205));
            }
            case 4 -> { // Slavic protective knot.
                drawSparkLine(graphics,x-30,y,x,y-27,sigil.primary());
                drawSparkLine(graphics,x,y-27,x+30,y,sigil.secondary());
                drawSparkLine(graphics,x+30,y,x,y+27,sigil.primary());
                drawSparkLine(graphics,x,y+27,x-30,y,sigil.secondary());
                drawSparkLine(graphics,x-16,y,x,y-14,sigil.secondary());
                drawSparkLine(graphics,x,y-14,x+16,y,sigil.primary());
                drawSparkLine(graphics,x+16,y,x,y+14,sigil.secondary());
                drawSparkLine(graphics,x,y+14,x-16,y,sigil.primary());
            }
            case 5 -> { // Celtic branches.
                drawSparkLine(graphics,x-30,y+16,x+30,y-16,sigil.primary());
                drawSparkLine(graphics,x-18,y+9,x-27,y-2,sigil.secondary());
                drawSparkLine(graphics,x-7,y+3,x-12,y-10,sigil.primary());
                drawSparkLine(graphics,x+8,y-4,x+13,y+9,sigil.secondary());
                drawSparkLine(graphics,x+19,y-10,x+28,y+1,sigil.primary());
            }
            case 6 -> { // Chinese dragon pearls.
                int drift=(int)Math.round(Math.sin(phase*0.7D)*4.0D);
                fillDiamond(graphics,x-29,y+drift-5,new int[]{2,5,7,5,2},withAlpha(sigil.secondary(),225));
                fillDiamond(graphics,x+29,y+drift+5,new int[]{2,5,7,5,2},withAlpha(sigil.primary(),225));
                drawSparkLine(graphics,x-25,y-13,x-17,y-20,sigil.primary());
                drawSparkLine(graphics,x+17,y+20,x+25,y+13,sigil.secondary());
            }
            case 7 -> { // Hindu mandala.
                for (int i=0;i<12;i++) {
                    double a=Math.PI*2.0D*i/12.0D+phase*0.08D;
                    drawSparkLine(graphics,x+(int)(Math.cos(a)*25),y+(int)(Math.sin(a)*21),
                        x+(int)(Math.cos(a)*31),y+(int)(Math.sin(a)*27),
                        i%3==0?sigil.secondary():sigil.primary());
                }
            }
            case 8 -> { // Aztec stepped feathers.
                for (int row=0;row<3;row++) {
                    int off=row*4, yy=row*5-5;
                    graphics.fill(x-31+off,y+yy,x-23+off,y+yy+2,withAlpha(sigil.primary(),205-row*25));
                    graphics.fill(x+23-off,y-yy,x+31-off,y-yy+2,withAlpha(sigil.secondary(),205-row*25));
                }
            }
            case 9 -> { // Mesopotamian constellation.
                int[][] star={{0,-31},{5,-8},{30,0},{5,8},{0,31},{-5,8},{-30,0},{-5,-8},{0,-31}};
                for(int i=0;i<star.length-1;i++)
                    drawSparkLine(graphics,x+star[i][0],y+star[i][1],x+star[i+1][0],y+star[i+1][1],
                        (i&1)==0?sigil.primary():sigil.secondary());
            }
            case 10 -> { // Polynesian waves and volcanic crest.
                drawSparkLine(graphics,x-30,y+9,x-20,y+4,sigil.primary());
                drawSparkLine(graphics,x-20,y+4,x-10,y+9,sigil.secondary());
                drawSparkLine(graphics,x-10,y+9,x,y+4,sigil.primary());
                drawSparkLine(graphics,x,y+4,x+10,y+9,sigil.secondary());
                drawSparkLine(graphics,x+10,y+9,x+20,y+4,sigil.primary());
                drawSparkLine(graphics,x+20,y+4,x+30,y+9,sigil.secondary());
                drawSparkLine(graphics,x-7,y-20,x,y-31,sigil.primary());
                drawSparkLine(graphics,x,y-31,x+7,y-20,sigil.secondary());
            }
            default -> { }
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    private static int blendColor(int first, int second, float amount) {
        float t = Math.max(0.0F, Math.min(1.0F, amount));
        int r = Math.round(((first >> 16) & 255) * (1.0F - t) + ((second >> 16) & 255) * t);
        int g = Math.round(((first >> 8) & 255) * (1.0F - t) + ((second >> 8) & 255) * t);
        int b = Math.round((first & 255) * (1.0F - t) + (second & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static void drawSparkLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int step = 0; step <= steps; step++) {
            double progress = steps == 0 ? 0.0D : (double) step / steps;
            int px = (int) Math.round(x1 + (x2 - x1) * progress);
            int py = (int) Math.round(y1 + (y2 - y1) * progress);
            graphics.fill(px, py, px + 2, py + 2, withAlpha(color, 210));
        }
    }

    private static int muted(int color) {
        int red = (color >> 16) & 255;
        int green = (color >> 8) & 255;
        int blue = color & 255;
        int grey = (red * 30 + green * 59 + blue * 11) / 100;
        red = (red + grey) / 2;
        green = (green + grey) / 2;
        blue = (blue + grey) / 2;
        return 0xFF000000 | ((red * 2 / 3) << 16) | ((green * 2 / 3) << 8) | (blue * 2 / 3);
    }

    private String prerequisiteName(Skill skill) {
        if (skill.prerequisite().isBlank()) return "не требуется";
        return SKILLS.stream()
            .filter(candidate -> candidate.id().equals(skill.prerequisite()))
            .map(Skill::name)
            .findFirst()
            .orElse(skill.prerequisite());
    }

    private String availabilityHint(Skill skill) {
        if (!serverStateLoaded) return "Получаем состояние с сервера…";
        if (unlockedNodes.contains(skill.id())) return "СОСТОЯНИЕ: ОТКРЫТО";
        if (selectedPatron.isBlank()) return "Сначала выбери бога-покровителя.";
        if (!skill.prerequisite().isBlank() && !unlockedNodes.contains(skill.prerequisite())) {
            Skill parent = SKILLS.stream().filter(node -> node.id().equals(skill.prerequisite()))
                .findFirst().orElse(null);
            return "Сначала открой: " + (parent == null ? skill.prerequisite() : parent.name());
        }
        if (playerPathLevel < skill.level()) return "Откроется на уровне пути " + skill.level() + ".";
        if (playerPoints < skill.cost()) return "Не хватает очков: нужно ещё "
            + (skill.cost() - playerPoints) + ".";
        if (availableNodes.contains(skill.id())) return "ДОСТУПНО: нажми на знак, чтобы открыть.";
        return "Сейчас недоступно. Проверь требования.";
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
        graphics.fill(left + 20, top + PAGE_H - 44, left + PAGE_W - 20, top + PAGE_H - 43, 0x997D5A34);
        String summary = !serverStateLoaded ? "ПОЛУЧАЕМ ДАННЫЕ ПРОГРЕССА…"
            : (trainingTab
                ? "XP ПОЛУЧЕНО " + trainingXpBank + "  •  ОЧКИ " + playerPoints + "/250"
                + "  •  СБРОСЫ " + freeSkillRefunds
                : "ОТКРЫТО " + unlockedNodes.size() + "/" + SKILLS.size()
                    + "  •  ОЧКИ " + playerPoints + "/250  •  СБРОСЫ " + freeSkillRefunds);
        graphics.drawCenteredString(font, font.plainSubstrByWidth(summary, PAGE_W - 36),
            width / 2, top + PAGE_H - 39, 0xFFB7A58A);

        int buttonY = top + PAGE_H - 24;
        drawInscribedButton(graphics, left + 12, buttonY, 104, 18,
            "‹  К АТЛАСУ", inside(mouseX, mouseY, left + 12, buttonY, 104, 18), 0xFF76502D);
        drawInscribedButton(graphics, left + 142, buttonY, 142, 18,
            "СБРОС ДРЕВА", inside(mouseX, mouseY, left + 142, buttonY, 142, 18), 0xFF9B6C3D);
        int invokeX = left + PAGE_W - 154;
        drawInscribedButton(graphics, invokeX, buttonY, 142, 18,
            "ПРИЗВАТЬ ДАР  ✦", inside(mouseX, mouseY, invokeX, buttonY, 142, 18), 0xFF98743A);
    }

    private void drawInscribedButton(GuiGraphics graphics, int x, int y, int w, int h,
                                     String label, boolean hovered, int accent) {
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF8C693D);
        graphics.fill(x, y, x + w, y + h, hovered ? 0xFFE3C17B : 0xFF9B773E);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, hovered ? 0xFF51432F : 0xFF201D25);
        graphics.fill(x + 4, y + 3, x + w - 4, y + 4, 0x55FFFFFF);
        graphics.fill(x + 5, y + h - 4, x + w - 5, y + h - 3, accent);
        graphics.drawCenteredString(font, label, x + w / 2, y + 6,
            hovered ? 0xFFFFFFFF : 0xFFFFE6B0);
    }

    private static void drawConnection(GuiGraphics graphics, int x1, int y1, int x2, int y2,
                                       int shadow, int highlight) {
        int dx = x2 - x1;
        int dy = y2 - y1;
        int bend = dx == 0 ? 20 : (int) Math.copySign(Math.min(24, Math.abs(dx) * 0.12D), dx);
        double c1x = x1 + dx / 3.0D + bend;
        double c1y = y1 + dy * 0.12D;
        double c2x = x1 + dx * 2.0D / 3.0D - bend;
        double c2y = y2 - dy * 0.12D;
        int steps = Math.max(36, Math.max(Math.abs(dx), Math.abs(dy)));
        for (int step = 0; step <= steps; step += 2) {
            double t = (double) step / steps;
            double inv = 1.0D - t;
            double x = inv * inv * inv * x1 + 3.0D * inv * inv * t * c1x
                + 3.0D * inv * t * t * c2x + t * t * t * x2;
            double y = inv * inv * inv * y1 + 3.0D * inv * inv * t * c1y
                + 3.0D * inv * t * t * c2y + t * t * t * y2;
            int px = (int) Math.round(x);
            int py = (int) Math.round(y);
            graphics.fill(px - 2, py - 2, px + 3, py + 3, shadow);
            graphics.fill(px - 1, py - 1, px + 2, py + 2, highlight);
            if (step % 6 == 0) graphics.fill(px, py, px + 1, py + 1, 0x66F4D9A0);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}