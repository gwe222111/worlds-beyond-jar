package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
        assertEquals(16, CloakLiningItem.Tier.FROSTBOUND.ordinal());
        assertEquals(17, CloakLiningItem.Tier.PYREBOUND.ordinal());
        assertEquals(18, CloakLiningItem.Tier.ELDRITCH.ordinal());
        assertEquals(19, CloakLiningItem.Tier.ELEMENTIUM.ordinal());
        assertEquals(20, CloakLiningItem.Tier.SHADOWIUM.ordinal());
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
    void unknownVersionedTierIdsAreNotReinterpretedAsAnotherLining() {
        CompoundTag missing = new CompoundTag();
        assertNull(CloakLiningData.tierFromData(missing));

        CompoundTag future = new CompoundTag();
        future.putInt("SchemaVersion", 1);
        future.putInt("Tier", CloakLiningItem.Tier.COTTON.ordinal());
        future.putString("TierId", "future_material_cloak_lining");
        assertNull(CloakLiningData.tierFromData(future));
    }

    @Test
    void appliedCloakQualityIsNormalizedAndUsesSafeFallbacks() {
        assertEquals(0.65F, CloakLiningQuality.qualityFromData(new CompoundTag()), 0.0001F);

        CompoundTag applied = new CompoundTag();
        applied.putFloat("Quality", 1.0F);
        assertEquals(1.0F, CloakLiningQuality.qualityFromData(applied), 0.0001F);

        applied.putFloat("Quality", 0.65F);
        assertEquals(0.65F, CloakLiningQuality.qualityFromData(applied), 0.0001F);

        applied.putFloat("Quality", 65.0F);
        assertEquals(0.65F, CloakLiningQuality.qualityFromData(applied), 0.0001F);

        applied.putFloat("Quality", Float.NaN);
        assertEquals(0.65F, CloakLiningQuality.qualityFromData(applied), 0.0001F);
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
    void elementalBotanicalAndEldritchTiersRetainDistinctFiveStarCombatRoles() {
        CloakCombatProfile.Stats frost = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.FROSTBOUND.ordinal(), 1.0F);
        CloakCombatProfile.Stats pyre = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.PYREBOUND.ordinal(), 1.0F);
        CloakCombatProfile.Stats eldritch = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.ELDRITCH.ordinal(), 1.0F);
        CloakCombatProfile.Stats elementium = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.ELEMENTIUM.ordinal(), 1.0F);
        CloakCombatProfile.Stats shadowium = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.SHADOWIUM.ordinal(), 1.0F);

        assertEquals(1.26D, frost.armor(), 0.0001D);
        assertEquals(1.33D, pyre.attackDamage(), 0.0001D);
        assertEquals(1.61D, eldritch.attackDamage(), 0.0001D);
        assertEquals(1.61D, elementium.armor(), 0.0001D);
        assertEquals(1.47D, shadowium.attackDamage(), 0.0001D);
    }

    @Test
    void botanicalAndIronSpellLiningsGrantQualityScaledManaAndSpellPower() {
        CloakLiningData.MagicStats botania = CloakLiningData.withLining(
            CloakLiningData.MagicStats.ZERO, CloakLiningItem.Tier.BOTANIA.ordinal(), 1.0F);
        CloakLiningData.MagicStats arcane = CloakLiningData.withLining(
            CloakLiningData.MagicStats.ZERO, CloakLiningItem.Tier.ARCANE.ordinal(), 1.0F);
        CloakLiningData.MagicStats gaia = CloakLiningData.withLining(
            CloakLiningData.MagicStats.ZERO, CloakLiningItem.Tier.GAIA.ordinal(), 1.0F);

        assertEquals(49.0D, botania.maxMana(), 0.0001D);
        assertEquals(0.14D, botania.manaRegen(), 0.0001D);
        assertEquals(0.07D, botania.spellPower(), 0.0001D);
        assertEquals(56.0D, arcane.maxMana(), 0.0001D);
        assertEquals(0.112D, arcane.manaRegen(), 0.0001D);
        assertEquals(0.14D, arcane.spellPower(), 0.0001D);
        assertEquals(91.0D, gaia.maxMana(), 0.0001D);
    }

    @Test
    void dragonScaleTiersAreAppendedWithoutChangingEarlierTierNumbers() {
        assertEquals(20, CloakLiningItem.Tier.SHADOWIUM.ordinal());
        assertEquals(21, CloakLiningItem.Tier.DRAGON_RED.ordinal());
        assertEquals(32, CloakLiningItem.Tier.DRAGON_BLACK.ordinal());
        assertEquals("dragon_red_cloak_lining", CloakLiningItem.Tier.DRAGON_RED.itemId());
        assertEquals("dragon_amethyst_cloak_lining", CloakLiningItem.Tier.DRAGON_AMETHYST.itemId());
        assertEquals("dragon_black_cloak_lining", CloakLiningItem.Tier.DRAGON_BLACK.itemId());

        CloakCombatProfile.Stats red = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.DRAGON_RED.ordinal(), 1.0F);
        CloakCombatProfile.Stats white = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.DRAGON_WHITE.ordinal(), 1.0F);
        CloakCombatProfile.Stats black = CloakLiningData.withLining(
            new CloakCombatProfile.Stats(0.0D, 0.0D, 0.0D),
            CloakLiningItem.Tier.DRAGON_BLACK.ordinal(), 1.0F);

        assertEquals(1.12D, red.attackDamage(), 0.0001D);
        assertEquals(1.33D, white.armor(), 0.0001D);
        assertEquals(1.54D, black.attackDamage(), 0.0001D);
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
