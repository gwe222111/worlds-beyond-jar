package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdditionalStoryCatalogTest {
    @Test
    void allHundredFloorsHaveTheExpectedNumberOfStableStories() {
        Set<String> ids = new HashSet<>();
        for (int floor = 1; floor <= 100; floor++) {
            List<AdditionalStoryCatalog.Story> stories = AdditionalStoryCatalog.forFloor(floor);
            int expected = floor % 10 == 0 ? 5 : floor % 10 == 5 ? 4 : 3;
            assertEquals(expected, stories.size(), "Unexpected story count on floor " + floor);
            assertSame(stories, AdditionalStoryCatalog.forFloor(floor),
                "The floor catalogue should be cached for floor " + floor);

            for (AdditionalStoryCatalog.Story story : stories) {
                assertEquals(floor, story.floor(), "Story floor mismatch for " + story.id());
                assertTrue(ids.add(story.id()), "Duplicate story ID: " + story.id());
                assertSame(story, AdditionalStoryCatalog.byId(story.id()),
                    "ID lookup should return the cached story instance: " + story.id());
            }
        }
        assertEquals(330, ids.size());
        assertEquals(330, AdditionalStoryCatalog.totalStories());
    }

    @Test
    void floorLookupIsClampedAndUnknownIdsAreRejected() {
        assertEquals(1, AdditionalStoryCatalog.forFloor(0).get(0).floor());
        assertEquals(100, AdditionalStoryCatalog.forFloor(101).get(0).floor());
        assertNull(AdditionalStoryCatalog.byId(null));
        assertNull(AdditionalStoryCatalog.byId("missing_story"));
    }

    @Test
    void floorStoryListsAreImmutable() {
        assertThrows(UnsupportedOperationException.class,
            () -> AdditionalStoryCatalog.forFloor(1).clear());
    }
}
