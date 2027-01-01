package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SleepRecoveryRulesTest {
    private static final float EPSILON = 0.0001F;

    @Test
    void noArmorAndNoSpecialClothingRestoresAllTiredness() {
        SleepRecoveryRules.Recovery result =
            SleepRecoveryRules.afterSleep(1.0F, false, false);
        assertEquals(0.0F, result.remainingTiredness(), EPSILON);
        assertEquals(0.0F, result.reserve(), EPSILON);
    }

    @Test
    void armorLimitsRecoveryToTwentyPercent() {
        SleepRecoveryRules.Recovery result =
            SleepRecoveryRules.afterSleep(1.0F, true, false);
        assertEquals(0.8F, result.remainingTiredness(), EPSILON);
        assertEquals(0.0F, result.reserve(), EPSILON);
    }

    @Test
    void weaversClothingAddsTwentyPercentagePointsWithArmor() {
        SleepRecoveryRules.Recovery result =
            SleepRecoveryRules.afterSleep(1.0F, true, true);
        assertEquals(0.6F, result.remainingTiredness(), EPSILON);
        assertEquals(0.0F, result.reserve(), EPSILON);
    }

    @Test
    void clothingWithoutArmorCanCreateReserveOfTwentyPercent() {
        SleepRecoveryRules.Recovery result =
            SleepRecoveryRules.afterSleep(1.0F, false, true);
        assertEquals(0.0F, result.remainingTiredness(), EPSILON);
        assertEquals(0.2F, result.reserve(), EPSILON);

        SleepRecoveryRules.Recovery highFatigue =
            SleepRecoveryRules.afterSleep(5.0F, false, true);
        assertEquals(0.2F, highFatigue.reserve(), EPSILON);
    }

    @Test
    void reserveUsesConfiguredSleepThreshold() {
        assertEquals(0.4F, SleepRecoveryRules.reserveCapacity(2.0F), EPSILON);
        SleepRecoveryRules.Recovery result =
            SleepRecoveryRules.afterSleep(2.0F, false, true, 2.0F);
        assertEquals(0.4F, result.reserve(), EPSILON);
    }

    @Test
    void incomingTirednessConsumesReserveBeforeBecomingActive() {
        SleepRecoveryRules.ReserveStep partial =
            SleepRecoveryRules.consumeReserve(0.15F, 0.20F);
        assertEquals(0.0F, partial.tiredness(), EPSILON);
        assertEquals(0.05F, partial.remainingReserve(), EPSILON);

        SleepRecoveryRules.ReserveStep exhausted =
            SleepRecoveryRules.consumeReserve(0.25F, 0.20F);
        assertEquals(0.05F, exhausted.tiredness(), EPSILON);
        assertEquals(0.0F, exhausted.remainingReserve(), EPSILON);
    }

    @Test
    void invalidNumbersCannotCreateNegativeTirednessOrReserve() {
        assertEquals(0.0F, SleepRecoveryRules.afterSleep(
            Float.NaN, false, true).remainingTiredness(), EPSILON);
        assertEquals(0.0F, SleepRecoveryRules.clampReserve(
            Float.POSITIVE_INFINITY, 1.0F), EPSILON);
        assertEquals(0.0F, SleepRecoveryRules.consumeReserve(
            -1.0F, Float.NaN).tiredness(), EPSILON);
    }

    @Test
    void onlyWearableClothingSlotsCount() {
        assertTrue(SleepRecoveryRules.isWeaversClothingSlot("upperwear"));
        assertTrue(SleepRecoveryRules.isWeaversClothingSlot("pants"));
        assertTrue(SleepRecoveryRules.isWeaversClothingSlot("legwear"));
        assertTrue(SleepRecoveryRules.isWeaversClothingSlot("gloves"));
        assertTrue(SleepRecoveryRules.isWeaversClothingSlot("cape"));
        assertTrue(SleepRecoveryRules.isWeaversClothingSlot("head"));
        assertFalse(SleepRecoveryRules.isWeaversClothingSlot("armor_cosmetics"));
        assertFalse(SleepRecoveryRules.isWeaversClothingSlot(null));
    }

    @Test
    void onlyActualWeaversParadiseWearablesGrantTheRestBonus() {
        assertTrue(SleepRecoveryRules.isWeaversClothing("weaversparadise", "shirt_cotton"));
        assertTrue(SleepRecoveryRules.isWeaversClothing("weaversparadise", "cotton_hoodie"));
        assertTrue(SleepRecoveryRules.isWeaversClothing("weaversparadise", "pants_wool"));
        assertTrue(SleepRecoveryRules.isWeaversClothing("weaversparadise", "thigh_highs_silk"));
        assertTrue(SleepRecoveryRules.isWeaversClothing("weaversparadise", "pompon_hat"));
        assertFalse(SleepRecoveryRules.isWeaversClothing("weaversparadise", "cotton_cloth"));
        assertFalse(SleepRecoveryRules.isWeaversClothing("weaversparadise", "cotton_pant_leg"));
        assertFalse(SleepRecoveryRules.isWeaversClothing("weaversparadise", "bottled_dye"));
        assertFalse(SleepRecoveryRules.isWeaversClothing("othermod", "shirt_cotton"));
        assertFalse(SleepRecoveryRules.isWeaversClothing("weaversparadise", null));
    }
}
