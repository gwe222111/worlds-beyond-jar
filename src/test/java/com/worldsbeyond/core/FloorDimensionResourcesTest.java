package com.worldsbeyond.core;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

class FloorDimensionResourcesTest {
    @Test
    void firstTenFloorsShareOneForestThemeWithoutEternalWinter() {
        for (int floor = 1; floor <= 10; floor++) {
            FloorCatalog.Zone zone = FloorCatalog.getZone(floor);
            assertEquals("Забытые земли и древние леса", zone.title());
            assertFalse(zone.eternalWinter());
            assertTrue(zone.terrain().contains("древние леса"));
        }
    }

    @Test
    void firstTenFloorsUseProceduralForestTerrainAndRemainingFloorsStayVoid() throws Exception {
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
                if (floor <= 10) {
                    assertEquals("minecraft:noise", generator.get("type").getAsString(),
                        "the first ten floors must use procedural terrain: " + floor);
                    assertEquals("minecraft:overworld", generator.get("settings").getAsString(),
                        "the first ten floors must use vanilla Overworld terrain settings: " + floor);
                    assertEquals("minecraft:fixed",
                        generator.getAsJsonObject("biome_source").get("type").getAsString(),
                        "the first ten floors must use the forest biome: " + floor);
                    assertEquals("minecraft:forest",
                        generator.getAsJsonObject("biome_source").get("biome").getAsString(),
                        "the first ten floors must stay within the forest theme: " + floor);
                } else {
                    assertEquals("minecraft:flat", generator.get("type").getAsString(),
                        "later floors remain in test void mode: " + floor);
                    JsonObject settings = generator.getAsJsonObject("settings");
                    assertEquals("minecraft:the_void", settings.get("biome").getAsString());
                    assertFalse(settings.get("features").getAsBoolean());
                    assertFalse(settings.get("lakes").getAsBoolean());
                    assertTrue(settings.getAsJsonArray("layers").isEmpty());
                }
            }
        }

        assertNull(loader.getResource("data/worldsbeyond/dimension/floor_101.json"),
            "the campaign must not package an extra floor 101");
    }
}
