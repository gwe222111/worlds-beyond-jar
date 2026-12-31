package com.worldsbeyond.client;

/** Coordinate conversion helpers for Antique Atlas' global subtile grid. */
public final class AtlasMapCoordinates {
    private AtlasMapCoordinates() {}

    /**
     * Antique Atlas stores each chunk as a 2x2 grid of 4px subtiles. Subtile
     * positions are global; subtract the queried chunk rectangle's origin.
     */
    public static int subtilePixelOffset(int globalSubtile, int minChunk) {
        return (globalSubtile - minChunk * 2) * 4;
    }

    /** Center of a chunk tile in the same 8px-per-chunk viewport grid. */
    public static int chunkCenterPixelOffset(int chunk, int minChunk) {
        return (chunk - minChunk) * 8 + 4;
    }
}
