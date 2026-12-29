package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloakLiningQualityTest {
    @Test
    void qualityIsReadFromNestedFabricBlockData() {
        CompoundTag blockData = new CompoundTag();
        blockData.putFloat("WeavingQuality", 0.91F);
        CompoundTag root = new CompoundTag();
        root.put("BlockEntityTag", blockData);

        assertEquals(0.91D, CloakLiningQuality.readFabricQuality(root).orElseThrow(), 0.0001D);
    }

    @Test
    void percentageQualityIsNormalizedAndClamped() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("quality", 120);

        assertEquals(1.0F, CloakLiningQuality.normalizeQuality(
            CloakLiningQuality.readFabricQuality(tag).orElseThrow()), 0.0001F);
    }

    @Test
    void missingQualityUsesEmptyResultRatherThanInventingAScore() {
        assertTrue(CloakLiningQuality.readFabricQuality(new CompoundTag()).isEmpty());
    }
}
