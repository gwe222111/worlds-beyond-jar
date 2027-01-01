package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Connected, server-authoritative Divine Path tree.
 * The catalogue contains exactly 253 nodes: 3 active skills, 60 passive
 * upgrades and 190 permanent attribute increases.
 */
public final class DivineSkillTree {
    private static final String ROOT = "WorldsBeyondPatronSkillTree";
    private static final String UNLOCKED = "Unlocked";

    public enum Branch { COMBAT, DEFENSE, MOBILITY, MAGIC, RECOVERY, DIVINE }
    public enum NodeType { ACTIVE, PASSIVE, ATTRIBUTE }

    public record Node(String id, String name, String description, Branch branch,
                       int cost, int requiredLevel, String prerequisite,
                       NodeType type, DivineProgress.Attribute attribute) {}

    private static final List<String> ABILITY_UPGRADES = List.of(
        "divine_resonance", "divine_mastery", "divine_transcendence", "divine_avatar"
    );

    private static final DivineProgress.Attribute[] ATTRIBUTE_ORDER = {
        DivineProgress.Attribute.STRENGTH,
        DivineProgress.Attribute.PHYSIQUE,
        DivineProgress.Attribute.AGILITY,
        DivineProgress.Attribute.INTELLIGENCE,
        DivineProgress.Attribute.MEMORY,
        DivineProgress.Attribute.CHARISMA,
        DivineProgress.Attribute.ENERGY,
        DivineProgress.Attribute.ADVENTURE
    };
    private static final int[] ATTRIBUTE_NODE_COUNTS = {24, 24, 24, 24, 24, 24, 23, 23};
    // Build the catalogue only after all data used by buildNodes() is initialized.
    private static final List<Node> BASE_NODES = buildNodes();
    private static final Map<String, Node> NODES_BY_ID = indexNodes();

    private DivineSkillTree() {}

    private static Map<String, Node> indexNodes() {
        Map<String, Node> index = new LinkedHashMap<>();
        for (Node node : BASE_NODES) {
            if (index.putIfAbsent(node.id(), node) != null) {
                throw new IllegalStateException("Duplicate Divine Path node ID: " + node.id());
            }
        }
        return Map.copyOf(index);
    }

    /** Fast stable-ID lookup; returns null for an unknown node. */
    public static Node byId(String id) {
        return id == null ? null : NODES_BY_ID.get(id);
    }

    private static Node active(String id, String name, String description, Branch branch,
                               int cost, int level, String prerequisite) {
        return new Node(id, name, description, branch, cost, level, prerequisite,
            NodeType.ACTIVE, null);
    }

    private static Node passive(String id, String name, String description, Branch branch,
                                int cost, int level, String prerequisite) {
        return new Node(id, name, description, branch, cost, level, prerequisite,
            NodeType.PASSIVE, null);
    }

