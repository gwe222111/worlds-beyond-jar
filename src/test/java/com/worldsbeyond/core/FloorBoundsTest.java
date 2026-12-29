package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FloorBoundsTest {
    @Test
    void playableAreaIsExactlyTwoThousandFortyEightBlocksAcross() {
        assertTrue(FloorBounds.contains(0, 0,
            FloorBounds.MIN_OFFSET, FloorBounds.MIN_OFFSET, 0));
        assertTrue(FloorBounds.contains(0, 0,
            FloorBounds.MAX_OFFSET, FloorBounds.MAX_OFFSET, 0));
        assertFalse(FloorBounds.contains(0, 0,
            FloorBounds.MIN_OFFSET - 1, 0, 0));
        assertFalse(FloorBounds.contains(0, 0,
            FloorBounds.MAX_OFFSET + 1, 0, 0));
    }

    @Test
    void safetyMarginShrinksAllFourEdgesSymmetrically() {
        assertFalse(FloorBounds.contains(100, -100,
            100 + FloorBounds.MIN_OFFSET, -100, 1));
        assertFalse(FloorBounds.contains(100, -100,
            100 + FloorBounds.MAX_OFFSET, -100, 1));
        assertTrue(FloorBounds.contains(100, -100,
            100 + FloorBounds.MIN_OFFSET + 1, -100 + FloorBounds.MAX_OFFSET - 1, 1));
    }

    @Test
    void impossibleMarginsNeverProduceAnInvertedPlayableArea() {
        assertFalse(FloorBounds.contains(0, 0, 0, 0, FloorBounds.SIZE));
    }
}
