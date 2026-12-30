package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompactRangedCuriosCompatTest {
    @Test
    void onlyEternalTalesBowAndCrossbowRegistryPathsAreAccepted() {
        assertTrue(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", "ancient_bow"));
        assertTrue(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", "siege_crossbow"));
        assertFalse(CompactRangedCuriosCompat.isRangedRegistryPath("minecraft", "bow"));
        assertFalse(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", "iron_sword"));
        assertFalse(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", null));
    }
}
