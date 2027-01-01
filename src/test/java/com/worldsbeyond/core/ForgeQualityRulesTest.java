package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForgeQualityRulesTest {
    @Test
    void normalizesThirdPartyQualityScales() {
        assertEquals(75, ForgeQualityRules.normalizeScore(0.75D));
        assertEquals(70, ForgeQualityRules.normalizeScore(7.0D));
        assertEquals(85, ForgeQualityRules.normalizeScore(85.0D));
        assertEquals(100, ForgeQualityRules.normalizeScore(125.0D));
        assertEquals(-1, ForgeQualityRules.normalizeScore(Double.NaN));
    }
    @Test
    void combinesBothForgeGradesAndPlayerProgression() {
        assertEquals(78, ForgeQualityRules.overallQuality(80, 60, 3, 3));
        assertEquals(74, ForgeQualityRules.overallQuality(70, -1, 2, 2));
        assertEquals(45, ForgeQualityRules.overallQuality(-1, -1, 1, 1));
        assertEquals(100, ForgeQualityRules.overallQuality(100, 100, 6, 5));
    }
    @Test
    void boundsCombatAndMiningBonuses() {
        assertEquals(1.0F, ForgeQualityRules.damageMultiplier(-1), 0.0001F);
        assertEquals(1.05F, ForgeQualityRules.damageMultiplier(100), 0.0001F);
        assertEquals(1.04F, ForgeQualityRules.miningMultiplier(100), 0.0001F);
        assertEquals(1.0F, ForgeQualityRules.miningMultiplier(0), 0.0001F);
    }

    @Test
    void combatAndMiningBonusesOnlyApplyToEligibleEquipment() {
        assertEquals(1.05F, ForgeQualityRules.damageMultiplier(100, true), 0.0001F);
        assertEquals(1.0F, ForgeQualityRules.damageMultiplier(100, false), 0.0001F);
        assertEquals(1.04F, ForgeQualityRules.miningMultiplier(100, true), 0.0001F);
        assertEquals(1.0F, ForgeQualityRules.miningMultiplier(100, false), 0.0001F);
    }

    @Test
    void raceEvolutionAndForgeAlignedPatronsImproveCraftQualityWithinACap() {
        assertEquals(0, ForgeQualityRules.heritageQualityBonus("human", "maui", 0));
        assertEquals(7, ForgeQualityRules.heritageQualityBonus("dwarf", "hephaestus", 1));
        assertEquals(10, ForgeQualityRules.heritageQualityBonus("dwarf", "svarog", 4));
        assertEquals(6, ForgeQualityRules.heritageQualityBonus("construct", "athena", 3));
        assertEquals(5, ForgeQualityRules.heritageQualityBonus("dragonborn", "", 4));
    }


    @Test
    void forgedArmorAddsCappedMitigationWithoutReplacingVanillaArmor() {
        assertEquals(1.0F, ForgeQualityRules.armorDamageMultiplier(0), 0.0001F);
        assertEquals(0.99F, ForgeQualityRules.armorDamageMultiplier(100), 0.0001F);
        assertEquals(0.98F, ForgeQualityRules.armorDamageMultiplier(200), 0.0001F);
        assertEquals(0.96F, ForgeQualityRules.armorDamageMultiplier(400), 0.0001F);
        assertEquals(0.96F, ForgeQualityRules.armorDamageMultiplier(900), 0.0001F);
    }

    @Test
    void forgedDurabilityReducesCustomWearAndSlowsExposureWear() {
        assertEquals(1.0F, ForgeQualityRules.durabilityWearMultiplier(0), 0.0001F);
        assertEquals(0.875F, ForgeQualityRules.durabilityWearMultiplier(50), 0.0001F);
        assertEquals(0.75F, ForgeQualityRules.durabilityWearMultiplier(100), 0.0001F);
        assertEquals(12000, ForgeQualityRules.exposureWearIntervalTicks(12000, 0));
        assertEquals(13800, ForgeQualityRules.exposureWearIntervalTicks(12000, 50));
        assertEquals(15600, ForgeQualityRules.exposureWearIntervalTicks(12000, 100));
        assertEquals(15600, ForgeQualityRules.exposureWearIntervalTicks(12000, 180));
    }

    @Test
    void calculatesSixMasteryRanksWithoutUnboundedProgression() {
        assertEquals(1, ForgeQualityRules.masteryLevel(0));
        assertEquals(2, ForgeQualityRules.masteryLevel(100));
        assertEquals(3, ForgeQualityRules.masteryLevel(250));
        assertEquals(4, ForgeQualityRules.masteryLevel(450));
        assertEquals(5, ForgeQualityRules.masteryLevel(700));
        assertEquals(6, ForgeQualityRules.masteryLevel(2000));
        assertEquals(100, ForgeQualityRules.nextMasteryThreshold(99));
        assertEquals(1000, ForgeQualityRules.nextMasteryThreshold(1000));
    }
}
