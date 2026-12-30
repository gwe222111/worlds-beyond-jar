package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompactRangedWeaponProfileTest {
    @Test
    void fractionalSpeedAccumulatorAddsFifteenTicksPerHundredTicks() {
        int remainder = 0;
        int extraTicks = 0;
        for (int i = 0; i < 100; i++) {
            if (CompactRangedWeaponProfile.consumeExtraUseTick(remainder)) extraTicks++;
            remainder = CompactRangedWeaponProfile.nextUseTickRemainder(remainder);
        }
        assertEquals(15, extraTicks);
        assertEquals(0, remainder);
    }

    @Test
    void compactShotsKeepEightyPercentOfOriginalDamage() {
        assertEquals(8.0D, CompactRangedWeaponProfile.scaleDamage(10.0D), 0.000001D);
        assertEquals(1.6D, CompactRangedWeaponProfile.scaleDamage(2.0D), 0.000001D);
    }

    @Test
    void compactCopyKeepsTheOriginalItemAndExistingNbt() {
        ItemStack original = new ItemStack(Items.BOW);
        original.getOrCreateTag().putString("ModOwnedData", "preserve-me");

        ItemStack compact = CompactRangedWeaponProfile.createCompactCopy(original);

        assertNotSame(original, compact);
        assertEquals(Items.BOW, compact.getItem());
        assertTrue(CompactRangedWeaponProfile.isCompact(compact));
        assertFalse(CompactRangedWeaponProfile.isCompact(original));
        assertEquals("preserve-me", compact.getTag().getString("ModOwnedData"));
    }

    @Test
    void invalidOrNonPositiveDamageIsSafe() {
        assertEquals(0.0D, CompactRangedWeaponProfile.scaleDamage(0.0D));
        assertEquals(0.0D, CompactRangedWeaponProfile.scaleDamage(-4.0D));
        assertEquals(0.0D, CompactRangedWeaponProfile.scaleDamage(Double.NaN));
        assertEquals(0.0D, CompactRangedWeaponProfile.scaleDamage(Double.POSITIVE_INFINITY));
    }

    @Test
    void useDurationIsShortenedByApproximatelyFifteenPercent() {
        assertEquals(17, CompactRangedWeaponProfile.acceleratedUseTicks(20));
        assertEquals(22, CompactRangedWeaponProfile.acceleratedUseTicks(25));
        assertEquals(9, CompactRangedWeaponProfile.acceleratedUseTicks(10));
    }

    @Test
    void durationNeverBecomesZeroAndNonPositiveSentinelsArePreserved() {
        assertEquals(1, CompactRangedWeaponProfile.acceleratedUseTicks(1));
        assertEquals(0, CompactRangedWeaponProfile.acceleratedUseTicks(0));
        assertEquals(-1, CompactRangedWeaponProfile.acceleratedUseTicks(-1));
    }
}
