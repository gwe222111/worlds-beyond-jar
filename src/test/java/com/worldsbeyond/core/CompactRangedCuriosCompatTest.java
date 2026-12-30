package com.worldsbeyond.core;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompactRangedCuriosCompatTest {
    @Test
    void handsSlotExtendsTheCuriosPresetInsteadOfCreatingASeparateSlot() throws Exception {
        var slot = JsonParser.parseString(Files.readString(Path.of(
            "src/main/resources/data/worldsbeyond/curios/slots/hands.json"))).getAsJsonObject();
        var validators = slot.getAsJsonArray("validators");
        assertTrue(validators.toString().contains("curios:tag"));
        assertTrue(validators.toString().contains("worldsbeyond:compact_ranged"));
        assertFalse(slot.has("size"));
        assertFalse(slot.has("order"));

        String entities = Files.readString(Path.of(
            "src/main/resources/data/worldsbeyond/curios/entities/entities.json"));
        assertTrue(entities.contains("\"hands\""));
    }

    @Test
    void acceptsVanillaBowAndCrossbowButNoOtherVanillaItems() {
        assertTrue(CompactRangedCuriosCompat.isVanillaRangedRegistryPath("minecraft", "bow"));
        assertTrue(CompactRangedCuriosCompat.isVanillaRangedRegistryPath("minecraft", "crossbow"));
        assertFalse(CompactRangedCuriosCompat.isVanillaRangedRegistryPath("minecraft", "longbow"));
        assertFalse(CompactRangedCuriosCompat.isVanillaRangedRegistryPath("minecraft", "arrow"));
        assertFalse(CompactRangedCuriosCompat.isVanillaRangedRegistryPath("eternal_tales", "bow"));
    }

    @Test
    void onlyEternalTalesBowAndCrossbowRegistryPathsAreAcceptedByTheModFallback() {
        assertTrue(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", "ancient_bow"));
        assertTrue(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", "siege_crossbow"));
        assertTrue(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", "crystbow"));
        assertFalse(CompactRangedCuriosCompat.isRangedRegistryPath("minecraft", "bow"));
        assertFalse(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", "iron_sword"));
        assertFalse(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", "bowstring"));
        assertFalse(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", "crossbow_bolt"));
        assertFalse(CompactRangedCuriosCompat.isRangedRegistryPath("eternal_tales", null));
    }
}