    private static List<Node> buildNodes() {
        List<Node> nodes = new ArrayList<>(253);

        // Three active skills. The first is the selected deity's signature power.
        nodes.add(active("patron_awakening", "Пробуждение покровителя",
            "Открывает уникальную активную способность выбранного бога",
            Branch.DIVINE, 10, 4, "combat_edge"));
        nodes.add(active("divine_burst", "Божественный всплеск",
            "Активный навык: наносит урон ближайшим противникам",
            Branch.COMBAT, 20, 129, "patron_awakening"));
        nodes.add(active("divine_ward", "Небесный барьер",
            "Активный навык: создаёт защиту и восстанавливает здоровье",
            Branch.DEFENSE, 30, 262, "divine_burst"));

        // The original nine combat, defence, mobility, magic and recovery
        // nodes are retained under their original IDs for save compatibility.
        nodes.add(passive("combat_edge", "Клинок покровителя",
            "Пассивно: урон в бою Epic Fight +8%", Branch.COMBAT, 1, 2, ""));
        nodes.add(passive("combat_flow", "Поток битвы",
            "Пассивно: урон в бою Epic Fight ещё +7%", Branch.COMBAT, 1, 14, "combat_edge"));
        nodes.add(passive("divine_guard", "Божественный заслон",
            "Пассивно: получаемый урон −8%", Branch.DEFENSE, 1, 2, ""));
        nodes.add(passive("unyielding_soul", "Несгибаемая душа",
            "Пассивно: получаемый урон ещё −7%", Branch.DEFENSE, 2, 40, "divine_guard"));
        nodes.add(passive("swift_step", "Шаг избранного",
            "Пассивно: периодическое ускорение", Branch.MOBILITY, 1, 3, ""));
        nodes.add(passive("wind_dancer", "Танец ветра",
            "Пассивно: усиленное ускорение и прыжок", Branch.MOBILITY, 2, 30, "swift_step"));
        nodes.add(passive("arcane_resonance", "Магический резонанс",
            "Пассивно: синергия с Iron's Spells", Branch.MAGIC, 1, 2, ""));
        nodes.add(passive("arcane_mastery", "Мастерство заклинаний",
            "Пассивно: усиленный магический резонанс", Branch.MAGIC, 2, 34, "arcane_resonance"));
        nodes.add(passive("vital_spark", "Искра жизни",
            "Пассивно: периодическое восстановление", Branch.RECOVERY, 1, 4, ""));

        // Existing upgrades still improve the patron's signature ability.
        nodes.add(passive("divine_resonance", "Резонанс божества",
            "Увеличивает длительность умения и радиус его действия",
            Branch.DIVINE, 2, 36, "patron_awakening"));
        nodes.add(passive("divine_mastery", "Мастерство божества",
            "Усиливает эффекты уникальной способности",
            Branch.DIVINE, 3, 108, "divine_resonance"));
        nodes.add(passive("divine_transcendence", "Божественное превосходство",
            "Сокращает перезарядку способности. Печать I божественной ветви добавляет ступень мастерства дара.",
            Branch.DIVINE, 4, 211, "divine_mastery"));
        nodes.add(passive("divine_avatar", "Аватар покровителя",
            "Максимальное усиление способности и дополнительное исцеление",
            Branch.DIVINE, 6, 313, "divine_transcendence"));

        // Twelve original passives keep their IDs and their existing effects.
        nodes.add(passive("warrior_heart", "Сердце воина",
            "Пассивно: физический урон +5%, включая Epic Fight. Печать I боевой ветви: +2% урона элитным врагам.",
            Branch.COMBAT, 1, 8, "combat_edge"));
        nodes.add(passive("predator_instinct", "Инстинкт хищника",
            "Пассивно: +12% урона целям с 35% здоровья или меньше",
            Branch.COMBAT, 3, 44, "warrior_heart"));
        nodes.add(passive("bastion_skin", "Кожа бастиона",
            "Пассивно: входящий урон дополнительно −5%. Печать I защиты: снаряды наносят на 5% меньше урона.",
            Branch.DEFENSE, 1, 10, "divine_guard"));
        nodes.add(passive("last_stand", "Последний рубеж",
            "Пассивно: при здоровье ниже 30% входящий урон −12%",
            Branch.DEFENSE, 3, 58, "bastion_skin"));
        nodes.add(passive("pathfinder_stride", "Шаг следопыта",
            "Пассивно: защита от падения при длительном падении. Печать I мобильности: дополнительная скорость +0,5%.",
            Branch.MOBILITY, 1, 10, "swift_step"));
        nodes.add(passive("evasive_instinct", "Инстинкт уклонения",
            "Пассивно: во время бега входящий урон −6%",
            Branch.MOBILITY, 3, 48, "pathfinder_stride"));
        nodes.add(passive("arcane_efficiency", "Тайна экономии маны",
            "Пассивно: стоимость заклинаний Iron's Spells ещё −5%. Печать I магии усиливает резонанс после заклинаний.",
            Branch.MAGIC, 2, 16, "arcane_resonance"));
        nodes.add(passive("spell_echo", "Эхо заклинаний",
            "Пассивно: урон заклинаний Iron's Spells +8%",
            Branch.MAGIC, 3, 62, "arcane_efficiency"));
        nodes.add(passive("vital_surge", "Живительный поток",
            "Пассивно: усиленная регенерация от «Искры жизни»",
            Branch.RECOVERY, 2, 18, "vital_spark"));
        nodes.add(passive("sanctuary_pulse", "Пульс святилища",
            "Пассивно: периодическое поглощение урона ниже 50% здоровья. Печать I восстановления усиливает периодическое лечение.",
            Branch.RECOVERY, 4, 72, "vital_surge"));
        nodes.add(passive("divine_bounty", "Божественная щедрость",
            "Пассивно: крупные награды благосклонности +10%",
            Branch.DIVINE, 2, 36, "divine_resonance"));
        nodes.add(passive("celestial_reserve", "Небесный резерв",
            "Пассивно: перезарядка способности покровителя −5%. Печать II божественной ветви усиливает длительность и радиус дара.",
            Branch.DIVINE, 5, 364, "divine_avatar"));

        // 35 additional passive ranks, spread across six branches.
        String[][] passiveNames = {
            {"Решимость клинка", "Кровь титана", "Жажда победы", "Идеальный удар", "Охотничий азарт", "Последний выпад"},
            {"Крепость духа", "Стальная кожа", "Несокрушимость", "Щит хранителя", "Оплот жизни", "Вечная стойкость"},
            {"Лёгкая поступь", "Порыв ветра", "Быстрая реакция", "Тихий след", "Грация странника", "Молниеносный шаг"},
            {"Поток маны", "Знание рун", "Сила заклинаний", "Магический запас", "Точный расчёт", "Арканная вспышка"},
            {"Живое сердце", "Глубокое дыхание", "Восстановление сил", "Целебный покой", "Второе дыхание", "Источник жизни"},
            {"Божественная искра", "Благословенный путь", "Воля покровителя", "Небесный резонанс", "Звёздная удача"}
        };
        Branch[] branches = Branch.values();
        String[] roots = {
            "warrior_heart", "bastion_skin", "pathfinder_stride",
            "arcane_efficiency", "vital_surge", "divine_avatar"
        };
        for (int branchIndex = 0; branchIndex < branches.length; branchIndex++) {
            String previous = roots[branchIndex];
            String[] names = passiveNames[branchIndex];
            for (int rank = 0; rank < names.length; rank++) {
                String id = "passive_" + branches[branchIndex].name().toLowerCase(java.util.Locale.ROOT)
                    + "_" + String.format(java.util.Locale.ROOT, "%02d", rank + 1);
                int level = names.length == 1 ? 35
                    : 35 + rank * (DivineProgress.MAX_LEVEL - 35) / (names.length - 1);
                nodes.add(passive(id, names[rank],
                    branchPassiveEffect(branches[branchIndex], rank + 1),
                    branches[branchIndex], 2, level, previous));
                previous = id;
            }
        }

        // Exactly 190 attribute nodes: 24 for six attributes and 23 for two.
        for (int attributeIndex = 0; attributeIndex < ATTRIBUTE_ORDER.length; attributeIndex++) {
            DivineProgress.Attribute attribute = ATTRIBUTE_ORDER[attributeIndex];
            String previous = "";
            int count = ATTRIBUTE_NODE_COUNTS[attributeIndex];
            for (int rank = 1; rank <= count; rank++) {
                String suffix = String.format(java.util.Locale.ROOT, "%02d", rank);
                String id = "attribute_" + attribute.id() + "_" + suffix;
                int level = count == 1 ? 1
                    : 1 + (rank - 1) * (DivineProgress.MAX_LEVEL - 1) / (count - 1);
                nodes.add(new Node(id, attribute.displayName() + " +" + rank,
                    "Постоянно повышает характеристику «" + attribute.displayName() + "» на 1",
                    Branch.DIVINE, 1, level, previous, NodeType.ATTRIBUTE, attribute));
                previous = id;
            }
        }

        if (nodes.size() != 253) {
            throw new IllegalStateException("Divine Path must contain exactly 253 nodes, got " + nodes.size());
        }
        return List.copyOf(nodes);
    }

