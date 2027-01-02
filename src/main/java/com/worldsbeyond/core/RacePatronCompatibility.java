package com.worldsbeyond.core;

import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;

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

    private static final Map<String, List<DivineCatalog.Deity>> DEITIES_BY_RACE =
        buildDeityIndex();
    private static final Map<String, Set<String>> DEITY_IDS_BY_RACE =
        DEITIES_BY_RACE.entrySet().stream().collect(Collectors.toUnmodifiableMap(
            Map.Entry::getKey,
            entry -> entry.getValue().stream().map(DivineCatalog.Deity::id)
                .collect(Collectors.toUnmodifiableSet())));

    private RacePatronCompatibility() {}

    private static Map<String, List<DivineCatalog.Deity>> buildDeityIndex() {
        Map<String, List<DivineCatalog.Deity>> index = new LinkedHashMap<>();
        for (String raceId : COMPATIBILITY.keySet()) {
            List<DivineCatalog.Deity> compatible = DivineCatalog.all().stream()
                .filter(deity -> COMPATIBILITY.get(raceId).contains(deity.pantheon()))
                .filter(deity -> !raceId.equals("beastfolk")
                    || BEASTFOLK_DEITIES.contains(deity.id()))
                .toList();
            index.put(raceId, compatible);
        }
        return Map.copyOf(index);
    }

    public static boolean isKnownRace(String raceId) {
        return raceId != null && DEITIES_BY_RACE.containsKey(raceId);
    }

    public static Set<String> raceIds() {
        return DEITIES_BY_RACE.keySet();
    }

    /** Immutable, pre-filtered patron list for a race-selection or patron-selection screen. */
    public static List<DivineCatalog.Deity> compatibleDeities(String raceId) {
        return raceId == null ? List.of() : DEITIES_BY_RACE.getOrDefault(raceId, List.of());
    }

    /** Race IDs in a stable UI order. */
    public static List<String> allRaceIds() {
        return List.of("human","elf","dwarf","orc","beastfolk","dragonborn","fairy",
            "undead","construct","sea_folk","winged","giant_descendant","shadowborn","demonborn");
    }

    /** Races compatible with a previously chosen legacy patron, used during save migration. */
    public static List<String> compatibleRaceIds(String deityId) {
        if (deityId == null || DivineCatalog.byId(deityId) == null) return allRaceIds();
        return allRaceIds().stream()
            .filter(raceId -> DEITY_IDS_BY_RACE.getOrDefault(raceId, Set.of()).contains(deityId))
            .toList();
    }

    public static boolean isCompatible(String raceId, DivineCatalog.Deity deity) {
        if (deity == null || raceId == null) return false;
        return DEITY_IDS_BY_RACE.getOrDefault(raceId, Set.of()).contains(deity.id());
    }
}
