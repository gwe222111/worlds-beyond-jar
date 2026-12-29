package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CloakLiningQualityTest {
    @Test
    void qualityIsReadFromNestedFabricBlockData() {
        ItemStack fabric = new ItemStack(Items.WHITE_WOOL);
        CompoundTag blockData = new CompoundTag();
        blockData.putFloat("WeavingQuality", 0.91F);
        CompoundTag root = new CompoundTag();
        root.put("BlockEntityTag", blockData);
        fabric.setTag(root);

        assertEquals(0.91D, CloakLiningQuality.readFabricQuality(fabric).orElseThrow(), 0.0001D);
    }

    @Test
    void percentageQualityIsNormalizedAndClamped() {
        ItemStack fabric = new ItemStack(Items.WHITE_WOOL);
        CompoundTag tag = new CompoundTag();
        tag.putInt("quality", 120);
        fabric.setTag(tag);

        assertEquals(1.0F, CloakLiningQuality.readStoredQuality(fabric), 0.0001F);
    }
}
