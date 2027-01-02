package com.worldsbeyond.core;

/** Pure matching rules for joining the correct forged working part and handle. */
public final class DungeonsCombatAssemblyRules {
    private DungeonsCombatAssemblyRules() {}

    public static boolean isMatchingPair(boolean workingPartIsPickaxe, boolean handleIsPickaxe,
                                         String workingTarget, String handleTarget) {
        if (workingPartIsPickaxe != handleIsPickaxe) return false;
        if (workingTarget == null || handleTarget == null
            || workingTarget.isBlank() || handleTarget.isBlank()) return false;
        return workingTarget.equals(handleTarget);
    }
}
