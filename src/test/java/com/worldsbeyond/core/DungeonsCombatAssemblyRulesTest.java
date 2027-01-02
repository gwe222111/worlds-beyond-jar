package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DungeonsCombatAssemblyRulesTest {
    @Test
    void acceptsOnlyMatchingWeaponBladeAndWeaponHandle() {
        assertTrue(DungeonsCombatAssemblyRules.isMatchingPair(
            false, false, "dungeons_and_combat:bronze_sword", "dungeons_and_combat:bronze_sword"));
        assertFalse(DungeonsCombatAssemblyRules.isMatchingPair(
            false, false, "dungeons_and_combat:bronze_sword", "dungeons_and_combat:steel_sword"));
    }

    @Test
    void acceptsOnlyMatchingPickaxeHeadAndPickaxeHandle() {
        assertTrue(DungeonsCombatAssemblyRules.isMatchingPair(
            true, true, "dungeons_and_combat:steel_pickaxe", "dungeons_and_combat:steel_pickaxe"));
        assertFalse(DungeonsCombatAssemblyRules.isMatchingPair(
            true, true, "dungeons_and_combat:steel_pickaxe", "dungeons_and_combat:copper_pickaxe"));
    }

    @Test
    void rejectsCrossTypeAndUnassignedParts() {
        assertFalse(DungeonsCombatAssemblyRules.isMatchingPair(
            false, true, "dungeons_and_combat:bronze_sword", "dungeons_and_combat:bronze_sword"));
        assertFalse(DungeonsCombatAssemblyRules.isMatchingPair(
            false, false, "", "dungeons_and_combat:bronze_sword"));
        assertFalse(DungeonsCombatAssemblyRules.isMatchingPair(
            false, false, null, null));
    }
}
