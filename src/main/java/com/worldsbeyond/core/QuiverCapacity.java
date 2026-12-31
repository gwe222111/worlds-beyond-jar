package com.worldsbeyond.core;

/** Pure arithmetic for quiver compartments; deliberately independent of Minecraft registries. */
public final class QuiverCapacity {
    public static final int COMPARTMENTS = 4;
    public static final int COMPARTMENT_CAPACITY = 32;
    public static final int TOTAL_CAPACITY = COMPARTMENTS * COMPARTMENT_CAPACITY;

    private QuiverCapacity() {}

    public static int clampCompartmentCount(int count, int capacity) {
        return Math.max(0, Math.min(Math.max(0, capacity), count));
    }

    public static int transferAmount(int sourceCount, int compartmentCount, int capacity) {
        int room = Math.max(0, capacity - clampCompartmentCount(compartmentCount, capacity));
        return Math.min(Math.max(0, sourceCount), room);
    }
}
