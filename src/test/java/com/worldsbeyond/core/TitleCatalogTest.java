package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TitleCatalogTest {
    @Test
    void everyTitleHasUniqueStableIdAndDisplayName() {
        assertTrue(TitleCatalog.all().size() >= 77, "The title collection should contain at least seventy-seven milestones");

        Set<String> ids = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (TitleCatalog.Title title : TitleCatalog.all()) {
            assertNotNull(title.rarity(), "Missing rarity for " + title.id());
            assertNotNull(title.bonus(), "Missing passive bonus profile for " + title.id());
            assertNotNull(title.unlockCondition(), "Missing unlock condition for " + title.id());
            assertFalse(title.bonus().displayName().isBlank(), "Missing bonus label for " + title.id());
            assertFalse(title.bonus().description().isBlank(), "Missing bonus description for " + title.id());
            assertEffectId(title.bonus().primaryEffectId(), title.id() + " primary");
            assertEffectId(title.bonus().secondaryEffectId(), title.id() + " secondary");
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
    void catalogueUsesDistinctGameplayBonusProfiles() {
        Set<TitleCatalog.Bonus> bonuses = new HashSet<>();
        TitleCatalog.all().forEach(title -> bonuses.add(title.bonus()));
        assertTrue(bonuses.size() >= 17, "The title catalogue should offer seventeen distinct passive profiles");
        for (TitleCatalog.Title title : TitleCatalog.all()) {
            if (title.bonus() == TitleCatalog.Bonus.NONE) continue;
            assertTrue(title.bonus().primaryEffectId() != null
                    || title.bonus().secondaryEffectId() != null,
                "A gameplay bonus must provide at least one effect: " + title.id());
        }
        assertTrue(bonuses.size() >= 17,
            "The title catalogue should offer at least seventeen distinct passive profiles");
    }

    private static void assertEffectId(String effectId, String label) {
        if (effectId == null) return;
        assertTrue(effectId.matches("[a-z0-9_.-]+:[a-z0-9/._-]+"),
            "Invalid namespaced effect id for " + label + ": " + effectId);
    }

    @Test
    void unknownOrEmptyTitleIdsDoNotResolve() {
        assertNull(TitleCatalog.byId(null));
        assertNull(TitleCatalog.byId(""));
        assertNull(TitleCatalog.byId("not_a_real_title"));
    }

    @Test
    void titlesAreOrganizedIntoEveryProgressionCategory() {
        Set<TitleCatalog.Category> categories = new HashSet<>();
        for (TitleCatalog.Title title : TitleCatalog.all()) {
            TitleCatalog.Category category = TitleCatalog.categoryOf(title);
            assertNotNull(category);
            assertNotEquals(TitleCatalog.Category.ALL, category,
                "A title should belong to a real category: " + title.id());
            categories.add(category);
        }

        assertEquals(Set.of(TitleCatalog.Category.FLOORS, TitleCatalog.Category.EXPLORATION,
            TitleCatalog.Category.STORIES, TitleCatalog.Category.DIVINE,
            TitleCatalog.Category.GUILD, TitleCatalog.Category.COMBAT), categories);
        assertEquals(TitleCatalog.Category.ALL, TitleCatalog.categoryOf(null));
        assertEquals(TitleCatalog.Category.EXPLORATION,
            TitleCatalog.categoryOf(TitleCatalog.byId("atlas_legend")));
        assertEquals(TitleCatalog.Category.COMBAT,
            TitleCatalog.categoryOf(TitleCatalog.byId("hundred_bosses")));
        assertEquals(TitleCatalog.Category.GUILD,
            TitleCatalog.categoryOf(TitleCatalog.byId("rank_e")));
        for (TitleCatalog.Title title : TitleCatalog.all()) {
            if (title.id().contains("tale") && title.id().endsWith("_finished")) {
                assertEquals(TitleCatalog.Category.STORIES, TitleCatalog.categoryOf(title),
                    "Completed story titles belong in the stories filter: " + title.id());
            }
        }
    }

    @Test
    void titleProgressIsAlwaysSafeForRendering() {
        TitleCatalog.Progress belowZero = new TitleCatalog.Progress(-5, 0);
        assertEquals(0, belowZero.current());
        assertEquals(1, belowZero.target());
        assertEquals(0.0F, belowZero.fraction());

        TitleCatalog.Progress complete = new TitleCatalog.Progress(500, 100);
        assertEquals(100, complete.current());
        assertEquals(100, complete.target());
        assertEquals(1.0F, complete.fraction());
    }
}
