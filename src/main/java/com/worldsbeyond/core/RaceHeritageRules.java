package com.worldsbeyond.core;

import java.util.Map;

/** Stable identity and scaling rules for the fourteen playable race heritages. */
public final class RaceHeritageRules {
    public enum Ability {
        ADAPTABILITY, FOREST_AFFINITY, DEEP_FORGE, BATTLE_FURY, BEAST_INSTINCTS,
        DRAGON_BLOOD, FAIRY_WINGS, DEATHLESS, LIVING_CONSTRUCT, TIDAL_BREATH,
        SKY_BORN, GIANT_BLOOD, SHADOW_STEP, INFERNAL_HEART
    }

    /** The last digit selected at each phase grants a cumulative branch talent. */
    public enum BranchGift { MIGHT, BULWARK, SWIFTNESS }

    private static final Map<String, Ability> ABILITIES = Map.ofEntries(
        Map.entry("human", Ability.ADAPTABILITY),
        Map.entry("elf", Ability.FOREST_AFFINITY),
        Map.entry("dwarf", Ability.DEEP_FORGE),
        Map.entry("orc", Ability.BATTLE_FURY),
        Map.entry("beastfolk", Ability.BEAST_INSTINCTS),
        Map.entry("dragonborn", Ability.DRAGON_BLOOD),
        Map.entry("fairy", Ability.FAIRY_WINGS),
        Map.entry("undead", Ability.DEATHLESS),
        Map.entry("construct", Ability.LIVING_CONSTRUCT),
        Map.entry("sea_folk", Ability.TIDAL_BREATH),
        Map.entry("winged", Ability.SKY_BORN),
        Map.entry("giant_descendant", Ability.GIANT_BLOOD),
        Map.entry("shadowborn", Ability.SHADOW_STEP),
        Map.entry("demonborn", Ability.INFERNAL_HEART)
    );

    private RaceHeritageRules() {}

    public static Ability abilityFor(String raceId) {
        return raceId == null ? null : ABILITIES.get(raceId);
    }

    public static BranchGift branchGiftFor(int branch) {
        return switch (branch) {
            case 1 -> BranchGift.MIGHT;
            case 2 -> BranchGift.BULWARK;
            case 3 -> BranchGift.SWIFTNESS;
            default -> null;
        };
    }

    /**
     * Counts branch choices only across a valid, connected evolution path.
     * Each phase must extend the exact parent path; corrupt descendants are ignored.
     */
    public static int[] countBranchSelections(String[] phasePaths, int selectedPhases) {
        int[] counts = new int[4];
        if (phasePaths == null) return counts;
        int phases = Math.max(0, Math.min(4, selectedPhases));
        String parent = "";
        for (int phase = 1; phase <= phases && phase <= phasePaths.length; phase++) {
            String path = phasePaths[phase - 1];
            if (path == null || path.length() != phase || !path.startsWith(parent)) break;
            boolean valid = true;
            for (int i = 0; i < path.length(); i++) {
                char digit = path.charAt(i);
                // Branch 4 is the patron-gated divine route. It is valid ancestry,
                // but it does not grant one of the three ordinary branch gifts.
                if (digit < '1' || digit > '4') { valid = false; break; }
            }
            if (!valid) break;
            int selectedBranch = path.charAt(phase - 1) - '0';
            if (selectedBranch <= 3) counts[selectedBranch]++;
            parent = path;
        }
        return counts;
    }

    /** Cumulative, bounded attribute bonus per matching evolution choice. */
    public static double branchGiftBonus(BranchGift gift, int selections) {
        int count = Math.max(0, Math.min(4, selections));
        if (gift == null || count == 0) return 0.0D;
        return switch (gift) {
            case MIGHT -> count * 0.25D;
            case BULWARK -> count * 0.40D;
            case SWIFTNESS -> count * 0.0025D;
        };
    }

    /**
     * Whether an owned transient modifier must be changed.
     * A stable modifier is intentionally left in place between evolution updates.
     */
    public static boolean branchGiftNeedsUpdate(boolean hasModifier, double currentAmount,
                                                double desiredAmount) {
        if (!Double.isFinite(desiredAmount) || desiredAmount <= 0.0D) return hasModifier;
        if (!hasModifier || !Double.isFinite(currentAmount)) return true;
        return Math.abs(currentAmount - desiredAmount) > 1.0E-9D;
    }

    public static int amplifierForPhases(int selectedPhases) {
        int phases = Math.max(0, Math.min(4, selectedPhases));
        return phases >= 4 ? 2 : phases >= 2 ? 1 : 0;
    }

    public static int unlockedPhases(int selectedPhases) {
        return Math.max(0, Math.min(4, selectedPhases));
    }

    public static Map<String, Ability> allAbilities() {
        return ABILITIES;
    }
}
