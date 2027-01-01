package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossCatalogIntegrityTest {
    @Test
    void worldBossCatalogueHasStableUniqueEntries() {
        assertEquals(100, BossCatalog.all().size());
        Set<String> ids = new HashSet<>();
        for (BossCatalog.Boss boss : BossCatalog.all()) {
            assertTrue(ids.add(boss.id()), "Duplicate boss ID: " + boss.id());
            assertSame(boss, BossCatalog.byId(boss.id()),
                "Boss ID index should return the catalogue entry: " + boss.id());
            assertTrue(boss.threat() >= 1 && boss.threat() <= 100);
        }
        assertEquals(100, ids.size());
    }

    @Test
    void unknownBossIdsAreRejected() {
        assertNull(BossCatalog.byId(null));
        assertNull(BossCatalog.byId("missing_boss"));
    }

    @Test
    void finalBossRemainsTheFirstArchitect() {
        BossCatalog.Boss finalBoss = BossCatalog.all().stream()
            .filter(boss -> boss.kind() == BossCatalog.Kind.FINAL_BOSS)
            .findFirst().orElseThrow();
        assertEquals("boss_100_first_architect", finalBoss.id());
        assertEquals(100, finalBoss.threat());
    }
}
