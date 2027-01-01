package com.worldsbeyond.core;

import java.util.Map;
import java.util.Set;

/** Server-side race/pantheon compatibility guard, mirroring the generated Origins patron layer. */
public final class RacePatronCompatibility {
    private static final Map<String, Set<DivineCatalog.Pantheon>> COMPATIBILITY = Map.ofEntries(
        Map.entry("human", Set.of(DivineCatalog.Pantheon.GREEK, DivineCatalog.Pantheon.EGYPTIAN, DivineCatalog.Pantheon.NORSE)),
        Map.entry("elf", Set.of(DivineCatalog.Pantheon.CELTIC, DivineCatalog.Pantheon.NORSE,
            DivineCatalog.Pantheon.SLAVIC, DivineCatalog.Pantheon.JAPANESE)),
        Map.entry("dwarf", Set.of(DivineCatalog.Pantheon.NORSE, DivineCatalog.Pantheon.GREEK,
            DivineCatalog.Pantheon.SLAVIC, DivineCatalog.Pantheon.MESOPOTAMIAN)),
        Map.entry("orc", Set.of(DivineCatalog.Pantheon.SLAVIC, DivineCatalog.Pantheon.AZTEC,
            DivineCatalog.Pantheon.HINDU, DivineCatalog.Pantheon.NORSE)),
        Map.entry("beastfolk", Set.of(DivineCatalog.Pantheon.JAPANESE)),
        Map.entry("dragonborn", Set.of(DivineCatalog.Pantheon.CHINESE, DivineCatalog.Pantheon.AZTEC,
            DivineCatalog.Pantheon.GREEK, DivineCatalog.Pantheon.POLYNESIAN)),
        Map.entry("fairy", Set.of(DivineCatalog.Pantheon.CELTIC, DivineCatalog.Pantheon.JAPANESE,
            DivineCatalog.Pantheon.GREEK, DivineCatalog.Pantheon.NORSE)),
        Map.entry("undead", Set.of(DivineCatalog.Pantheon.EGYPTIAN, DivineCatalog.Pantheon.GREEK,
            DivineCatalog.Pantheon.JAPANESE, DivineCatalog.Pantheon.NORSE)),
        Map.entry("construct", Set.of(DivineCatalog.Pantheon.CHINESE, DivineCatalog.Pantheon.GREEK,
            DivineCatalog.Pantheon.MESOPOTAMIAN, DivineCatalog.Pantheon.SLAVIC)),
        Map.entry("sea_folk", Set.of(DivineCatalog.Pantheon.POLYNESIAN, DivineCatalog.Pantheon.GREEK,
            DivineCatalog.Pantheon.JAPANESE, DivineCatalog.Pantheon.AZTEC)),
        Map.entry("winged", Set.of(DivineCatalog.Pantheon.EGYPTIAN, DivineCatalog.Pantheon.GREEK,
            DivineCatalog.Pantheon.NORSE, DivineCatalog.Pantheon.CELTIC)),
        Map.entry("giant_descendant", Set.of(DivineCatalog.Pantheon.NORSE, DivineCatalog.Pantheon.GREEK,
            DivineCatalog.Pantheon.POLYNESIAN, DivineCatalog.Pantheon.SLAVIC)),
        Map.entry("shadowborn", Set.of(DivineCatalog.Pantheon.GREEK, DivineCatalog.Pantheon.EGYPTIAN,
            DivineCatalog.Pantheon.JAPANESE, DivineCatalog.Pantheon.MESOPOTAMIAN)),
        Map.entry("demonborn", Set.of(DivineCatalog.Pantheon.MESOPOTAMIAN, DivineCatalog.Pantheon.HINDU,
            DivineCatalog.Pantheon.AZTEC, DivineCatalog.Pantheon.EGYPTIAN))
    );
    private static final Set<String> BEASTFOLK_DEITIES =
        Set.of("inari", "amaterasu", "susanoo", "tsukuyomi");

    private RacePatronCompatibility() {}

    public static boolean isKnownRace(String raceId) {
        return raceId != null && COMPATIBILITY.containsKey(raceId);
    }

    public static Set<String> raceIds() {
        return COMPATIBILITY.keySet();
    }

    public static boolean isCompatible(String raceId, DivineCatalog.Deity deity) {
        if (deity == null) return false;
        Set<DivineCatalog.Pantheon> pantheons = COMPATIBILITY.get(raceId);
        if (pantheons == null || !pantheons.contains(deity.pantheon())) return false;
        return !raceId.equals("beastfolk") || BEASTFOLK_DEITIES.contains(deity.id());
    }
}
