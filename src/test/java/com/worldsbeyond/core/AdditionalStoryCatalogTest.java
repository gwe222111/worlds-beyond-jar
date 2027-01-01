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
    void allWorldStoriesHaveStableUniqueIds() {
        List<AdditionalStoryCatalog.Story> stories = AdditionalStoryCatalog.all();
        assertEquals(330, stories.size());
        Set<String> ids = new HashSet<>();
        for (AdditionalStoryCatalog.Story story : stories) {
            assertTrue(ids.add(story.id()), "Duplicate story ID: " + story.id());
            assertSame(story, AdditionalStoryCatalog.byId(story.id()),
                "ID lookup should return the cached story instance: " + story.id());
        }
        assertEquals(stories.size(), ids.size());
        assertEquals(stories.size(), AdditionalStoryCatalog.totalStories());
    }

    @Test
    void unknownStoryIdsAreRejected() {
        assertNull(AdditionalStoryCatalog.byId(null));
        assertNull(AdditionalStoryCatalog.byId("missing_story"));
    }

    @Test
    void worldStoryListIsImmutable() {
        assertThrows(UnsupportedOperationException.class,
            () -> AdditionalStoryCatalog.all().clear());
    }
}