    private static int basePassiveRanks(Branch branch) {
        return switch (branch) {
            case COMBAT, DEFENSE, MOBILITY, MAGIC -> 4;
            case RECOVERY -> 3;
            case DIVINE -> 6;
        };
    }

    private static int totalPassiveRanks(Branch branch) {
        return switch (branch) {
            case COMBAT, DEFENSE, MOBILITY, MAGIC -> 10;
            case RECOVERY -> 9;
            case DIVINE -> 11;
        };
    }

    private static String branchPassiveEffect(Branch branch, int additionalRank) {
        int totalRank = basePassiveRanks(branch) + additionalRank;
        String effect = switch (branch) {
            case COMBAT -> "+1% физического урона за ранг (до +10%)";
            case DEFENSE -> "−0,8% входящего урона за ранг (до −8%)";
            case MOBILITY -> "+0,5% скорости за ранг (до +5%)";
            case MAGIC -> "+1% урона заклинаний и −1% маны за ранг";
            case RECOVERY -> "+0,05 здоровья каждые 5 секунд за ранг (до +0,45)";
            case DIVINE -> "−1% перезарядки дара и рост его силы";
        };
        String seal = totalRank == 6 ? masterySealDescription(branch, 2)
            : totalRank == 9 ? masterySealDescription(branch, 3) : "";
        return "Ранг " + totalRank + "/" + totalPassiveRanks(branch) + ": " + effect + seal;
    }

