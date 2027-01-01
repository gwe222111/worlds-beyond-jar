package com.worldsbeyond.core;

/** Pure anvil progression rules for the three existing sheath reinforcement tiers. */
public final class SheathReinforcementRules {
    private SheathReinforcementRules() {}

    public static boolean accepts(String registryId, int nextLevel) {
        if (registryId == null) return false;
        return switch (nextLevel) {
            case 1 -> registryId.equals("minecraft:iron_ingot");
            case 2 -> registryId.equals("minecraft:diamond")
                || registryId.equals("worldsbeyond:ancient_steel_ingot");
            case 3 -> registryId.equals("minecraft:netherite_ingot");
            default -> false;
        };
    }

    public static int experienceCost(int nextLevel) {
        return nextLevel >= 1 && nextLevel <= 3 ? nextLevel * 4 : 0;
    }
}
