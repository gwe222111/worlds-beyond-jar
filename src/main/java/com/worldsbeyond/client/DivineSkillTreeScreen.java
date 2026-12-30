package com.worldsbeyond.client;

import com.worldsbeyond.core.DivineCatalog;
import com.worldsbeyond.core.DivineProgress;
import com.worldsbeyond.core.EternalTalesIntegration;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Atlas chapter for the server-authoritative 253-node Divine Path. */
public final class DivineSkillTreeScreen extends Screen {
    private record Skill(String id, String name, String branch, String detail,
                         int cost, int level, String prerequisite,
                         int x, int y, int color, String kind, String attributeId) {}

    private static final int PAGE_W = 700;
    private static final int PAGE_H = 476;
    private static final int PAGE_NODE_COUNT = 25;
    private static final int[] COLUMN_X = {66, 200, 334, 468, 602};
    private static final int FIRST_NODE_Y = 142;
    private static final int ROW_GAP = 54;

    private static final List<String> ATTRIBUTE_IDS = List.of(
        "strength", "physique", "agility", "intelligence",
        "memory", "charisma", "energy", "adventure"
    );
    private static final List<String> ATTRIBUTE_NAMES = List.of(
        "СИЛА", "ТЕЛОСЛОЖЕНИЕ", "ЛОВКОСТЬ", "ИНТЕЛЛЕКТ",
        "ПАМЯТЬ", "ХАРИЗМА", "ЭНЕРГИЯ", "АВАНТЮРИЗМ"
    );
    private static final List<String> ATTRIBUTE_EFFECTS = List.of(
        "Физический урон: до +11,88% в обычном бою и Epic Fight.",
        "Снижает получаемый урон до 11,88%.",
        "Урон Epic Fight: до +5,94%; усиливает мобильность.",
        "Урон заклинаний Iron's Spells: до +19,8%.",
        "Получение божественного XP: до +18%.",
        "Крупные награды благосклонности: до +15%.",
        "Снижает расход маны и перезарядку способности.",
        "Авантюризм 25/60/90 открывает Удачу I/II/III для более ценной добычи."
    );

    private static final List<Skill> SKILLS = createSkills();
    private static final int CATEGORY_ACTIVE = 0;
    private static final int CATEGORY_PASSIVE = 1;
    private static final int CATEGORY_ATTRIBUTES = 2;

    private int playerPathLevel = 1;
    private int playerPoints;
    private String selectedPatron = "";
    private String selectedPatronId = "";
    private Set<String> unlockedNodes = Set.of();
    private Set<String> availableNodes = Set.of();
    private boolean serverStateLoaded;
    private boolean trainingTab;
    private boolean eternalTalesTab;
    private EternalTalesIntegration.Snapshot eternalTalesSnapshot =
        EternalTalesIntegration.Snapshot.unavailable();
    private int currentPage;
    private int currentCategory = CATEGORY_PASSIVE;
    private int trainingXpBank;
    private int levelXpProgress;
    private int levelXpRequired;
    private int freeSkillRefunds;
    private List<Integer> attributeValues = List.of(0, 0, 0, 0, 0, 0, 0, 0);
    private List<Integer> attributeCosts = List.of(0, 0, 0, 0, 0, 0, 0, 0);