    private static String masterySealDescription(Branch branch, int seal) {
        return switch (branch) {
            case COMBAT -> seal == 2 ? " ПЕЧАТЬ II: +3% урона раненым противникам."
                : " ПЕЧАТЬ III: +3% урона боссам.";
            case DEFENSE -> seal == 2 ? " ПЕЧАТЬ II: урон от боссов снижается ещё на 5%."
                : " ПЕЧАТЬ III: экстренный барьер при здоровье ниже 30% (перезарядка 60 сек.).";
            case MOBILITY -> seal == 2 ? " ПЕЧАТЬ II: дополнительная скорость +1%."
                : " ПЕЧАТЬ III: дополнительная скорость +1,5%.";
            case MAGIC -> seal == 2 ? " ПЕЧАТЬ II: регенерация после сотворения заклинаний."
                : " ПЕЧАТЬ III: сокращает интервал магического резонанса.";
            case RECOVERY -> seal == 2 ? " ПЕЧАТЬ II: очищает часть негативных эффектов при низком здоровье."
                : " ПЕЧАТЬ III: исцеляет союзников поблизости.";
            case DIVINE -> seal == 2 ? " ПЕЧАТЬ II: увеличивает длительность и радиус дара."
                : " ПЕЧАТЬ III: высшая ступень усиления дара покровителя.";
        };
    }

