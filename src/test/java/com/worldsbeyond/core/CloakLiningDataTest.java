package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CloakLiningDataTest {
    @Test
    void fabricQualityScalesTheLiningBonus() {
        CloakThermalProfile.Resistance result = CloakLiningData.withLining(
            new CloakThermalProfile.Resistance(0.18D, 0.10D),
            CloakLiningItem.Tier.TIDAL.ordinal(), 1.0F);

        assertEquals(0.285D, result.cold(), 0.0001D);
        assertEquals(0.128D, result.heat(), 0.0001D);
    }

    @Test
    void fiveStarQualityScalesTheCombatBonuses() {
        CloakCombatProfile.Stats result = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.2D, 0.5D, 0.0D),
            CloakLiningItem.Tier.STORM.ordinal(), 1.0F);

        assertEquals(0.76D, result.attackDamage(), 0.0001D);
        assertEquals(0.99D, result.armor(), 0.0001D);
        assertEquals(0.07D, result.armorToughness(), 0.0001D);
    }

    @Test
    void botaniaAndExtraBotanyLiningsHaveDistinctProgressionAndKeepExistingOrdinals() {
        assertEquals(7, CloakLiningItem.Tier.ICHOR.ordinal());
        assertEquals(8, CloakLiningItem.Tier.BOTANIA.ordinal());
        assertEquals(9, CloakLiningItem.Tier.EXTRABOTANY.ordinal());
        assertEquals("botania_cloak_lining", CloakLiningItem.Tier.BOTANIA.itemId());
        assertEquals("extrabotany_cloak_lining", CloakLiningItem.Tier.EXTRABOTANY.itemId());
    }

    @Test
    void extraBotanyLiningHasHigherEndgameDefenceThanBotaniaLining() {
        CloakCombatProfile.Stats botanical = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.BOTANIA.ordinal(), 1.0F);
        CloakCombatProfile.Stats extraBotany = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.EXTRABOTANY.ordinal(), 1.0F);

        assertEquals(1.19D, botanical.armor(), 0.0001D);
        assertEquals(1.33D, extraBotany.armor(), 0.0001D);
        assertEquals(0.42D, extraBotany.armorToughness(), 0.0001D);
    }

    @Test
    void finalTemperatureBonusesRespectTheThirtyTwoPercentCap() {
        CloakThermalProfile.Resistance result = CloakLiningData.withLining(
            new CloakThermalProfile.Resistance(0.22D, 0.22D),
            CloakLiningItem.Tier.ICHOR.ordinal(), 1.0F);

        assertEquals(0.32D, result.cold(), 0.0001D);
        assertEquals(0.32D, result.heat(), 0.0001D);
    }
}