    private static List<Skill> createSkills() {
        List<Skill> nodes = new ArrayList<>(253);

        // Three active skills.
        add(nodes, "patron_awakening", "Пробуждение покровителя", "БОЖЕСТВЕННОЕ",
            "Открывает уникальную способность выбранного бога. Требует экипированный артефакт покровителя.", 10, 4, "combat_edge", 0xFFFFD36A, "ACTIVE", "");
        add(nodes, "divine_burst", "Божественный всплеск", "БОЙ",
            "Поражает ближайших врагов; сила зависит от ранга артефакта и Силы. Перезарядка сокращается Энергией.", 20, 120, "patron_awakening", 0xFFB65B45, "ACTIVE", "");
        add(nodes, "divine_ward", "Небесный барьер", "ЗАЩИТА",
            "Даёт поглощение, сопротивление, регенерацию и лечение. Перезарядка сокращается Энергией.", 30, 240, "divine_burst", 0xFF648C9A, "ACTIVE", "");

        // The original passive nodes keep their IDs for old world saves.
        add(nodes, "combat_edge", "Клинок покровителя", "БОЙ", "Урон в бою Epic Fight +8%", 1, 2, "", 0xFFB65B45, "PASSIVE", "");
        add(nodes, "combat_flow", "Поток битвы", "БОЙ", "Урон в бою Epic Fight ещё +7%", 1, 14, "combat_edge", 0xFFB65B45, "PASSIVE", "");
        add(nodes, "divine_guard", "Божественный заслон", "ЗАЩИТА", "Получаемый урон −8%", 1, 2, "", 0xFF648C9A, "PASSIVE", "");
        add(nodes, "unyielding_soul", "Несгибаемая душа", "ЗАЩИТА", "Получаемый урон ещё −7%", 2, 40, "divine_guard", 0xFF648C9A, "PASSIVE", "");
        add(nodes, "swift_step", "Шаг избранного", "ПУТЬ", "Периодическое ускорение", 1, 3, "", 0xFF70A66D, "PASSIVE", "");
        add(nodes, "wind_dancer", "Танец ветра", "ПУТЬ", "Усиление скорости и прыжка", 2, 30, "swift_step", 0xFF70A66D, "PASSIVE", "");
        add(nodes, "arcane_resonance", "Магический резонанс", "IRON'S SPELLS", "Синергия с Iron's Spells", 1, 2, "", 0xFF9875C2, "PASSIVE", "");
        add(nodes, "arcane_mastery", "Мастерство заклинаний", "IRON'S SPELLS", "Усиленный магический резонанс", 2, 34, "arcane_resonance", 0xFF9875C2, "PASSIVE", "");
        add(nodes, "vital_spark", "Искра жизни", "ВОССТАНОВЛЕНИЕ", "Периодическое восстановление", 1, 4, "", 0xFFB18A42, "PASSIVE", "");
        add(nodes, "divine_resonance", "Резонанс божества", "БОЖЕСТВЕННОЕ", "Увеличивает длительность и радиус умения", 2, 12, "patron_awakening", 0xFFFFD36A, "PASSIVE", "");
        add(nodes, "divine_mastery", "Мастерство божества", "БОЖЕСТВЕННОЕ", "Усиливает эффекты способности", 3, 36, "divine_resonance", 0xFFFFD36A, "PASSIVE", "");
        add(nodes, "divine_transcendence", "Божественное превосходство", "БОЖЕСТВЕННОЕ", "Сокращает перезарядку способности. Печать I: дополнительная ступень мастерства дара.", 4, 82, "divine_mastery", 0xFFFFD36A, "PASSIVE", "");
        add(nodes, "divine_avatar", "Аватар покровителя", "БОЖЕСТВЕННОЕ", "Максимальное усиление и исцеление", 6, 120, "divine_transcendence", 0xFFFFD36A, "PASSIVE", "");
        add(nodes, "warrior_heart", "Сердце воина", "БОЙ", "Физический урон +5%. Печать I: +2% урона элитным врагам.", 1, 8, "combat_edge", 0xFFB65B45, "PASSIVE", "");
        add(nodes, "predator_instinct", "Инстинкт хищника", "БОЙ", "+12% урона целям с 35% здоровья или меньше", 3, 44, "warrior_heart", 0xFFB65B45, "PASSIVE", "");
        add(nodes, "bastion_skin", "Кожа бастиона", "ЗАЩИТА", "Входящий урон дополнительно −5%. Печать I: снаряды наносят на 5% меньше урона.", 1, 10, "divine_guard", 0xFF648C9A, "PASSIVE", "");
        add(nodes, "last_stand", "Последний рубеж", "ЗАЩИТА", "При здоровье ниже 30% входящий урон −12%", 3, 58, "bastion_skin", 0xFF648C9A, "PASSIVE", "");
        add(nodes, "pathfinder_stride", "Шаг следопыта", "ПУТЬ", "Защита от падения при длительном падении. Печать I: дополнительная скорость +0,5%.", 1, 10, "swift_step", 0xFF70A66D, "PASSIVE", "");
        add(nodes, "evasive_instinct", "Инстинкт уклонения", "ПУТЬ", "Во время бега входящий урон −6%", 3, 48, "pathfinder_stride", 0xFF70A66D, "PASSIVE", "");
        add(nodes, "arcane_efficiency", "Тайна экономии маны", "IRON'S SPELLS", "Стоимость заклинаний ещё −5%. Печать I: усиливает резонанс после заклинаний.", 2, 16, "arcane_resonance", 0xFF9875C2, "PASSIVE", "");
        add(nodes, "spell_echo", "Эхо заклинаний", "IRON'S SPELLS", "Урон заклинаний +8%", 3, 62, "arcane_efficiency", 0xFF9875C2, "PASSIVE", "");
        add(nodes, "vital_surge", "Живительный поток", "ВОССТАНОВЛЕНИЕ", "Усиленная регенерация", 2, 18, "vital_spark", 0xFFB18A42, "PASSIVE", "");
        add(nodes, "sanctuary_pulse", "Пульс святилища", "ВОССТАНОВЛЕНИЕ", "Поглощение урона ниже 50% здоровья. Печать I: дополнительное восстановление.", 4, 72, "vital_surge", 0xFFB18A42, "PASSIVE", "");
        add(nodes, "divine_bounty", "Божественная щедрость", "БОЖЕСТВЕННОЕ", "Крупные награды благосклонности +10%", 2, 28, "divine_resonance", 0xFFFFD36A, "PASSIVE", "");
        add(nodes, "celestial_reserve", "Небесный резерв", "БОЖЕСТВЕННОЕ", "Перезарядка способности покровителя −5%. Печать II: длительность и радиус дара.", 5, 129, "divine_avatar", 0xFFFFD36A, "PASSIVE", "");

        String[][] passiveNames = {
            {"Решимость клинка", "Кровь титана", "Жажда победы", "Идеальный удар", "Охотничий азарт", "Последний выпад"},
            {"Крепость духа", "Стальная кожа", "Несокрушимость", "Щит хранителя", "Оплот жизни", "Вечная стойкость"},
            {"Лёгкая поступь", "Порыв ветра", "Быстрая реакция", "Тихий след", "Грация странника", "Молниеносный шаг"},
            {"Поток маны", "Знание рун", "Сила заклинаний", "Магический запас", "Точный расчёт", "Арканная вспышка"},
            {"Живое сердце", "Глубокое дыхание", "Восстановление сил", "Целебный покой", "Второе дыхание", "Источник жизни"},
            {"Божественная искра", "Благословенный путь", "Воля покровителя", "Небесный резонанс", "Звёздная удача"}
        };
        String[] branches = {"БОЙ", "ЗАЩИТА", "ПУТЬ", "IRON'S SPELLS", "ВОССТАНОВЛЕНИЕ", "БОЖЕСТВЕННОЕ"};
        int[] colors = {0xFFB65B45, 0xFF648C9A, 0xFF70A66D, 0xFF9875C2, 0xFFB18A42, 0xFFFFD36A};
        String[] roots = {"warrior_heart", "bastion_skin", "pathfinder_stride",
            "arcane_efficiency", "vital_surge", "divine_avatar"};
        String[] branchIds = {"combat", "defense", "mobility", "magic", "recovery", "divine"};
        for (int branch = 0; branch < passiveNames.length; branch++) {
            String previous = roots[branch];
            for (int rank = 0; rank < passiveNames[branch].length; rank++) {
                String id = "passive_" + branchIds[branch] + "_"
                    + String.format(java.util.Locale.ROOT, "%02d", rank + 1);
                int level = passiveNames[branch].length == 1 ? 35
                    : 35 + rank * (364 - 35) / (passiveNames[branch].length - 1);
                add(nodes, id, passiveNames[branch][rank], branches[branch],
                    passiveBranchEffect(branch, rank + 1),
                    2, level, previous, colors[branch], "PASSIVE", "");
                previous = id;
            }
        }

        int[] counts = {24, 24, 24, 24, 24, 24, 23, 23};
        String[] attributeIds = {"strength", "physique", "agility", "intelligence", "memory", "charisma", "energy", "adventure"};
        String[] attributeNames = {"СИЛА", "ТЕЛОСЛОЖЕНИЕ", "ЛОВКОСТЬ", "ИНТЕЛЛЕКТ", "ПАМЯТЬ", "ХАРИЗМА", "ЭНЕРГИЯ", "АВАНТЮРИЗМ"};
        for (int attribute = 0; attribute < attributeIds.length; attribute++) {
            String previous = "";
            for (int rank = 1; rank <= counts[attribute]; rank++) {
                String id = "attribute_" + attributeIds[attribute] + "_"
                    + String.format(java.util.Locale.ROOT, "%02d", rank);
                int level = 1 + (rank - 1) * (364 - 1) / (counts[attribute] - 1);
                add(nodes, id, attributeNames[attribute] + " +" + rank, "ХАРАКТЕРИСТИКИ",
                    "Постоянно повышает " + attributeNames[attribute] + " на 1",
                    1, level, previous, 0xFFB88A4D, "ATTRIBUTE", attributeIds[attribute]);
                previous = id;
            }
        }

        if (nodes.size() != 253) {
            throw new IllegalStateException("Expected 253 Divine Path nodes, got " + nodes.size());
        }
        return List.copyOf(nodes);
    }