    private static String branchLabel(Branch branch) {
        return switch (branch) {
            case COMBAT -> "бой";
            case DEFENSE -> "защита";
            case MOBILITY -> "мобильность";
            case MAGIC -> "магия";
            case RECOVERY -> "восстановление";
            case DIVINE -> "божественный путь";
        };
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT, CompoundTag.TAG_COMPOUND)) root.put(ROOT, new CompoundTag());
        return root.getCompound(ROOT);
    }

    private static CompoundTag unlocked(ServerPlayer player) {
        CompoundTag tag = data(player);
        if (!tag.contains(UNLOCKED, CompoundTag.TAG_COMPOUND)) tag.put(UNLOCKED, new CompoundTag());
        return tag.getCompound(UNLOCKED);
    }

    public static List<Node> nodes() { return BASE_NODES; }

    /** Sum the prices of every node; used by balance tests and progression previews. */
    public static int totalNodeCost() {
        return BASE_NODES.stream().mapToInt(Node::cost).sum();
    }

    /** Operator-only test helper: opens the full tree without consuming progression points. */
    public static void unlockAllForTesting(ServerPlayer player) {
        CompoundTag unlocked = unlocked(player);
        for (Node node : BASE_NODES) unlocked.putBoolean(node.id(), true);
    }

    public static int activeNodeCount() {
        return (int) BASE_NODES.stream().filter(node -> node.type() == NodeType.ACTIVE).count();
    }

    public static int passiveNodeCount() {
        return (int) BASE_NODES.stream().filter(node -> node.type() == NodeType.PASSIVE).count();
    }

    public static int attributeNodeCount() {
        return (int) BASE_NODES.stream().filter(node -> node.type() == NodeType.ATTRIBUTE).count();
    }

    public static int attributeBonus(ServerPlayer player, DivineProgress.Attribute attribute) {
        if (attribute == null) return 0;
        int bonus = 0;
        CompoundTag unlocked = unlocked(player);
        for (Node node : BASE_NODES) {
            if (node.type() == NodeType.ATTRIBUTE && node.attribute() == attribute
                && unlocked.getBoolean(node.id())) bonus++;
        }
        return bonus;
    }

    /** Number of unlocked passive nodes in one specialization branch. */
    public static int passiveRanks(ServerPlayer player, Branch branch) {
        if (branch == null) return 0;
        int count = 0;
        CompoundTag unlocked = unlocked(player);
        for (Node node : BASE_NODES) {
            if (node.type() == NodeType.PASSIVE && node.branch() == branch
                && unlocked.getBoolean(node.id())) count++;
        }
        return count;
    }

    /**
     * Each three passive ranks in a branch awaken one mastery seal.
     * Tiers 1, 2 and 3 unlock at 3, 6 and 9 invested passives respectively.
     */
    public static int masteryTierForRanks(int passiveRankCount) {
        return Math.max(0, Math.min(3, Math.max(0, passiveRankCount) / 3));
    }

    public static int masteryTier(ServerPlayer player, Branch branch) {
        return masteryTierForRanks(passiveRanks(player, branch));
    }

    /** Maps a patron's permanent domain to the branch that deepens its divine gift. */
    public static Branch branchForFocus(DivineCatalog.Focus focus) {
        if (focus == null) return Branch.DIVINE;
        return switch (focus) {
            case COMBAT -> Branch.COMBAT;
            case DEFENSE -> Branch.DEFENSE;
            case EXPLORATION -> Branch.MOBILITY;
            case MAGIC, ELEMENTAL -> Branch.MAGIC;
            case RECOVERY -> Branch.RECOVERY;
            case BALANCED -> Branch.DIVINE;
        };
    }

    /** Mastery in the chosen patron's matching branch resonates with both relic and active gift. */
    public static int patronMasteryTier(ServerPlayer player) {
        if (player == null || !DivineProgress.hasPatron(player)) return 0;
        return masteryTier(player, branchForFocus(DivineProgress.getPatronFocus(player)));
    }

    public static int masteryTierCount(Branch branch) {
        if (branch == null) return 0;
        int total = (int) BASE_NODES.stream().filter(node -> node.type() == NodeType.PASSIVE
            && node.branch() == branch).count();
        return masteryTierForRanks(total);
    }

    public static boolean hasNode(ServerPlayer player, String id) {
        return unlocked(player).getBoolean(id);
    }

    public static boolean canUnlock(ServerPlayer player, String id) {
        Node node = byId(id);
        if (node == null || !DivineProgress.hasPatron(player) || hasNode(player, id)) return false;
        int availablePoints = DivineProgress.getPoints(player);
        int pathLevel = DivineProgress.getPathLevel(player);
        if (pathLevel < node.requiredLevel() || availablePoints < node.cost()) return false;
        if (node.type() == NodeType.ATTRIBUTE
            && DivineProgress.getAttributeValue(player, node.attribute()) >= DivineProgress.MAX_ATTRIBUTE) return false;
        return node.prerequisite().isBlank() || hasNode(player, node.prerequisite());
    }

    public static boolean unlock(ServerPlayer player, String id) {
        if (!canUnlock(player, id)) return false;
        Node node = byId(id);
        if (node == null) return false;
        if (!DivineProgress.spendPoints(player, node.cost())) return false;
        unlocked(player).putBoolean(id, true);
        return true;
    }

    /**
     * Respec the whole tree. One free refund is earned per Divine Path level;
     * after those are used, refunds cost gold and become gradually more expensive.
     *
     * @return points restored, or -1 when there is nothing to refund / payment failed.
     */
    public static int refund(ServerPlayer player) {
        int count = unlockedCount(player);
        if (count == 0 || !DivineProgress.consumeSkillRefund(player)) return -1;
        int restored = 0;
        CompoundTag unlocked = unlocked(player);
        for (Node node : BASE_NODES) {
            if (unlocked.getBoolean(node.id())) {
                restored += node.cost();
                unlocked.putBoolean(node.id(), false);
            }
        }
        DivineProgress.addPoints(player, restored);
        return restored;
    }

    /** Clears all level-purchased nodes when the entire path progression is respecced. */
    public static void resetForAttributeRefund(ServerPlayer player) {
        CompoundTag unlocked = unlocked(player);
        for (Node node : BASE_NODES) unlocked.putBoolean(node.id(), false);
    }

    public static int unlockedCount(ServerPlayer player) {
        int count = 0;
        for (Node node : BASE_NODES) if (hasNode(player, node.id())) count++;
        return count;
    }

    public static int unlockedCount(ServerPlayer player, NodeType type) {
        if (type == null) return 0;
        int count = 0;
        for (Node node : BASE_NODES) {
            if (node.type() == type && hasNode(player, node.id())) count++;
        }
        return count;
    }

    public static int availableCount(ServerPlayer player, NodeType type) {
        if (type == null) return 0;
        int count = 0;
        for (Node node : BASE_NODES) {
            if (node.type() == type && canUnlock(player, node.id())) count++;
        }
        return count;
    }

    /** Sum historical point cost of all acquired nodes for safe save migration. */
    public static int spentPoints(ServerPlayer player) {
        int spent = 0;
        for (Node node : BASE_NODES) {
            if (hasNode(player, node.id())) spent += node.cost();
        }
        return Math.min(DivineProgress.MAX_UPGRADE_POINTS, spent);
    }

    public static int abilityRank(ServerPlayer player) {
        int rank = 0;
        for (String id : ABILITY_UPGRADES) if (hasNode(player, id)) rank++;
        return rank;
    }

    public static boolean hasActivePatronAbility(ServerPlayer player) {
        return hasNode(player, "patron_awakening");
    }
}
