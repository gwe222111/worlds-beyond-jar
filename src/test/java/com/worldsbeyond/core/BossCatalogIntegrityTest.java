package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossCatalogIntegrityTest {
    @Test
    void campaignHasOneStableBossEntryForEveryFloor() {
        assertEquals(100, BossCatalog.all().size());

        Set<String> ids = new HashSet<>();
        for (int floor = 1; floor <= 100; floor++) {
            List<BossCatalog.Boss> bosses = BossCatalog.forFloor(floor);
            assertEquals(1, bosses.size(), "Expected one main boss on floor " + floor);
            assertSame(bosses, BossCatalog.forFloor(floor),
                "Floor boss list should be cached for floor " + floor);

            BossCatalog.Boss boss = bosses.get(0);
            assertEquals(floor, boss.floor());
            assertTrue(ids.add(boss.id()), "Duplicate boss ID: " + boss.id());
            assertSame(boss, BossCatalog.byId(boss.id()),
                "Boss ID index should return the catalogue entry: " + boss.id());
        }
        assertEquals(100, ids.size());
    }

    @Test
    void unknownBossIdsAndFloorsReturnEmptyResults() {
        assertNull(BossCatalog.byId(null));
        assertNull(BossCatalog.byId("missing_boss"));
        assertTrue(BossCatalog.forFloor(0).isEmpty());
        assertTrue(BossCatalog.forFloor(101).isEmpty());
    }

    @Test
    void finalBossRemainsTheFirstArchitect() {
        BossCatalog.Boss finalBoss = BossCatalog.forFloor(100).get(0);
        assertEquals("floor100_first_architect", finalBoss.id());
        assertEquals(BossCatalog.Kind.FINAL_BOSS, finalBoss.kind());
    }
}
