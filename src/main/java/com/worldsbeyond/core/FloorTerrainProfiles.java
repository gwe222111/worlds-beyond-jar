package com.worldsbeyond.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Per-floor SRTG continent profiles for the 100-floor campaign.
 *
 * <p>These profiles describe the intended biome/landform mix for every floor.
 * They are deliberately not wired into the dimension JSONs yet: SRTG 1.0.2
 * keeps one process-wide TerrainWorld and one save-wide terraintool/world.json.
 * Registering 100 dimensions against that implementation would let dimensions
 * reuse the wrong terrain definition. See docs/SRTG_MULTI_DIMENSION_DESIGN.md.
 */
public final class FloorTerrainProfiles {
    private static final List<String> ALL_REGIONS = List.of(
        "blue_ridge", "redwood_coast", "colchis", "kweilin_karst", "big_sur",
        "crimean_peninsula", "cape_formentor", "mediterranean_coast", "florida_keys",
        "lake_country", "highland_glens", "cherry_valleys", "dolomites", "bora_bora",
        "the_arctic", "muldrow_glacier", "death_valley", "bateke_plateaus",
        "dells_of_the_wisconsin", "abiod_valley", "ahaggar_mountains", "andes_apurimac",
        "apuseni_mountains", "ben_nevis", "everglades", "grand_tetons",
        "himalayas", "lakes_of_killarney", "lake_kivu", "lena_pillars",
        "las_marismas", "moorea"
    );

    private static final Map<Integer, List<String>> ZONE_REGIONS = Map.ofEntries(
        Map.entry(1, List.of("blue_ridge", "redwood_coast", "highland_glens",
            "dolomites", "apuseni_mountains", "ben_nevis", "grand_tetons",
            "lakes_of_killarney", "dells_of_the_wisconsin", "lake_country")),
        Map.entry(2, List.of("death_valley", "abiod_valley", "ahaggar_mountains",
            "bateke_plateaus", "las_marismas", "cape_formentor", "crimean_peninsula")),
        Map.entry(3, List.of("the_arctic", "muldrow_glacier", "lena_pillars",
            "himalayas", "grand_tetons", "dolomites", "andes_apurimac")),
        Map.entry(4, List.of("bora_bora", "moorea", "everglades", "florida_keys",
            "lake_kivu", "colchis", "redwood_coast")),
        Map.entry(5, List.of("colchis", "crimean_peninsula", "mediterranean_coast",
            "kweilin_karst", "abiod_valley", "cape_formentor", "apuseni_mountains")),
        Map.entry(6, List.of("kweilin_karst", "andes_apurimac", "himalayas",
            "dolomites", "lena_pillars", "ahaggar_mountains", "grand_tetons")),
        Map.entry(7, List.of("andes_apurimac", "himalayas", "big_sur",
            "grand_tetons", "dolomites", "ben_nevis", "crimean_peninsula")),
        Map.entry(8, List.of("the_arctic", "death_valley", "kweilin_karst",
            "muldrow_glacier", "ahaggar_mountains", "bora_bora", "lena_pillars")),
        Map.entry(9, List.of("blue_ridge", "redwood_coast", "colchis", "kweilin_karst",
            "big_sur", "crimean_peninsula", "cape_formentor", "mediterranean_coast",
            "the_arctic", "muldrow_glacier", "death_valley", "andes_apurimac",
            "himalayas", "everglades", "lake_kivu", "lena_pillars", "moorea")),
        Map.entry(10, List.of("blue_ridge", "redwood_coast", "colchis",
            "kweilin_karst", "big_sur", "dolomites", "andes_apurimac",
            "grand_tetons", "himalayas"))
    );

    private FloorTerrainProfiles() {}

    /**
     * Returns the region weights for the selected floor. A fresh immutable map
     * is returned and contains every SRTG region, including explicit zeroes.
     */
    public static Map<String, Double> weightsForFloor(int floor) {
        int safeFloor = Math.max(1, Math.min(100, floor));
        int zone = safeFloor == 100 ? 10 : ((safeFloor - 1) / 10) + 1;
        List<String> active = ZONE_REGIONS.get(zone);
        Map<String, Double> weights = new LinkedHashMap<>();
        for (String region : ALL_REGIONS) {
            // Floors in the same ten-floor zone share a biome family, but not
            // an identical continent mix. The deterministic multiplier keeps
            // each floor recognizable while giving it its own regional balance.
            double weight = active.contains(region)
                ? 0.90 + unitValue(seedForFloor(0x574F524C445342L, safeFloor) ^ region.hashCode()) * 0.20
                : 0.0;
            weights.put(region, weight);
        }
        // Keep coastal island terrain less common than the main landforms.
        if (zone == 1) weights.put("florida_keys", 0.7);
        if (zone == 4) {
            weights.put("bora_bora", 1.4);
            weights.put("moorea", 1.4);
        }
        if (zone == 8) {
            weights.put("the_arctic", 1.3);
            weights.put("death_valley", 1.3);
        }
        if (zone == 9) {
            weights.put("the_arctic", 0.65);
            weights.put("muldrow_glacier", 0.65);
        }
        if (zone == 10) {
            weights.put("blue_ridge", 1.5);
            weights.put("dolomites", 1.5);
        }
        return Map.copyOf(weights);
    }

    /**
     * Derives a reproducible terrain seed for one floor from the world's seed.
     *
     * <p>Every floor receives a distinct deterministic seed while the same save
     * always recreates the same floor. This must be passed to an isolated
     * per-dimension SRTG context; it is not safe to use with SRTG's current
     * process-wide singleton until that isolation is implemented.
     */
    public static long seedForFloor(long worldSeed, int floor) {
        int safeFloor = Math.max(1, Math.min(100, floor));
        long value = worldSeed ^ (0x9E3779B97F4A7C15L * safeFloor);
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    /** A stable value in [0, 1), derived without depending on runtime randomness. */
    private static double unitValue(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (value >>> 11) * 0x1.0p-53;
    }

    /** The SRTG region identifiers known to this profile catalog. */
    public static List<String> regionIds() {
        return ALL_REGIONS;
    }
}
