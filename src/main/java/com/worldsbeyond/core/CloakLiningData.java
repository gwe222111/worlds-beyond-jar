package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Applies a quality-scaled fabric lining bonus to a cloak's inherent thermal profile. */
public final class CloakLiningData {
    private static final double MAX_TOTAL_RESISTANCE = 0.32D;

    private CloakLiningData() {}

    public static CloakThermalProfile.Resistance withLining(
        CloakThermalProfile.Resistance base, ItemStack cloak) {
        if (base == null || cloak == null || cloak.isEmpty() || !cloak.hasTag()) return base;
        CompoundTag root = cloak.getTag();
        if (!root.contains(CloakLiningItem.NBT_KEY, Tag.TAG_COMPOUND)) return base;

        CompoundTag data = root.getCompound(CloakLiningItem.NBT_KEY);
        CloakLiningItem.Tier tier = CloakLiningItem.Tier.byOrdinal(data.getInt("Tier"));
        if (tier == null) return base;

        float quality = Math.max(0.0F, Math.min(1.0F, data.getFloat("Quality")));
        return withLining(base, tier.ordinal(), data.getFloat("Quality"));
    }

    /** Pure calculation entry point used by tests and data-driven integrations. */
    static CloakThermalProfile.Resistance withLining(
        CloakThermalProfile.Resistance base, int tierOrdinal, float quality) {
        if (base == null) return null;
        CloakLiningItem.Tier tier = CloakLiningItem.Tier.byOrdinal(tierOrdinal);
        if (tier == null) return base;
        float boundedQuality = Float.isNaN(quality) ? 0.65F : Math.max(0.0F, Math.min(1.0F, quality));
        double multiplier = 0.65D + boundedQuality * 0.75D;
        double cold = Math.min(MAX_TOTAL_RESISTANCE, base.cold() + tier.coldBonus() * multiplier);
        double heat = Math.min(MAX_TOTAL_RESISTANCE, base.heat() + tier.heatBonus() * multiplier);
        return new CloakThermalProfile.Resistance(cold, heat);
    }

    public static CloakLiningItem.Tier tier(ItemStack cloak) {
        if (cloak == null || cloak.isEmpty() || !cloak.hasTag()) return null;
        CompoundTag data = cloak.getTag().getCompound(CloakLiningItem.NBT_KEY);
        return CloakLiningItem.Tier.byOrdinal(data.getInt("Tier"));
    }

    public static float quality(ItemStack cloak) {
        if (cloak == null || cloak.isEmpty() || !cloak.hasTag()) return 0.0F;
        return cloak.getTag().getCompound(CloakLiningItem.NBT_KEY).getFloat("Quality");
    }
}
