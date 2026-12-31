package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuiverItemTest {
    @Test
    void quiverHasFourDistinctCompartments() {
        assertEquals(4, QuiverCapacity.COMPARTMENTS);
        assertEquals(32, QuiverCapacity.COMPARTMENT_CAPACITY);
        assertEquals(128, QuiverCapacity.TOTAL_CAPACITY);
    }

    @Test
    void eachCompartmentCountIsClampedToItsCapacity() {
        assertEquals(0, QuiverCapacity.clampCompartmentCount(-5, QuiverCapacity.COMPARTMENT_CAPACITY));
        assertEquals(1, QuiverCapacity.clampCompartmentCount(1, QuiverCapacity.COMPARTMENT_CAPACITY));
        assertEquals(32, QuiverCapacity.clampCompartmentCount(32, QuiverCapacity.COMPARTMENT_CAPACITY));
        assertEquals(32, QuiverCapacity.clampCompartmentCount(64, QuiverCapacity.COMPARTMENT_CAPACITY));
    }

    @Test
    void transferFillsOneCompartmentWithoutExceedingItsLimit() {
        assertEquals(32, QuiverCapacity.transferAmount(64, 0, QuiverCapacity.COMPARTMENT_CAPACITY));
        assertEquals(2, QuiverCapacity.transferAmount(64, 30, QuiverCapacity.COMPARTMENT_CAPACITY));
        assertEquals(0, QuiverCapacity.transferAmount(64, 32, QuiverCapacity.COMPARTMENT_CAPACITY));
        assertEquals(0, QuiverCapacity.transferAmount(-5, 0, QuiverCapacity.COMPARTMENT_CAPACITY));
    }
}
