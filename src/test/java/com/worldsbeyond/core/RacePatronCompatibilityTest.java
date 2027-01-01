package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RacePatronCompatibilityTest {
    @Test
    void beastfolkOnlyReceiveTheFourApprovedJapanesePatrons() {
        for (String id : new String[]{"inari","amaterasu","susanoo","tsukuyomi"}) {
            assertTrue(RacePatronCompatibility.isCompatible("beastfolk", DivineCatalog.byId(id)), id);
        }
        for (String id : new String[]{"izanagi","izanami","raijin","fuujin"}) {
            assertFalse(RacePatronCompatibility.isCompatible("beastfolk", DivineCatalog.byId(id)), id);
        }
    }

    @Test
    void compatibilityMatchesPantheonForOtherRaces() {
        assertTrue(RacePatronCompatibility.isCompatible("dwarf", DivineCatalog.byId("thor")));
        assertFalse(RacePatronCompatibility.isCompatible("dwarf", DivineCatalog.byId("inari")));
        assertTrue(RacePatronCompatibility.isCompatible("sea_folk", DivineCatalog.byId("tangaroa")));
        assertFalse(RacePatronCompatibility.isCompatible("sea_folk", DivineCatalog.byId("odin")));
        assertFalse(RacePatronCompatibility.isCompatible("unknown", DivineCatalog.byId("zeus")));
    }

    @Test
    void deityCatalogIndexesAreStableAndComplete() {
        assertSame(DivineCatalog.byPantheon(DivineCatalog.Pantheon.GREEK),
            DivineCatalog.byPantheon(DivineCatalog.Pantheon.GREEK));
        assertSame(DivineCatalog.byId("zeus"), DivineCatalog.byId("zeus"));
        assertNull(DivineCatalog.byId("missing"));
        assertEquals(65, DivineCatalog.all().size());
        assertEquals(9, DivineCatalog.byPantheon(DivineCatalog.Pantheon.GREEK).size());
    }

    @Test
    void compatibleDeityListsArePrecomputedAndMatchTheCompatibilityGuard() {
        var dwarfChoices = RacePatronCompatibility.compatibleDeities("dwarf");
        assertSame(dwarfChoices, RacePatronCompatibility.compatibleDeities("dwarf"));
        assertFalse(dwarfChoices.isEmpty());
        assertTrue(dwarfChoices.stream().allMatch(deity ->
            RacePatronCompatibility.isCompatible("dwarf", deity)));
        assertTrue(RacePatronCompatibility.compatibleDeities("unknown").isEmpty());
    }

    @Test
    void allSixtyFiveDeitiesAreReachableFromAtLeastOneRace() {
        assertEquals(65, DivineCatalog.all().size());
        for (DivineCatalog.Deity deity : DivineCatalog.all()) {
            assertTrue(RacePatronCompatibility.raceIds().stream()
                .anyMatch(race -> RacePatronCompatibility.isCompatible(race, deity)), deity.id());
        }
    }
}