    private static int passiveBranchBaseRanks(int branch) {
        return switch (branch) {
            case 0, 1, 2, 3 -> 4;
            case 4 -> 3;
            default -> 6;
        };
    }

    private static int passiveBranchTotalRanks(int branch) {
        return switch (branch) {
            case 0, 1, 2, 3 -> 10;
            case 4 -> 9;
            default -> 11;
        };
    }

    private static String passiveBranchEffect(int branch, int additionalRank) {
        int totalRank = passiveBranchBaseRanks(branch) + additionalRank;
        String effect = switch (branch) {
            case 0 -> "+1% физического урона за ранг (до +10%)";
            case 1 -> "−0,8% входящего урона за ранг (до −8%)";
            case 2 -> "+0,5% скорости за ранг (до +5%)";
            case 3 -> "+1% урона заклинаний и −1% маны за ранг";
            case 4 -> "+0,05 здоровья каждые 5 секунд за ранг (до +0,45)";
            default -> "−1% перезарядки дара и рост его силы";
        };
        String seal = totalRank == 6 ? passiveBranchSeal(branch, 2)
            : totalRank == 9 ? passiveBranchSeal(branch, 3) : "";
        return "Ранг " + totalRank + "/" + passiveBranchTotalRanks(branch)
            + ": " + effect + seal;
    }

    private static String passiveBranchSeal(int branch, int seal) {
        return switch (branch) {
            case 0 -> seal == 2 ? " ПЕЧАТЬ II: +3% урона раненым противникам."
                : " ПЕЧАТЬ III: +3% урона боссам.";
            case 1 -> seal == 2 ? " ПЕЧАТЬ II: урон от боссов снижается ещё на 5%."
                : " ПЕЧАТЬ III: экстренный барьер ниже 30% здоровья (60 сек. перезарядка).";
            case 2 -> seal == 2 ? " ПЕЧАТЬ II: дополнительная скорость +1%."
                : " ПЕЧАТЬ III: дополнительная скорость +1,5%.";
            case 3 -> seal == 2 ? " ПЕЧАТЬ II: регенерация после сотворения заклинаний."
                : " ПЕЧАТЬ III: сокращает интервал магического резонанса.";
            case 4 -> seal == 2 ? " ПЕЧАТЬ II: очищает часть негативных эффектов при низком здоровье."
                : " ПЕЧАТЬ III: исцеляет союзников поблизости.";
            default -> seal == 2 ? " ПЕЧАТЬ II: увеличивает длительность и радиус дара."
                : " ПЕЧАТЬ III: высшая ступень усиления дара покровителя.";
        };
    }

    private static void add(List<Skill> nodes, String id, String name, String branch, String detail,
                            int cost, int level, String prerequisite, int color,
                            String kind, String attributeId) {
        nodes.add(new Skill(id, name, branch, detail, cost, level, prerequisite,
            0, 0, color, kind, attributeId));
    }

    private List<Skill> filteredSkills() {
        return SKILLS.stream().filter(skill -> switch (currentCategory) {
            case CATEGORY_ACTIVE -> skill.kind().equals("ACTIVE");
            case CATEGORY_PASSIVE -> skill.kind().equals("PASSIVE");
            default -> skill.kind().equals("ATTRIBUTE");
        }).toList();
    }

    private int pageCount() {
        return Math.max(1, (filteredSkills().size() + PAGE_NODE_COUNT - 1) / PAGE_NODE_COUNT);
    }

    private String categoryName() {
        return switch (currentCategory) {
            case CATEGORY_ACTIVE -> "АКТИВНЫЕ НАВЫКИ";
            case CATEGORY_PASSIVE -> "ПАССИВНЫЕ НАВЫКИ";
            default -> "ПРИРОСТ ХАРАКТЕРИСТИК";
        };
    }

    private List<Skill> visibleSkills() {
        List<Skill> filtered = filteredSkills();
        int safePage = Math.max(0, Math.min(currentPage, pageCount() - 1));
        int start = safePage * PAGE_NODE_COUNT;
        int end = Math.min(filtered.size(), start + PAGE_NODE_COUNT);
        List<Skill> visible = new ArrayList<>(Math.max(0, end - start));
        for (int i = start; i < end; i++) {
            Skill source = filtered.get(i);
            int local = i - start;
            visible.add(new Skill(source.id(), source.name(), source.branch(), source.detail(),
                source.cost(), source.level(), source.prerequisite(), local % 5, local / 5,
                source.color(), source.kind(), source.attributeId()));
        }
        return visible;
    }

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

    /** Backward-compatible state hook for older callers. */
    public static void updateServerState(int pathLevel, int points, String patronName,
                                         List<String> unlocked, List<String> available) {
        updateServerState(pathLevel, points, "", patronName, unlocked, available,
            0, 0, 0, 0, List.of(0, 0, 0, 0, 0, 0, 0, 0),
            List.of(0, 0, 0, 0, 0, 0, 0, 0), EternalTalesIntegration.Snapshot.unavailable());
    }

    public static void updateServerState(int pathLevel, int points, String patronId, String patronName,
                                         List<String> unlocked, List<String> available) {
        updateServerState(pathLevel, points, patronId, patronName, unlocked, available,
            0, 0, 0, 0, List.of(0, 0, 0, 0, 0, 0, 0, 0),
            List.of(0, 0, 0, 0, 0, 0, 0, 0), EternalTalesIntegration.Snapshot.unavailable());
    }

