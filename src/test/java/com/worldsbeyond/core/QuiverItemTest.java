package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuiverItemTest {
    @Test
    void quiverHasFourDistinctCompartments() {
        assertEquals(4, QuiverItem.COMPARTMENTS);
        assertEquals(32, QuiverItem.COMPARTMENT_CAPACITY);
        assertEquals(128, QuiverItem.TOTAL_CAPACITY);
    }

    @Test
    void eachCompartmentCountIsClampedToItsCapacity() {
        assertEquals(0, QuiverCapacity.clampCompartmentCount(-5));
        assertEquals(1, QuiverItem.clampCompartmentCount(1));
        assertEquals(32, QuiverItem.clampCompartmentCount(32));
        assertEquals(32, QuiverItem.clampCompartmentCount(64));
    } 
    @Test
    void transferFillsOneCompartmentWithoutExceedingItsLimit() {
        assertEquals(32, QuiverCapacity.transferAmount(64, 0, 32));
        assertEquals(2, QuiverCapacity.transferAmount(64, 30, 32));
        assertEquals(0, QuiverCapacity.transferAmount(64, 32, 32));
        assertEquals(0, QuiverCapacity.transferAmount(-5, 0, 32));
    }

}
