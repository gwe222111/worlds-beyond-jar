package com.worldsbeyond.core;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

class FloorDimensionResourcesTest {
    @Test
    void allOneHundredFloorDimensionsUseEmptyVoidGenerationForTestMode() throws Exception {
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
                assertEquals("minecraft:flat", generator.get("type").getAsString(),
                    "test floors must not use normal terrain generation: " + floor);

                JsonObject settings = generator.getAsJsonObject("settings");
                assertEquals("minecraft:the_void", settings.get("biome").getAsString(),
                    "test floors must use the void biome: " + floor);
                assertFalse(settings.get("features").getAsBoolean(),
                    "features must be disabled on test floor " + floor);
                assertFalse(settings.get("lakes").getAsBoolean(),
                    "lakes must be disabled on test floor " + floor);
                assertTrue(settings.getAsJsonArray("layers").isEmpty(),
                    "void generator must not create terrain layers on floor " + floor);
            }
        }

        assertNull(loader.getResource("data/worldsbeyond/dimension/floor_101.json"),
            "the campaign must not package an extra floor 101");
    }
}