    /** Full server snapshot: XP reserve, training bar, refunds, and eight attribute prices. */
    public static void updateServerState(int pathLevel, int points, String patronId, String patronName,
                                         List<String> unlocked, List<String> available,
                                         int trainingXp, int levelProgressXp, int levelRequiredXp,
                                         int skillRefunds, List<Integer> attributeValues,
                                         List<Integer> attributeCosts) {
        updateServerState(pathLevel, points, patronId, patronName, unlocked, available,
            trainingXp, levelProgressXp, levelRequiredXp, skillRefunds, attributeValues,
            attributeCosts, EternalTalesIntegration.Snapshot.unavailable());
    }

    public static void updateServerState(int pathLevel, int points, String patronId, String patronName,
                                         List<String> unlocked, List<String> available,
                                         int trainingXp, int levelProgressXp, int levelRequiredXp,
                                         int skillRefunds, List<Integer> attributeValues,
                                         List<Integer> attributeCosts,
                                         EternalTalesIntegration.Snapshot eternalTalesSnapshot) {
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof DivineSkillTreeScreen screen) {
            screen.playerPathLevel = Math.max(1, Math.min(364, pathLevel));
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
            screen.eternalTalesSnapshot = eternalTalesSnapshot == null
                ? EternalTalesIntegration.Snapshot.unavailable() : eternalTalesSnapshot;
            screen.serverStateLoaded = true;
        }
    }

    private void sendCommand(String command) {
        if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.sendCommand(command);
        }
    }

    private Skill skillAt(double mouseX, double mouseY, int left, int top) {
        for (Skill skill : visibleSkills()) {
            int nodeX = left + COLUMN_X[skill.x()];
            int nodeY = top + FIRST_NODE_Y + skill.y() * ROW_GAP;
            if (mouseX >= nodeX - 18 && mouseX <= nodeX + 18
                && mouseY >= nodeY - 18 && mouseY <= nodeY + 34) return skill;
        }
        return null;
    }

    private int attributeAt(double mouseX, double mouseY, int left, int top) {
        for (int i = 0; i < ATTRIBUTE_IDS.size(); i++) {
            int x = left + 18 + (i % 4) * 121;
            int y = top + 110 + (i / 4) * 87;
            if (inside(mouseX, mouseY, x, y, 113, 78)) return i;
        }
        return -1;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int left = width / 2 - PAGE_W / 2;
            int top = height / 2 - PAGE_H / 2;
            int tabY = top + 72;
            if (inside(mouseX, mouseY, left + 18, tabY, 120, 18)) {
                trainingTab = true;
                eternalTalesTab = false;
                return true;
            }
            if (inside(mouseX, mouseY, left + 148, tabY, 120, 18)) {
                trainingTab = false;
                eternalTalesTab = false;
                return true;
            }
            if (inside(mouseX, mouseY, left + 278, tabY, 132, 18)) {
                trainingTab = false;
                eternalTalesTab = true;
                return true;
            }

            int categoryY = tabY + 24;
            if (!trainingTab && !eternalTalesTab
                && inside(mouseX, mouseY, left + 286, categoryY, 82, 18)) {
                currentCategory = CATEGORY_ACTIVE;
                currentPage = 0;
                return true;
            }
            if (!trainingTab && !eternalTalesTab && inside(mouseX, mouseY, left + 372, categoryY, 92, 18)) {
                currentCategory = CATEGORY_PASSIVE;
                currentPage = 0;
                return true;
            }
            if (!trainingTab && !eternalTalesTab && inside(mouseX, mouseY, left + 468, categoryY, 98, 18)) {
                currentCategory = CATEGORY_ATTRIBUTES;
                currentPage = 0;
                return true;
            }
            if (!trainingTab && !eternalTalesTab && inside(mouseX, mouseY, left + 574, categoryY, 34, 18)) {
                currentPage = Math.max(0, currentPage - 1);
                return true;
            }
            if (!trainingTab && !eternalTalesTab && inside(mouseX, mouseY, left + 612, categoryY, 34, 18)) {
                currentPage = Math.min(pageCount() - 1, currentPage + 1);
                return true;
            }

            int buttonY = top + PAGE_H - 24;
            if (inside(mouseX, mouseY, left + 12, buttonY, 104, 18)) {
                AtlasSession.returnToAtlas();
                return true;
            }
            if (!eternalTalesTab && inside(mouseX, mouseY, left + 142, buttonY, 142, 18)) {
                sendCommand("worldsbeyond skills refund");
                return true;
            }
            if (!trainingTab && !eternalTalesTab) {
                int activeX = left + PAGE_W - 300;
                if (inside(mouseX, mouseY, activeX, buttonY, 88, 18)) {
                    sendCommand("worldsbeyond skills invoke patron_awakening");
                    return true;
                }
                if (inside(mouseX, mouseY, activeX + 96, buttonY, 88, 18)) {
                    sendCommand("worldsbeyond skills invoke divine_burst");
                    return true;
                }
                if (inside(mouseX, mouseY, activeX + 192, buttonY, 88, 18)) {
                    sendCommand("worldsbeyond skills invoke divine_ward");
                    return true;
                }
            }

            if (trainingTab) {
                int selected = attributeAt(mouseX, mouseY, left, top);
                if (selected >= 0) {
                    sendCommand("worldsbeyond divine train " + ATTRIBUTE_IDS.get(selected));
                    return true;
                }
            } else {
                Skill selected = skillAt(mouseX, mouseY, left, top);
                if (selected != null) {
                    if (availableNodes.contains(selected.id())) sendCommand("worldsbeyond skills unlock " + selected.id());
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
        } else if (eternalTalesTab) {
            drawEternalTalesCards(graphics, left, top);
        } else {
            drawConnections(graphics, left, top);
            hoveredSkill = skillAt(mouseX, mouseY, left, top);
            for (Skill skill : visibleSkills()) {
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
                Component.literal(switch (hoveredSkill.kind()) {
                    case "ACTIVE" -> "ТИП: АКТИВНЫЙ НАВЫК";
                    case "PASSIVE" -> "ТИП: ПАССИВНЫЙ НАВЫК — работает автоматически";
                    default -> "ТИП: ПРИРОСТ ХАРАКТЕРИСТИКИ — постоянное +1";
                }).getVisualOrderText(),
                Component.literal("Направление: " + hoveredSkill.branch()).getVisualOrderText(),
                Component.literal(hoveredSkill.kind().equals("PASSIVE")
                    ? masteryProgressText(hoveredSkill)
                    : "Пассивные печати открываются за каждые 3 узла ветви.").getVisualOrderText(),
                Component.literal("Цена: " + hoveredSkill.cost() + " очков").getVisualOrderText(),
                Component.literal("Требуемый уровень пути: " + hoveredSkill.level()).getVisualOrderText(),
                Component.literal(hoveredSkill.prerequisite().isBlank()
                    ? "Предыдущий узел: не требуется"
                    : "Предыдущий узел: " + hoveredSkill.prerequisite()).getVisualOrderText(),
                Component.literal(availabilityHint(hoveredSkill)).getVisualOrderText(),
                Component.literal("ЛКМ — открыть узел").getVisualOrderText()
            ), mouseX, mouseY);
        } else if (hoveredAttribute >= 0) {
            int value = attributeValues.get(hoveredAttribute);
            int cost = attributeCosts.get(hoveredAttribute);
            graphics.renderTooltip(font, List.of(
                Component.literal(ATTRIBUTE_NAMES.get(hoveredAttribute)).getVisualOrderText(),
                Component.literal("Уровень характеристики: " + value + "/99").getVisualOrderText(),
                Component.literal(value >= 99 ? "Достигнут максимум" : "Следующее вложение: " + cost + " очков").getVisualOrderText(),
                Component.literal(ATTRIBUTE_EFFECTS.get(hoveredAttribute)).getVisualOrderText(),
                Component.literal("Всего получено божественного XP: " + trainingXpBank).getVisualOrderText(),
                Component.literal("ЛКМ — повысить характеристику").getVisualOrderText()
            ), mouseX, mouseY);
        }
    }

    private String masteryProgressText(Skill skill) {
        int ranks = (int) SKILLS.stream()
            .filter(candidate -> candidate.kind().equals("PASSIVE")
                && candidate.branch().equals(skill.branch())
                && unlockedNodes.contains(candidate.id()))
            .count();
        int seals = Math.min(3, ranks / 3);
        if (seals >= 3) return "Печати мастерства: 3/3 • специализация полностью раскрыта.";
        return "Печати мастерства: " + seals + "/3 • открыто пассивных рангов: " + ranks
            + " • следующая печать на " + ((seals + 1) * 3) + "-м ранге.";
    }

    private String availabilityHint(Skill skill) {
        if (!serverStateLoaded) return "Получаем состояние с сервера…";
        if (unlockedNodes.contains(skill.id())) return "СОСТОЯНИЕ: ОТКРЫТО";
        if (skill.kind().equals("ATTRIBUTE")) {
            int index = ATTRIBUTE_IDS.indexOf(skill.attributeId());
            if (index >= 0 && attributeValues.get(index) >= 99) return "Характеристика уже достигла максимума 99.";
        }
        if (selectedPatron.isBlank()) return "Сначала выбери бога-покровителя.";
        if (!skill.prerequisite().isBlank() && !unlockedNodes.contains(skill.prerequisite())) {
            return "Сначала открой предыдущий узел: " + skill.prerequisite();
        }
        if (playerPathLevel < skill.level()) return "Откроется на уровне пути " + skill.level() + ".";
        if (playerPoints < skill.cost()) return "Не хватает очков: нужно ещё " + (skill.cost() - playerPoints) + ".";
        if (availableNodes.contains(skill.id())) return "ДОСТУПНО: нажми на знак, чтобы открыть.";
        return "Сейчас недоступно. Проверь требования.";
    }


    private static String focusDisplayName(DivineCatalog.Focus focus) {
        return switch (focus) {
            case COMBAT -> "БОЕВОЙ"; case MAGIC -> "МАГИЧЕСКИЙ";
            case DEFENSE -> "ЗАЩИТНЫЙ"; case RECOVERY -> "ВОССТАНОВЛЕНИЕ";
            case EXPLORATION -> "ИССЛЕДОВАНИЕ"; case ELEMENTAL -> "СТИХИИ";
            case BALANCED -> "РАВНОВЕСИЕ";
        };
    }

    private static String focusBonusDescription(DivineCatalog.Focus focus) {
        return switch (focus) {
            case COMBAT -> "+0,8% физического урона за каждую ступень";
            case MAGIC -> "+1,2% урона заклинаний за каждую ступень";
            case DEFENSE -> "−0,75% получаемого урона за каждую ступень";
            case RECOVERY -> "+0,08 здоровья каждые 5 секунд за ступень";
            case EXPLORATION -> "+0,6% скорости передвижения за ступень";
            case ELEMENTAL -> "+1,2% силы дара, +0,18 радиуса и +20 тиков за ступень";
            case BALANCED -> "+0,4% урона и −0,25% входящего урона за ступень";
        };
    }

    private void drawParchment(GuiGraphics graphics, int left, int top) {
        graphics.fill(left - 5, top - 4, left + PAGE_W + 5, top + PAGE_H + 6, 0xDD050609);
        graphics.fill(left - 3, top - 3, left + PAGE_W + 3, top + PAGE_H + 3, 0xFF17151A);
        graphics.fill(left - 1, top - 1, left + PAGE_W + 1, top + PAGE_H + 1, 0xFF8C693D);
        graphics.fill(left + 2, top + 2, left + PAGE_W - 2, top + PAGE_H - 2, 0xFF111116);
        graphics.fill(left + 6, top + 6, left + PAGE_W - 6, top + PAGE_H - 6, 0xFF15141A);
        graphics.fill(left + 8, top + 8, left + PAGE_W - 8, top + 9, 0xFF8C693D);
        graphics.fill(left + 8, top + PAGE_H - 9, left + PAGE_W - 8, top + PAGE_H - 8, 0xFF8C693D);
        graphics.fill(left + 8, top + 8, left + 9, top + PAGE_H - 8, 0xFF8C693D);
        graphics.fill(left + PAGE_W - 9, top + 8, left + PAGE_W - 8, top + PAGE_H - 8, 0xFF8C693D);
        for (int i = 0; i < 54; i++) {
            int x = left + 15 + (i * 73 + i * i * 11) % (PAGE_W - 30);
            int y = top + 15 + (i * 47 + i * i * 7) % (PAGE_H - 30);
            graphics.fill(x, y, x + (i % 4 == 0 ? 3 : 1), y + 1,
                i % 3 == 0 ? 0x337F6845 : 0x228D9AB8);
        }
        int[] cornerX = {left + 13, left + PAGE_W - 16};
        int[] cornerY = {top + 13, top + PAGE_H - 16};
        for (int x : cornerX) for (int y : cornerY) {
            graphics.fill(x - 2, y - 2, x + 3, y + 3, 0xFF76502D);
            graphics.fill(x - 1, y - 1, x + 2, y + 2, 0xFFFFD98A);
        }
    }

    private void drawHeader(GuiGraphics graphics, int left, int top) {
        graphics.fill(left + 13, top + 13, left + PAGE_W - 13, top + 42, 0xFF201D25);
        graphics.fill(left + 16, top + 16, left + PAGE_W - 16, top + 17, 0xFFB68A4E);
        graphics.fill(left + 16, top + 38, left + PAGE_W - 16, top + 39, 0xFFB68A4E);
        graphics.drawCenteredString(font, "✦  АТЛАС БОЖЕСТВЕННЫХ НАВЫКОВ  ✦",
            width / 2, top + 22, 0xFFFFE6B0);
        String progress = !serverStateLoaded ? "СИНХРОНИЗАЦИЯ С ХРАНИТЕЛЕМ АТЛАСА…"
            : DivineProgress.pathStage(playerPathLevel).name() + "  •  " + selectedPatron
                + "  •  ПУТЬ " + playerPathLevel + "/364"
                + "  •  ОЧКИ " + playerPoints + "/729";
        graphics.drawCenteredString(font, font.plainSubstrByWidth(progress, PAGE_W - 48),
            width / 2, top + 48, 0xFFB7A58A);
    }

    private void drawTabs(GuiGraphics graphics, int left, int top) {
        int y = top + 72;
        drawInscribedButton(graphics, left + 18, y, 120, 18,
            "ХАРАКТЕРИСТИКИ", trainingTab, 0xFF8A6A39);
        drawInscribedButton(graphics, left + 148, y, 120, 18,
            "ДРЕВО НАВЫКОВ", !trainingTab && !eternalTalesTab, 0xFF98743A);
        drawInscribedButton(graphics, left + 278, y, 132, 18,
            "ДИСЦИПЛИНЫ ET", eternalTalesTab, 0xFF9B8752);
        if (!trainingTab && !eternalTalesTab) {
            int categoryY = y + 24;
            drawInscribedButton(graphics, left + 286, categoryY, 82, 18, "АКТИВ. 3", currentCategory == CATEGORY_ACTIVE, 0xFFC49A58);
            drawInscribedButton(graphics, left + 372, categoryY, 92, 18, "ПАССИВ. 60", currentCategory == CATEGORY_PASSIVE, 0xFF70A66D);
            drawInscribedButton(graphics, left + 468, categoryY, 98, 18, "ХАР-КИ 190", currentCategory == CATEGORY_ATTRIBUTES, 0xFFB88A4D);
            drawInscribedButton(graphics, left + 574, categoryY, 34, 18, "‹", currentPage > 0, 0xFF8A6A39);
            drawInscribedButton(graphics, left + 612, categoryY, 34, 18, "›", currentPage < pageCount() - 1, 0xFF8A6A39);
            graphics.drawString(font, (currentPage + 1) + "/" + pageCount(),
                left + 650, categoryY + 5, 0xFFB7A58A);
        }
    }

    private void drawTrainingCards(GuiGraphics graphics, int left, int top, int hovered) {
        if (!serverStateLoaded) {
            graphics.drawCenteredString(font, "ПОЛУЧАЕМ ДАННЫЕ ТРЕНИРОВКИ…",
                width / 2, top + 170, 0xFF76502D);
            return;
        }
        for (int i = 0; i < ATTRIBUTE_IDS.size(); i++) {
            int x = left + 18 + (i % 4) * 121;
            int y = top + 110 + (i / 4) * 87;
            boolean selected = i == hovered;
            int value = attributeValues.get(i);
            int cost = attributeCosts.get(i);
            int accent = 0xFFB88A4D + (i % 3) * 0x00090909;
            graphics.fill(x - 1, y - 1, x + 114, y + 79, 0xFF080A10);
            graphics.fill(x, y, x + 113, y + 78, selected ? 0xFFFFD98A : 0xFF79603B);
            graphics.fill(x + 2, y + 2, x + 111, y + 76, selected ? 0xFF343541 : 0xFF1C202A);
            graphics.fill(x + 5, y + 5, x + 108, y + 6, accent);
            graphics.drawCenteredString(font, ATTRIBUTE_NAMES.get(i), x + 56, y + 13, 0xFFFFE6B0);
            graphics.drawCenteredString(font, "УРОВЕНЬ " + value + "/99", x + 56, y + 31, 0xFFD5D7E0);
            graphics.drawCenteredString(font, value >= 99 ? "МАКСИМУМ" : cost + " ОЧ.",
                x + 56, y + 48, value >= 99 ? 0xFF9EE3A8 : 0xFFFFD27A);
            graphics.drawCenteredString(font, value >= 99 ? "Уже развито" : "НАЖМИ ДЛЯ ТРЕНИРОВКИ",
                x + 56, y + 63, 0xFFB7A58A);
            int barWidth = 97 * value / 99;
            graphics.fill(x + 8, y + 72, x + 105, y + 74, 0xFF414653);
            if (barWidth > 0) graphics.fill(x + 8, y + 72, x + 8 + barWidth, y + 74, accent);
        }

        String levelText = playerPathLevel >= 364 ? "МАКСИМАЛЬНЫЙ УРОВЕНЬ ПУТИ"
            : "ПРОГРЕСС УРОВНЯ: " + levelXpProgress + " / " + levelXpRequired + " XP";
        graphics.drawCenteredString(font, levelText, width / 2, top + 287, 0xFFFFE6B0);
        int barX = left + 32, barY = top + 302, barW = PAGE_W - 64;
        graphics.fill(barX, barY, barX + barW, barY + 7, 0xFF080A10);
        graphics.fill(barX + 1, barY + 1, barX + barW - 1, barY + 6, 0xFF343A47);
        if (levelXpRequired > 0) {
            int filled = Math.max(0, Math.min(barW - 2, (barW - 2) * levelXpProgress / levelXpRequired));
            if (filled > 0) graphics.fill(barX + 1, barY + 1, barX + 1 + filled, barY + 6, 0xFFD0A45D);
        }
        DivineProgress.PathStage stage = DivineProgress.pathStage(playerPathLevel);
        int focusRank = DivineProgress.patronFocusRank(playerPathLevel);
        int nextStage = DivineProgress.nextPathStageLevel(playerPathLevel);
        graphics.drawCenteredString(font, stage.name() + "  •  СТУПЕНЬ "
            + (stage.index() + 1) + "/7  •  УСИЛЕНИЕ " + focusRank + "/6",
            width / 2, top + 314, 0xFFFFD98A);
        String nextStageText = nextStage > 0
            ? "Следующая ступень: уровень " + nextStage
            : "Достигнута последняя ступень Божественного пути.";
        graphics.drawCenteredString(font, nextStageText,
            width / 2, top + 327, 0xFFB7A58A);
        DivineCatalog.Deity deity = DivineCatalog.byId(selectedPatronId);
        if (deity != null) {
            graphics.drawCenteredString(font, "ФОКУС ПОКРОВИТЕЛЯ: " + focusDisplayName(deity.focus()),
                width / 2, top + 340, 0xFFD8C39C);
            graphics.drawCenteredString(font, focusBonusDescription(deity.focus()),
                width / 2, top + 353, 0xFF9C927E);
        }
    }

    private void drawEternalTalesCards(GuiGraphics graphics, int left, int top) {
        EternalTalesIntegration.Snapshot snapshot = eternalTalesSnapshot;
        if (!snapshot.installed()) {
            graphics.drawCenteredString(font, "ETERNAL TALES НЕ УСТАНОВЛЕН",
                width / 2, top + 190, 0xFF9C7650);
            graphics.drawCenteredString(font, "Страница включится автоматически после установки мода.",
                width / 2, top + 208, 0xFF786A54);
            return;
        }
        if (!snapshot.capabilityAvailable() || snapshot.disciplines().size() != 10) {
            graphics.drawCenteredString(font, "ОЖИДАЕМ ДАННЫЕ ДИСЦИПЛИН ETERNAL TALES…",
                width / 2, top + 190, 0xFF9C7650);
            graphics.drawCenteredString(font, "Проверь, что мод загружен и данные игрока синхронизированы.",
                width / 2, top + 208, 0xFF786A54);
            return;
        }

        String level = formatEtNumber(snapshot.playerLevel());
        String skills = formatEtNumber(snapshot.skillPoints());
        String progress = snapshot.levelPointsNeeded() > 0.0D
            ? formatEtNumber(snapshot.levelPoints()) + "/" + formatEtNumber(snapshot.levelPointsNeeded())
            : formatEtNumber(snapshot.levelPoints());
        graphics.drawCenteredString(font, "ОБЩИЙ УРОВЕНЬ ET " + level
            + "   •   ОЧКИ НАВЫКОВ " + skills + "   •   ПРОГРЕСС " + progress,
            width / 2, top + 111, 0xFF75542F);

        for (int i = 0; i < snapshot.disciplines().size(); i++) {
            EternalTalesIntegration.DisciplineSnapshot discipline = snapshot.disciplines().get(i);
            int column = i % 5;
            int row = i / 5;
            int x = left + 18 + column * 132;
            int y = top + 128 + row * 98;
            int w = 126;
            int h = 88;
            int accent = switch (discipline.id()) {
                case "digging", "archaeology" -> 0xFFB98A4B;
                case "fishing", "catching" -> 0xFF5C9CB1;
                case "growing" -> 0xFF78995A;
                case "sorcery" -> 0xFF9875C2;
                case "fear", "slaying" -> 0xFFB65B45;
                case "speech" -> 0xFFC4A76A;
                case "archery" -> 0xFF9A865C;
                default -> 0xFF9A865C;
            };
            graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF080A10);
            graphics.fill(x, y, x + w, y + h, 0xFF79603B);
            graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF1C202A);
            graphics.fill(x + 5, y + 5, x + w - 5, y + 6, accent);
            graphics.drawCenteredString(font, discipline.name(), x + w / 2, y + 13, 0xFFFFE6B0);
            graphics.drawCenteredString(font, "УРОВЕНЬ " + formatEtNumber(discipline.level()),
                x + w / 2, y + 31, 0xFFD5D7E0);
            String barText = discipline.pointsNeeded() > 0.0D
                ? formatEtNumber(discipline.points()) + " / " + formatEtNumber(discipline.pointsNeeded())
                : formatEtNumber(discipline.points());
            graphics.drawCenteredString(font, barText, x + w / 2, y + 49, 0xFFFFD27A);
            int barWidth = discipline.pointsNeeded() <= 0.0D ? 0
                : (int) Math.round(100.0D * Math.max(0.0D,
                    Math.min(1.0D, discipline.points() / discipline.pointsNeeded())));
            graphics.fill(x + 13, y + 70, x + 113, y + 74, 0xFF414653);
            if (barWidth > 0) graphics.fill(x + 13, y + 70, x + 13 + barWidth, y + 74, accent);
            graphics.drawCenteredString(font, "МАСТЕРСТВО В ПУТИ", x + w / 2, y + 78, 0xFFB7A58A);
        }
        graphics.drawCenteredString(font, "Каждые 10 суммарных рангов дисциплин дают XP Божественного пути.",
            width / 2, top + 333, 0xFF9C927E);
        graphics.drawCenteredString(font, "Родные уровни и очки Eternal Tales сохраняются и не изменяются.",
            width / 2, top + 347, 0xFF9C927E);
    }

    private static String formatEtNumber(double value) {
        if (!Double.isFinite(value)) return "0";
        double safe = Math.max(0.0D, Math.min(value, 1_000_000_000.0D));
        if (Math.abs(safe - Math.rint(safe)) < 0.0001D) return Long.toString(Math.round(safe));
        return String.format(java.util.Locale.ROOT, "%.1f", safe).replace('.', ',');
    }

    private void drawConnections(GuiGraphics graphics, int left, int top) {
        List<Skill> visible = visibleSkills();
        for (Skill skill : visible) {
            if (skill.prerequisite().isBlank()) continue;
            Skill parent = visible.stream().filter(candidate -> candidate.id().equals(skill.prerequisite()))
                .findFirst().orElse(null);
            if (parent == null) continue;
            int x1 = left + COLUMN_X[parent.x()], y1 = top + FIRST_NODE_Y + parent.y() * ROW_GAP;
            int x2 = left + COLUMN_X[skill.x()], y2 = top + FIRST_NODE_Y + skill.y() * ROW_GAP;
            int color = unlockedNodes.contains(skill.id()) ? 0xFFD6B16C
                : availableNodes.contains(skill.id()) ? 0xFF829B79 : 0x665E5344;
            drawFineLine(graphics, x1, y1, x2, y2, color);
        }
    }

    private static void drawFineLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        for (int i = 0; i <= steps; i += 3) {
            double t = steps == 0 ? 0.0D : (double) i / steps;
            int x = (int) Math.round(x1 + (x2 - x1) * t);
            int y = (int) Math.round(y1 + (y2 - y1) * t);
            graphics.fill(x, y, x + 2, y + 2, color);
        }
    }

    private void drawGemNode(GuiGraphics graphics, Skill skill, int x, int y, boolean hovered) {
        boolean unlocked = unlockedNodes.contains(skill.id());
        boolean available = availableNodes.contains(skill.id());
        int enamel = unlocked ? 0xFFE1B95F : available ? skill.color() : muted(skill.color());
        int rim = unlocked ? 0xFFFFE4A0 : available ? 0xFFC49A58 : 0xFF76664E;
        fillDiamond(graphics, x, y, hovered ? 34 : 27,
            hovered ? 0x66F4D27D : 0x333F6E5B);
        fillDiamond(graphics, x, y, 22, rim);
        fillDiamond(graphics, x, y, 16, 0xFFD9B66F);
        fillDiamond(graphics, x, y, 11, enamel);
        String marker = skill.kind().equals("ACTIVE") ? "А"
            : skill.kind().equals("ATTRIBUTE") ? "Х" : "П";
        graphics.drawCenteredString(font, marker, x, y - 4,
            unlocked || available ? 0xFFFFF8E2 : 0xFFB6A88D);
        graphics.drawCenteredString(font, font.plainSubstrByWidth(skill.name(), 126),
            x, y + 15, unlocked ? 0xFF75501F : available ? 0xFFE7D5B3 : 0xFF786A54);
        graphics.drawCenteredString(font, "УР. " + skill.level() + " • " + skill.cost() + " ОЧ.",
            x, y + 26, unlocked ? 0xFF98702D : available ? 0xFFB8C78A : 0xFF92846C);
        if (hovered) graphics.fill(x - 19, y + 36, x + 19, y + 37, 0x887B5A34);
    }

    private static int muted(int color) {
        int red = (color >> 16) & 255, green = (color >> 8) & 255, blue = color & 255;
        int grey = (red * 30 + green * 59 + blue * 11) / 100;
        red = (red + grey) / 2;
        green = (green + grey) / 2;
        blue = (blue + grey) / 2;
        return 0xFF000000 | ((red * 2 / 3) << 16) | ((green * 2 / 3) << 8) | (blue * 2 / 3);
    }

    private static void fillDiamond(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
        for (int row = -radius; row <= radius; row++) {
            int halfWidth = radius - Math.abs(row);
            graphics.fill(centerX - halfWidth, centerY + row,
                centerX + halfWidth + 1, centerY + row + 1, color);
        }
    }

    private void drawFooter(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        graphics.fill(left + 20, top + PAGE_H - 44, left + PAGE_W - 20, top + PAGE_H - 43, 0x997D5A34);
        String summary = !serverStateLoaded ? "ПОЛУЧАЕМ ДАННЫЕ ПРОГРЕССА…"
            : (eternalTalesTab
                ? "10 ДИСЦИПЛИН ET  •  ОБЩИЙ XP СВЯЗАН С БОЖЕСТВЕННЫМ ПУТЁМ"
                : trainingTab
                    ? "XP " + trainingXpBank + "  •  ОЧКИ " + playerPoints + "/729  •  СБРОСЫ " + freeSkillRefunds
                    : "ОТКРЫТО " + unlockedNodes.size() + "/253  •  ОЧКИ " + playerPoints + "/729"
                        + "  •  " + categoryName() + "  " + (currentPage + 1) + "/" + pageCount());
        graphics.drawCenteredString(font, font.plainSubstrByWidth(summary, PAGE_W - 36),
            width / 2, top + PAGE_H - 39, 0xFFB7A58A);
        int buttonY = top + PAGE_H - 24;
        drawInscribedButton(graphics, left + 12, buttonY, 104, 18,
            "‹  К АТЛАСУ", inside(mouseX, mouseY, left + 12, buttonY, 104, 18), 0xFF76502D);
        if (!eternalTalesTab) {
            drawInscribedButton(graphics, left + 142, buttonY, 142, 18,
                "СБРОС ДРЕВА", inside(mouseX, mouseY, left + 142, buttonY, 142, 18), 0xFF9B6C3D);
        }
        if (!trainingTab && !eternalTalesTab) {
            int activeX = left + PAGE_W - 300;
            boolean patronOpen = unlockedNodes.contains("patron_awakening");
            boolean burstOpen = unlockedNodes.contains("divine_burst");
            boolean wardOpen = unlockedNodes.contains("divine_ward");
            drawInscribedButton(graphics, activeX, buttonY, 88, 18,
                patronOpen ? "БОГ ✓" : "БОГ · ЗАКРЫТ",
                patronOpen && inside(mouseX, mouseY, activeX, buttonY, 88, 18),
                patronOpen ? 0xFF98743A : 0xFF625C57);
            drawInscribedButton(graphics, activeX + 96, buttonY, 88, 18,
                burstOpen ? "ВСПЛЕСК ✓" : "ЗАКР. ВСПЛЕСК",
                burstOpen && inside(mouseX, mouseY, activeX + 96, buttonY, 88, 18),
                burstOpen ? 0xFF98743A : 0xFF625C57);
            drawInscribedButton(graphics, activeX + 192, buttonY, 88, 18,
                wardOpen ? "БАРЬЕР ✓" : "ЗАКР. БАРЬЕР",
                wardOpen && inside(mouseX, mouseY, activeX + 192, buttonY, 88, 18),
                wardOpen ? 0xFF98743A : 0xFF625C57);
        }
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

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
