package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Connected, server-authoritative patron skill tree.
 * The universal upgrade-point budget arrives from Divine Path level-ups (129 levels, 250 points).
 */
public final class DivineSkillTree {
    private static final String ROOT = "WorldsBeyondPatronSkillTree";
    private static final String UNLOCKED = "Unlocked";
    private static final List<Node> BASE_NODES = List.of(
        new Node("combat_edge", "Клинок покровителя", "Урон в бою Epic Fight +8%", Branch.COMBAT, 1, 2, ""),
        new Node("combat_flow", "Поток битвы", "Урон в бою Epic Fight ещё +7%", Branch.COMBAT, 1, 14, "combat_edge"),
        new Node("divine_guard", "Божественный заслон", "Получаемый урон −8%", Branch.DEFENSE, 1, 2, ""),
        new Node("unyielding_soul", "Несгибаемая душа", "Получаемый урон ещё −7%", Branch.DEFENSE, 2, 40, "divine_guard"),
        new Node("swift_step", "Шаг избранного", "Периодическое ускорение", Branch.MOBILITY, 1, 3, ""),
        new Node("wind_dancer", "Танец ветра", "Усиленное ускорение и прыжок", Branch.MOBILITY, 2, 30, "swift_step"),
        new Node("arcane_resonance", "Магический резонанс", "Синергия с магическими модами", Branch.MAGIC, 1, 2, ""),
        new Node("arcane_mastery", "Мастерство глифов", "Усиленный магический резонанс", Branch.MAGIC, 2, 34, "arcane_resonance"),
        new Node("vital_spark", "Искра жизни", "Периодическое восстановление", Branch.RECOVERY, 1, 4, ""),
        new Node("patron_awakening", "Пробуждение покровителя", "Открывает уникальную активную способность выбранного бога", Branch.DIVINE, 10, 4, "combat_edge"),
        new Node("divine_resonance", "Резонанс божества", "Увеличивает длительность умения и радиус его действия", Branch.DIVINE, 2, 12, "patron_awakening"),
        new Node("divine_mastery", "Мастерство божества", "Усиливает эффекты уникальной способности", Branch.DIVINE, 3, 36, "divine_resonance"),
        new Node("divine_transcendence", "Божественное превосходство", "Ещё сильнее сокращает перезарядку способности", Branch.DIVINE, 4, 82, "divine_mastery"),
        new Node("divine_avatar", "Аватар покровителя", "Максимальное усиление способности и дополнительное исцеление при активации", Branch.DIVINE, 6, 120, "divine_transcendence"),

        // Permanent passives: each bonus is applied automatically by the server.
        new Node("warrior_heart", "Сердце воина", "Пассивно: физический урон +5%, включая Epic Fight", Branch.COMBAT, 1, 8, "combat_edge"),
        new Node("predator_instinct", "Инстинкт хищника", "Пассивно: +12% урона целям с 35% здоровья или меньше", Branch.COMBAT, 3, 44, "warrior_heart"),
        new Node("bastion_skin", "Кожа бастиона", "Пассивно: входящий урон дополнительно −5%", Branch.DEFENSE, 1, 10, "divine_guard"),
        new Node("last_stand", "Последний рубеж", "Пассивно: при здоровье ниже 30% входящий урон −12%", Branch.DEFENSE, 3, 58, "bastion_skin"),
        new Node("pathfinder_stride", "Шаг следопыта", "Пассивно: защита от падения при длительном падении", Branch.MOBILITY, 1, 10, "swift_step"),
        new Node("evasive_instinct", "Инстинкт уклонения", "Пассивно: во время бега входящий урон −6%", Branch.MOBILITY, 3, 48, "pathfinder_stride"),
        new Node("arcane_efficiency", "Тайна экономии маны", "Пассивно: стоимость заклинаний Iron's Spells ещё −5%", Branch.MAGIC, 2, 16, "arcane_resonance"),
        new Node("spell_echo", "Эхо заклинаний", "Пассивно: урон заклинаний Iron's Spells +8%", Branch.MAGIC, 3, 62, "arcane_efficiency"),
        new Node("vital_surge", "Живительный поток", "Пассивно: усиленная регенерация от «Искры жизни»", Branch.RECOVERY, 2, 18, "vital_spark"),
        new Node("sanctuary_pulse", "Пульс святилища", "Пассивно: периодическое поглощение урона ниже 50% здоровья", Branch.RECOVERY, 4, 72, "vital_surge"),
        new Node("divine_bounty", "Божественная щедрость", "Пассивно: крупные награды благосклонности +10%", Branch.DIVINE, 2, 28, "divine_resonance"),
        new Node("celestial_reserve", "Небесный резерв", "Пассивно: перезарядка способности покровителя −5%", Branch.DIVINE, 5, 129, "divine_avatar")
    );

    public enum Branch { COMBAT, DEFENSE, MOBILITY, MAGIC, RECOVERY, DIVINE }
    public record Node(String id, String name, String description, Branch branch,
                       int cost, int requiredLevel, String prerequisite) {}

    private static final List<String> ABILITY_UPGRADES = List.of(
        "divine_resonance", "divine_mastery", "divine_transcendence", "divine_avatar"
    );

    private DivineSkillTree() {}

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
    public static boolean hasNode(ServerPlayer player, String id) {
        return unlocked(player).getBoolean(id);
    }

    public static boolean canUnlock(ServerPlayer player, String id) {
        Node node = BASE_NODES.stream().filter(n -> n.id().equals(id)).findFirst().orElse(null);
        if (node == null || !DivineProgress.hasPatron(player) || hasNode(player, id)) return false;
        int availablePoints = DivineProgress.getPoints(player);
        int pathLevel = DivineProgress.getPathLevel(player);
        if (pathLevel < node.requiredLevel() || availablePoints < node.cost()) return false;
        return node.prerequisite().isBlank() || hasNode(player, node.prerequisite());
    }

    public static boolean unlock(ServerPlayer player, String id) {
        if (!canUnlock(player, id)) return false;
        Node node = BASE_NODES.stream().filter(n -> n.id().equals(id)).findFirst().orElseThrow();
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

    /** Clears level-purchased nodes when the entire train-to-level progression is respecced. */
    public static void resetForAttributeRefund(ServerPlayer player) {
        CompoundTag unlocked = unlocked(player);
        for (Node node : BASE_NODES) unlocked.putBoolean(node.id(), false);
    }

    public static int unlockedCount(ServerPlayer player) {
        int count = 0;
        for (Node node : BASE_NODES) if (hasNode(player, node.id())) count++;
        return count;
    }

    /** Sum the historical point cost of all acquired tree nodes for save migration. */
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
