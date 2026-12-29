package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TitleCatalogTest {
    @Test
    void everyTitleHasUniqueStableIdAndDisplayName() {
        assertTrue(TitleCatalog.all().size() >= 40, "The title collection should contain at least forty milestones");

        Set<String> ids = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (TitleCatalog.Title title : TitleCatalog.all()) {
            assertNotNull(title.rarity(), "Missing rarity for " + title.id());
            assertNotNull(title.unlockCondition(), "Missing unlock condition for " + title.id());
            assertTrue(ids.add(title.id()), "Duplicate title ID: " + title.id());
            assertTrue(names.add(title.name()), "Duplicate title name: " + title.name());
            assertFalse(title.id().isBlank());
            assertFalse(title.name().isBlank());
            assertFalse(title.description().isBlank());
            assertFalse(title.requirement().isBlank());
            assertSame(title, TitleCatalog.byId(title.id()));
        }
    }

    @Test
    void allRarityGradesAreRepresentedInTheTitleCollection() {
        Set<TitleCatalog.Rarity> rarities = new HashSet<>();
        TitleCatalog.all().forEach(title -> rarities.add(title.rarity()));

        assertEquals(Set.of(TitleCatalog.Rarity.COMMON, TitleCatalog.Rarity.UNCOMMON,
            TitleCatalog.Rarity.RARE, TitleCatalog.Rarity.EPIC,
            TitleCatalog.Rarity.LEGENDARY, TitleCatalog.Rarity.MYTHIC), rarities);
    }

    @Test
    void unknownOrEmptyTitleIdsDoNotResolve() {
        assertNull(TitleCatalog.byId(null));
        assertNull(TitleCatalog.byId(""));
        assertNull(TitleCatalog.byId("not_a_real_title"));
    }
}
