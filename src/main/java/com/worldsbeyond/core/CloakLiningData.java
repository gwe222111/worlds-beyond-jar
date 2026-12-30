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
        return withLining(base, tier.ordinal(), CloakLiningQuality.qualityFromData(data));
    }

    public static MagicStats withMagic(ItemStack cloak) {
        if (cloak == null || cloak.isEmpty() || !cloak.hasTag()) return MagicStats.ZERO;
        CompoundTag root = cloak.getTag();
        if (!root.contains(CloakLiningItem.NBT_KEY, Tag.TAG_COMPOUND)) return MagicStats.ZERO;
        CompoundTag data = root.getCompound(CloakLiningItem.NBT_KEY);
        CloakLiningItem.Tier tier = tierFromData(data);
        if (tier == null) return MagicStats.ZERO;
        return withLining(MagicStats.ZERO, tier.ordinal(), CloakLiningQuality.qualityFromData(data));
    }

    static MagicStats withLining(MagicStats base, int tierOrdinal, float quality) {
        if (base == null) base = MagicStats.ZERO;
        CloakLiningItem.Tier tier = CloakLiningItem.Tier.byOrdinal(tierOrdinal);
        if (tier == null || !tier.hasMagicBonus()) return base;
        double multiplier = qualityMultiplier(quality);
        return base.plus(new MagicStats(
            tier.maxManaBonus() * multiplier,
            tier.manaRegenBonus() * multiplier,
            tier.spellPowerBonus() * multiplier));
    }

    public static CloakCombatProfile.Stats withLining(
        CloakCombatProfile.Stats base, ItemStack cloak) {
        if (base == null || cloak == null || cloak.isEmpty() || !cloak.hasTag()) return base;
        CompoundTag root = cloak.getTag();
        if (!root.contains(CloakLiningItem.NBT_KEY, Tag.TAG_COMPOUND)) return base;

        CompoundTag data = root.getCompound(CloakLiningItem.NBT_KEY);
        CloakLiningItem.Tier tier = tierFromData(data);
        if (tier == null) return base;
        return withLining(base, tier.ordinal(), CloakLiningQuality.qualityFromData(data));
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
        float bounded = CloakLiningQuality.normalizeQuality(quality);
        return 0.65D + bounded * 0.75D;
    }

    public static CloakLiningItem.Tier tier(ItemStack cloak) {
        if (cloak == null || cloak.isEmpty() || !cloak.hasTag()) return null;
        CompoundTag data = cloak.getTag().getCompound(CloakLiningItem.NBT_KEY);
        return tierFromData(data);
    }

    /** Stable-id-first NBT reader with ordinal fallback for older released/test builds. */
    public static CloakLiningItem.Tier tierFromData(CompoundTag data) {
        if (data == null) return null;
        if (data.contains("TierId", Tag.TAG_STRING)) {
            CloakLiningItem.Tier byId = CloakLiningItem.Tier.byId(data.getString("TierId"));
            if (byId != null) return byId;
            // Do not reinterpret a future stable ID as a different tier merely because ordinals shifted.
            if (data.getInt("SchemaVersion") >= 1) return null;
        }
        return data.contains("Tier", Tag.TAG_INT)
            ? CloakLiningItem.Tier.byOrdinal(data.getInt("Tier")) : null;
    }

    public record MagicStats(double maxMana, double manaRegen, double spellPower) {
        public static final MagicStats ZERO = new MagicStats(0.0D, 0.0D, 0.0D);

        public MagicStats plus(MagicStats other) {
            if (other == null) return this;
            return new MagicStats(maxMana + other.maxMana,
                manaRegen + other.manaRegen, spellPower + other.spellPower);
        }

        public boolean hasBonuses() {
            return maxMana > 0.0D || manaRegen > 0.0D || spellPower > 0.0D;
        }
    }

    public static float quality(ItemStack cloak) {
        if (cloak == null || cloak.isEmpty() || !cloak.hasTag()) {
            return CloakLiningQuality.DEFAULT_QUALITY;
        }
        CompoundTag root = cloak.getTag();
        if (!root.contains(CloakLiningItem.NBT_KEY, Tag.TAG_COMPOUND)) {
            return CloakLiningQuality.DEFAULT_QUALITY;
        }
        return CloakLiningQuality.qualityFromData(root.getCompound(CloakLiningItem.NBT_KEY));
    }
}
