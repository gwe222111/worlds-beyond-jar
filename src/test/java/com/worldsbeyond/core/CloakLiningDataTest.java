package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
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
        assertEquals(10, CloakLiningItem.Tier.ARCANE.ordinal());
        assertEquals(11, CloakLiningItem.Tier.CRIMSON.ordinal());
        assertEquals(12, CloakLiningItem.Tier.EBONY.ordinal());
        assertEquals(13, CloakLiningItem.Tier.PYRONZYTE.ordinal());
        assertEquals(14, CloakLiningItem.Tier.GAIA.ordinal());
        assertEquals(15, CloakLiningItem.Tier.SANGUINE.ordinal());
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
    void stableTierIdsTakePriorityAndLegacyOrdinalsStillLoad() {
        CompoundTag current = new CompoundTag();
        current.putInt("Tier", 2);
        current.putString("TierId", "gaia_cloak_lining");
        assertEquals(CloakLiningItem.Tier.GAIA, CloakLiningData.tierFromData(current));

        CompoundTag legacy = new CompoundTag();
        legacy.putInt("Tier", 9);
        assertEquals(CloakLiningItem.Tier.EXTRABOTANY, CloakLiningData.tierFromData(legacy));
    }

    @Test
    void fiveNewLiningSpecializationsKeepTheirDistinctRoles() {
        CloakCombatProfile.Stats crimson = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.CRIMSON.ordinal(), 1.0F);
        CloakCombatProfile.Stats ebony = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.EBONY.ordinal(), 1.0F);
        CloakCombatProfile.Stats pyronzyte = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.PYRONZYTE.ordinal(), 1.0F);
        CloakCombatProfile.Stats gaia = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.GAIA.ordinal(), 1.0F);
        CloakCombatProfile.Stats sanguine = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.SANGUINE.ordinal(), 1.0F);

        assertEquals(1.33D, crimson.attackDamage(), 0.0001D);
        assertEquals(1.40D, ebony.armor(), 0.0001D);
        assertEquals(0.49D, ebony.armorToughness(), 0.0001D);
        assertEquals(0.84D, pyronzyte.armor(), 0.0001D);
        assertEquals(1.47D, gaia.armor(), 0.0001D);
        assertEquals(0.56D, gaia.armorToughness(), 0.0001D);
        assertEquals(1.19D, sanguine.attackDamage(), 0.0001D);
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
