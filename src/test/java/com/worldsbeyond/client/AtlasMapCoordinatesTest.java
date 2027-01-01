package com.worldsbeyond.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AtlasMapCoordinatesTest {
    @Test
    void globalSubtileCoordinatesAreTranslatedIntoViewportLocalPixels() {
        assertEquals(0, AtlasMapCoordinates.subtilePixelOffset(40, 20));
        assertEquals(4, AtlasMapCoordinates.subtilePixelOffset(41, 20));
        assertEquals(220, AtlasMapCoordinates.subtilePixelOffset(95, 20));
    }

    @Test
    void playerChunkCenterUsesTheSameEightPixelChunkGrid() {
        assertEquals(4, AtlasMapCoordinates.chunkCenterPixelOffset(20, 20));
        assertEquals(116, AtlasMapCoordinates.chunkCenterPixelOffset(34, 20));
        assertEquals(220, AtlasMapCoordinates.chunkCenterPixelOffset(47, 20));
    }
}
