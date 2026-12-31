package com.worldsbeyond.core;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

class FloorDimensionResourcesTest {
    @Test
    void floorPerimeterUsesExactlyThirtyFiveFullBlockLayers() {
        assertEquals(35, FloorPerimeter.WALL_HEIGHT_BLOCKS);
        assertEquals(2048, FloorBounds.SIZE);
    }

    @Test
    void firstTenFloorsShareOneForestThemeWithoutEternalWinter() {
        for (int floor = 1; floor <= 10; floor++) {
            FloorCatalog.Zone zone = FloorCatalog.getZone(floor);
            assertEquals("Забытые земли и древние леса", zone.title());
            assertFalse(zone.eternalWinter());
            assertTrue(zone.terrain().contains("лес"));
        }
    }

    @Test
    void allOneHundredFloorsUseProceduralThemedTerrain() throws Exception {
        ClassLoader loader = getClass().getClassLoader();

        for (int floor = 1; floor <= 100; floor++) {
            String resource = "data/worldsbeyond/dimension/floor_" + floor + ".json";
            try (InputStream input = loader.getResourceAsStream(resource)) {
                assertNotNull(input, "missing dimension resource: " + resource);
                JsonObject dimension = JsonParser.parseString(
                    new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();

                assertEquals("minecraft:overworld", dimension.get("type").getAsString(),
                    "wrong dimension type on floor " + floor);
                JsonObject generator = dimension.getAsJsonObject("generator");
                assertEquals("minecraft:noise", generator.get("type").getAsString(),
                    "all floors must use procedural terrain: " + floor);

                String settings = generator.get("settings").getAsString();
                if (floor >= 81) {
                    assertEquals("minecraft:amplified", settings, "late floors need dramatic terrain: " + floor);
                } else if (floor >= 61) {
                    assertEquals("minecraft:large_biomes", settings, "ash and warped zones use broader landforms: " + floor);
                } else {
                    assertEquals("minecraft:overworld", settings, "early and middle floors use natural terrain: " + floor);
                }

                JsonObject biomeSource = generator.getAsJsonObject("biome_source");
                if (floor <= 10) {
                    assertEquals("minecraft:multi_noise", biomeSource.get("type").getAsString());
                    assertEquals("minecraft:overworld", biomeSource.get("preset").getAsString());
                } else {
                    assertEquals("minecraft:fixed", biomeSource.get("type").getAsString());
                    assertFalse(biomeSource.get("biome").getAsString().isBlank());
                }
            }
        }

        assertNull(loader.getResource("data/worldsbeyond/dimension/floor_101.json"),
            "the campaign must not package an extra floor 101");
    }
}
