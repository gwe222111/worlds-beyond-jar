package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FiveSlotHotbarRulesTest {
    @Test
    void clampsSelectionToFiveActiveSlots() {
        assertEquals(0, FiveSlotHotbarRules.clampSelectedSlot(-1));
        assertEquals(0, FiveSlotHotbarRules.clampSelectedSlot(0));
        assertEquals(4, FiveSlotHotbarRules.clampSelectedSlot(4));
        assertEquals(4, FiveSlotHotbarRules.clampSelectedSlot(5));
        assertEquals(4, FiveSlotHotbarRules.clampSelectedSlot(8));
        assertEquals(4, FiveSlotHotbarRules.clampSelectedSlot(Integer.MAX_VALUE));
    }

    @Test
    void wrapsMouseWheelWithinFiveSlots() {
        assertEquals(4, FiveSlotHotbarRules.scrollSelectedSlot(0, 1.0D));
        assertEquals(0, FiveSlotHotbarRules.scrollSelectedSlot(4, -1.0D));
        assertEquals(2, FiveSlotHotbarRules.scrollSelectedSlot(3, 1.0D));
        assertEquals(4, FiveSlotHotbarRules.scrollSelectedSlot(3, -1.0D));
    }

    @Test
    void ignoresEmptyScrollAndRejectsReserveSlots() {
        assertEquals(3, FiveSlotHotbarRules.scrollSelectedSlot(3, 0.0D));
        assertEquals(3, FiveSlotHotbarRules.scrollSelectedSlot(3, Double.NaN));
        assertEquals(3, FiveSlotHotbarRules.scrollSelectedSlot(3, Double.POSITIVE_INFINITY));
        assertTrue(FiveSlotHotbarRules.isActiveSlot(0));
        assertTrue(FiveSlotHotbarRules.isActiveSlot(4));
        assertFalse(FiveSlotHotbarRules.isActiveSlot(5));
        assertFalse(FiveSlotHotbarRules.isActiveSlot(8));
    }

    @Test
    void removesOnlyTheFourLegacyHotbarIndices() {
        assertFalse(FiveSlotHotbarRules.isRemovedHotbarSlot(4));
        assertTrue(FiveSlotHotbarRules.isRemovedHotbarSlot(5));
        assertTrue(FiveSlotHotbarRules.isRemovedHotbarSlot(6));
        assertTrue(FiveSlotHotbarRules.isRemovedHotbarSlot(7));
        assertTrue(FiveSlotHotbarRules.isRemovedHotbarSlot(8));
        assertFalse(FiveSlotHotbarRules.isRemovedHotbarSlot(9));
        assertFalse(FiveSlotHotbarRules.isRemovedHotbarSlot(35));
    }
}
