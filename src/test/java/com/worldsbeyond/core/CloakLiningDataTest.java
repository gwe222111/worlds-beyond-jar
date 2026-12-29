package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CloakLiningDataTest {
    @Test
    void fabricQualityScalesTheLiningBonus() {
        ItemStack cloak = new ItemStack(Items.LEATHER);
        CompoundTag lining = new CompoundTag();
        lining.putInt("Tier", CloakLiningItem.Tier.TIDAL.ordinal());
        lining.putFloat("Quality", 1.0F);
        cloak.getOrCreateTag().put(CloakLiningItem.NBT_KEY, lining);

        CloakThermalProfile.Resistance result = CloakLiningData.withLining(
            new CloakThermalProfile.Resistance(0.18D, 0.10D), cloak);

        assertEquals(0.285D, result.cold(), 0.0001D);
        assertEquals(0.128D, result.heat(), 0.0001D);
    }

    @Test
    void finalTemperatureBonusesRespectTheThirtyTwoPercentCap() {
        ItemStack cloak = new ItemStack(Items.LEATHER);
        CompoundTag lining = new CompoundTag();
        lining.putInt("Tier", CloakLiningItem.Tier.ICHOR.ordinal());
        lining.putFloat("Quality", 1.0F);
        cloak.getOrCreateTag().put(CloakLiningItem.NBT_KEY, lining);

        CloakThermalProfile.Resistance result = CloakLiningData.withLining(
            new CloakThermalProfile.Resistance(0.22D, 0.22D), cloak);

        assertEquals(0.32D, result.cold(), 0.0001D);
        assertEquals(0.32D, result.heat(), 0.0001D);
    }
}
