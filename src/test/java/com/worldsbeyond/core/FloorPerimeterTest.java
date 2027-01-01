package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FloorPerimeterTest {
    @Test
    void heightmapExclusiveYIsConvertedToTheHighestSolidBlock() {
        assertEquals(63, FloorPerimeter.wallTopFromHeightmap(64));
        assertEquals(319, FloorPerimeter.wallTopFromHeightmap(320));
        assertEquals(-1, FloorPerimeter.wallTopFromHeightmap(0));
    }
}
