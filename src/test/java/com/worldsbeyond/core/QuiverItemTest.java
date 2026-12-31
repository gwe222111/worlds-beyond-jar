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
        assertEquals(0, QuiverItem.clampCompartmentCount(-5));
        assertEquals(1, QuiverItem.clampCompartmentCount(1));
        assertEquals(32, QuiverItem.clampCompartmentCount(32));
        assertEquals(32, QuiverItem.clampCompartmentCount(64));
    }
}
