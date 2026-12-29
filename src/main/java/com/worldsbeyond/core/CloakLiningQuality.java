package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.OptionalDouble;

/** Extracts the minigame quality saved by Weavers Paradise in fabric item data. */
public final class CloakLiningQuality {
    public static final String QUALITY_KEY = "WorldsBeyondLiningQuality";
    private static final float DEFAULT_QUALITY = 0.65F;

    private CloakLiningQuality() {}

    public static float readStoredQuality(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return DEFAULT_QUALITY;
        CompoundTag tag = stack.getTag();
        if (tag.contains(QUALITY_KEY)) return clamp(tag.getFloat(QUALITY_KEY));
        OptionalDouble value = readFabricQuality(tag);
        return value.isPresent() ? normalizeQuality(value.getAsDouble()) : DEFAULT_QUALITY;
    }

    public static OptionalDouble readFabricQuality(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return OptionalDouble.empty();
        return readFabricQuality(stack.getTag());
    }

    /** Reads quality from any NBT compound, including nested cloth-block data. */
    public static OptionalDouble readFabricQuality(CompoundTag tag) {
        return tag == null ? OptionalDouble.empty() : findQuality(tag, 0);
    }

    /** Normalizes either a 0..1 score or a percentage and clamps it to 0..1. */
    public static float normalizeQuality(double value) {
        return normalize(value);
    }

    public static void storeQuality(ItemStack lining, float quality) {
        lining.getOrCreateTag().putFloat(QUALITY_KEY, clamp(quality));
    }

    private static OptionalDouble findQuality(Tag tag, int depth) {
        if (tag == null || depth > 12) return OptionalDouble.empty();
        if (tag instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys()) {
                Tag value = compound.get(key);
                String normalized = key.toLowerCase(Locale.ROOT);
                if (isQualityKey(normalized)) {
                    OptionalDouble parsed = numeric(value);
                    if (parsed.isPresent()) return parsed;
                }
                OptionalDouble nested = findQuality(value, depth + 1);
                if (nested.isPresent()) return nested;
            }
        } else if (tag instanceof ListTag list) {
            for (Tag value : list) {
                OptionalDouble nested = findQuality(value, depth + 1);
                if (nested.isPresent()) return nested;
            }
        }
        return OptionalDouble.empty();
    }

    private static boolean isQualityKey(String key) {
        String compact = key.replaceAll("[^a-z0-9]", "");
        return compact.contains("quality") || compact.endsWith("score");
    }

    private static OptionalDouble numeric(Tag tag) {
        if (tag instanceof NumericTag number) return OptionalDouble.of(number.getAsDouble());
        if (tag != null) {
            try {
                String text = tag.getAsString().replace("%", "").trim();
                if (!text.isEmpty()) return OptionalDouble.of(Double.parseDouble(text));
            } catch (NumberFormatException ignored) {
                // Unknown quality labels use the safe baseline.
            }
        }
        return OptionalDouble.empty();
    }

    private static float normalize(double value) {
        return clamp((float) (value > 1.0D ? value / 100.0D : value));
    }

    private static float clamp(float value) {
        if (Float.isNaN(value)) return DEFAULT_QUALITY;
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
