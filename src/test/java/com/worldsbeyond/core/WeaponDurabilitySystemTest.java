package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeaponDurabilitySystemTest {
    @Test
    void registersTwentyFourSheathMaterialsWithIncreasingProtection() {
        assertEquals(24, WeaponDurabilitySystem.materialCount());
        WeaponDurabilitySystem.SheathMaterial[] materials =
            WeaponDurabilitySystem.SheathMaterial.values();
        for (int i = 1; i < materials.length; i++) {
            assertTrue(materials[i].extraWearMultiplier()
                < materials[i - 1].extraWearMultiplier());
        }
        assertEquals(88,
            WeaponDurabilitySystem.SheathMaterial.DRAGON_SCALE.extraWearReductionPercent());
    }

    @Test
    void tracksThirtyThreeDistinctWeaponProfilesAndIndividualSharpeningLimits() {
        assertEquals(33, WeaponDurabilitySystem.weaponTypeCount());
        for (WeaponDurabilitySystem.WeaponType type : WeaponDurabilitySystem.WeaponType.values()) {
            assertTrue(type.sharpeningLimit() >= 4 && type.sharpeningLimit() <= 12);
        }
        assertEquals(10, WeaponDurabilitySystem.sharpeningLimit("simplyswords:rapier"));
        assertEquals(4, WeaponDurabilitySystem.sharpeningLimit("simplyswords:greathammer"));
        assertEquals(12, WeaponDurabilitySystem.sharpeningLimit("simplyswords:dagger"));
    }

    @Test
    void mapsEpicFightAndGenericWeapons() {
        assertEquals(WeaponDurabilitySystem.WeaponType.GREATSWORD,
            WeaponDurabilitySystem.typeFor("epicfight:greatsword"));
        assertEquals(WeaponDurabilitySystem.WeaponType.BATTLEAXE,
            WeaponDurabilitySystem.typeFor("example:battleaxe"));
        assertEquals(WeaponDurabilitySystem.WeaponType.BOW,
            WeaponDurabilitySystem.typeFor("minecraft:bow"));
        assertEquals(WeaponDurabilitySystem.WeaponType.SWORD,
            WeaponDurabilitySystem.typeFor("example:unknown_weapon"));
    }

    @Test
    void appliesEightyFivePercentEffectiveCombatLifetimeReductionBeforeSheathProtection() {
        assertEquals((1.0F / 0.15F) - 1.0F,
            WeaponDurabilitySystem.extraWearForMaterial(1.0F), 0.0001F);
        assertEquals(0.12F * ((1.0F / 0.15F) - 1.0F),
            WeaponDurabilitySystem.extraWearForMaterial(0.12F), 0.0001F);
    }
}
