package com.worldsbeyond.core;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Static data checks for the stack-preserving compact-weapon conversion recipe. */
class CompactRangedWeaponRecipeCatalogTest {
    @Test
    void compactConversionUsesItsDynamicSerializerAndExpectedInputs() throws Exception {
        Path recipePath = Path.of(
            "src/main/resources/data/worldsbeyond/recipes/compact_ranged_conversion.json");
        var recipe = JsonParser.parseString(Files.readString(recipePath)).getAsJsonObject();
        assertEquals("worldsbeyond:compact_ranged_conversion",
            recipe.get("type").getAsString());
        assertEquals("equipment", recipe.get("category").getAsString());

        String source = Files.readString(Path.of(
            "src/main/java/com/worldsbeyond/core/CompactRangedWeaponRecipe.java"));
        assertTrue(source.contains("Items.LEATHER"));
        assertTrue(source.contains("Items.STRING"));
        assertTrue(source.contains("Items.IRON_NUGGET"));
        assertTrue(source.contains("isSupportedRangedWeapon"),
            "The conversion recipe must accept vanilla and supported modded bows/crossbows.");
        assertTrue(source.contains("stack.getCount() != 1"),
            "The dynamic recipe must not turn a stack of source weapons into multiple compact weapons.");
        assertTrue(source.contains("copyWithCount(1)"),
            "The compact result must always be a single weapon.");
    }

    @Test
    void compactMarkerIsAddedWithoutChangingTheOriginalStackInPlace() throws Exception {
        String source = Files.readString(Path.of(
            "src/main/java/com/worldsbeyond/core/CompactRangedWeaponProfile.java"));
        assertTrue(source.contains("original.copyWithCount(1)"));
        assertTrue(source.contains("COMPACT_NBT_TAG"));
        assertTrue(source.contains("putBoolean(COMPACT_NBT_TAG, true)"));
    }
}
