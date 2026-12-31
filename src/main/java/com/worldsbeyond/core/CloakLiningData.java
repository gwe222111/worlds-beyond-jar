package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Applies quality-scaled fabric lining bonuses to a cloak's thermal and combat profiles. */
public final class CloakLiningData {
    private static final double MAX_TOTAL_RESISTANCE = 0.32D;

    private CloakLiningData() {}

    public static CloakThermalProfile.Resistance withLining(
        CloakThermalProfile.Resistance base, ItemStack cloak) {
        if (base == null || cloak == null || cloak.isEmpty() || !cloak.hasTag()) return base;
        CompoundTag root = cloak.getTag();
        if (!root.contains(CloakLiningItem.NBT_KEY, Tag.TAG_COMPOUND)) return base;

        CompoundTag data = root.getCompound(CloakLiningItem.NBT_KEY);
        CloakLiningItem.Tier tier = tierFromData(data);
        if (tier == null) return base;
        return withLining(base, tier.ordinal(), data.getFloat("Quality"));
    }

    public static CloakCombatProfile.Stats withLining(
        CloakCombatProfile.Stats base, ItemStack cloak) {
        if (base == null || cloak == null || cloak.isEmpty() || !cloak.hasTag()) return base;
        CompoundTag root = cloak.getTag();
        if (!root.contains(CloakLiningItem.NBT_KEY, Tag.TAG_COMPOUND)) return base;

        CompoundTag data = root.getCompound(CloakLiningItem.NBT_KEY);
        CloakLiningItem.Tier tier = tierFromData(data);
        if (tier == null) return base;
        return withLining(base, tier.ordinal(), data.getFloat("Quality"));
    }

    /** Pure calculation entry point used by tests and data-driven integrations. */
    static CloakThermalProfile.Resistance withLining(
        CloakThermalProfile.Resistance base, int tierOrdinal, float quality) {
        if (base == null) return null;
        CloakLiningItem.Tier tier = CloakLiningItem.Tier.byOrdinal(tierOrdinal);
        if (tier == null) return base;

        double multiplier = qualityMultiplier(quality);
        double cold = Math.min(MAX_TOTAL_RESISTANCE, base.cold() + tier.coldBonus() * multiplier);
        double heat = Math.min(MAX_TOTAL_RESISTANCE, base.heat() + tier.heatBonus() * multiplier);
        return new CloakThermalProfile.Resistance(cold, heat);
    }

    /** Pure calculation entry point for the additional attack and defence stats. */
    static CloakCombatProfile.Stats withLining(
        CloakCombatProfile.Stats base, int tierOrdinal, float quality) {
        if (base == null) return null;
        CloakLiningItem.Tier tier = CloakLiningItem.Tier.byOrdinal(tierOrdinal);
        if (tier == null) return base;

        double multiplier = qualityMultiplier(quality);
        return base.plus(new CloakCombatProfile.Stats(
            tier.damageBonus() * multiplier,
            tier.armorBonus() * multiplier,
            tier.toughnessBonus() * multiplier));
    }

    public static double qualityMultiplier(float quality) {
        float bounded = Float.isNaN(quality) ? 0.65F : Math.max(0.0F, Math.min(1.0F, quality));
        return 0.65D + bounded * 0.75D;
    }

    public static CloakLiningItem.Tier tier(ItemStack cloak) {
        if (cloak == null || cloak.isEmpty() || !cloak.hasTag()) return null;
        return tierFromRoot(cloak.getTag());
    }

    /** Pure root-NBT resolver: unrelated cloak data must never imply a default lining. */
    public static CloakLiningItem.Tier tierFromRoot(CompoundTag root) {
        if (root == null || !root.contains(CloakLiningItem.NBT_KEY, Tag.TAG_COMPOUND)) return null;
        return tierFromData(root.getCompound(CloakLiningItem.NBT_KEY));
    }

    /** Stable-id-first NBT reader with ordinal fallback for older released/test builds. */
    public static CloakLiningItem.Tier tierFromData(CompoundTag data) {
        if (data == null) return null;
        CloakLiningItem.Tier byId = CloakLiningItem.Tier.byId(data.getString("TierId"));
        if (byId != null) return byId;
        // Older saved cloaks use the numeric ordinal. Missing data must not silently become tier 0.
        return data.contains("Tier", Tag.TAG_ANY_NUMERIC)
            ? CloakLiningItem.Tier.byOrdinal(data.getInt("Tier")) : null;
    }

    public static float quality(ItemStack cloak) {
        if (cloak == null || cloak.isEmpty() || !cloak.hasTag()) return 0.0F;
        return cloak.getTag().getCompound(CloakLiningItem.NBT_KEY).getFloat("Quality");
    }
}
