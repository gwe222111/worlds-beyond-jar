package com.worldsbeyond.core;

/** Pure time and sleeping-threshold rules for Worlds Beyond floor dimensions. */
public final class FloorSleepController {
    public static final long DAY_LENGTH = 24_000L;
    public static final long NIGHT_START = 12_542L;
    public static final long NIGHT_END = 23_460L;

    private FloorSleepController() {}

    public static boolean isNight(long dayTime) {
        long timeOfDay = Math.floorMod(dayTime, DAY_LENGTH);
        return timeOfDay >= NIGHT_START && timeOfDay < NIGHT_END;
    }

    /** Returns the next dawn boundary; callers should invoke this only at night. */
    public static long nextMorning(long dayTime) {
        return dayTime + DAY_LENGTH - Math.floorMod(dayTime, DAY_LENGTH);
    }

    /**
     * Mirrors playersSleepingPercentage: values <= 0 still require one sleeper,
     * while values > 100 make skipping impossible.
     */
    public static boolean hasEnoughSleepingPlayers(
        int totalPlayers, int sleepingPlayers, int requiredPercentage
    ) {
        if (totalPlayers <= 0 || sleepingPlayers <= 0 || sleepingPlayers > totalPlayers
            || requiredPercentage > 100) {
            return false;
        }
        return (long) sleepingPlayers * 100L >= (long) totalPlayers * Math.max(0, requiredPercentage);
    }
}
