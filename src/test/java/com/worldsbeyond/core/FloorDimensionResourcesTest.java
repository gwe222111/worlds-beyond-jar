package com.worldsbeyond.core;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

class FloorDimensionResourcesTest {
    @Test
    void allOneHundredFloorDimensionsArePackagedWithMatchingGeneratorAndBiomeIds() throws Exception {
        ClassLoader loader = getClass().getClassLoader();

        for (int floor = 1; floor <= 100; floor++) {
            String resource = "data/worldsbeyond/dimension/floor_" + floor + ".json";
            try (InputStream input = loader.getResourceAsStream(resource)) {
                assertNotNull(input, "missing dimension resource: " + resource);
                JsonObject dimension = JsonParser.parseString(
                    new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();

                assertEquals("terraintool:overworld", dimension.get("type").getAsString(),
                    "wrong dimension type on floor " + floor);

                JsonObject generator = dimension.getAsJsonObject("generator");
                assertEquals("worldsbeyond:floor_srtg", generator.get("type").getAsString(),
                    "wrong chunk generator on floor " + floor);
                assertEquals(floor, generator.get("floor").getAsInt(),
                    "generator points to the wrong floor");

                JsonObject biomeSource = generator.getAsJsonObject("biome_source");
                assertEquals("worldsbeyond:floor_srtg", biomeSource.get("type").getAsString(),
                    "wrong biome source on floor " + floor);
                assertEquals(floor, biomeSource.get("floor").getAsInt(),
                    "biome source points to the wrong floor");
            }
        }

        assertNull(loader.getResource("data/worldsbeyond/dimension/floor_101.json"),
            "the campaign must not package an extra floor 101");
    }
}
