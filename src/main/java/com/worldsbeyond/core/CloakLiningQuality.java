package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.OptionalDouble;

/** Extracts numeric or star-based fabric quality saved by Weavers Paradise. */
public final class CloakLiningQuality {
    public static final String QUALITY_KEY = "WorldsBeyondLiningQuality";
    private static final float DEFAULT_QUALITY = 0.65F;

    private CloakLiningQuality() {}

    public static float readStoredQuality(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return DEFAULT_QUALITY;
        CompoundTag tag = stack.getTag();
        if (tag.contains(QUALITY_KEY)) return clamp(tag.getFloat(QUALITY_KEY));
        OptionalDouble value = readFabricQuality(tag);
        return value.isPresent() ? clamp((float) value.getAsDouble()) : DEFAULT_QUALITY;
    }

    public static OptionalDouble readFabricQuality(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return OptionalDouble.empty();
        return readFabricQuality(stack.getTag());
    }

    /** Reads and normalizes quality from nested cloth or cloth-block NBT data. */
    public static OptionalDouble readFabricQuality(CompoundTag tag) {
        return tag == null ? OptionalDouble.empty() : findQuality(tag, 0);
    }

    /** Accepts 0..1 scores, 0..100 percentages and integer 1..5 star ratings. */
    public static float normalizeQuality(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return DEFAULT_QUALITY;
        if (value > 1.0D && value <= 5.0D && value == Math.rint(value)) {
            return clamp((float) (value / 5.0D));
        }
        return clamp((float) (value > 1.0D ? value / 100.0D : value));
    }

    public static int stars(float quality) {
        return Math.max(0, Math.min(5, Math.round(clamp(quality) * 5.0F)));
    }

    public static String starString(float quality) {
        int count = stars(quality);
        return "★".repeat(count) + "☆".repeat(5 - count);
    }

    /** Stable localized grade key for the five visible fabric-quality ranks. */
    public static String gradeKey(float quality) {
        return "tooltip.worldsbeyond.lining.grade." + Math.max(1, stars(quality));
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
                    OptionalDouble parsed = parseQuality(normalized, value);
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
        return compact.contains("quality") || compact.endsWith("score")
            || compact.contains("star") || compact.contains("rating");
    }

    private static OptionalDouble parseQuality(String key, Tag tag) {
        if (tag instanceof NumericTag number) {
            double raw = number.getAsDouble();
            if ((key.contains("star") || key.contains("rating"))
                && raw >= 0.0D && raw <= 5.0D) {
                return OptionalDouble.of(clamp((float) (raw / 5.0D)));
            }
            // Weavers Paradise can store an integer star count as item quality.
            if ((tag.getId() == Tag.TAG_BYTE || tag.getId() == Tag.TAG_SHORT || tag.getId() == Tag.TAG_INT)
                && raw >= 1.0D && raw <= 5.0D) {
                return OptionalDouble.of(clamp((float) (raw / 5.0D)));
            }
            return OptionalDouble.of(normalizeQuality(raw));
        }

        if (tag != null) {
            String text = tag.getAsString().trim();
            long filledStars = text.chars().filter(character -> character == '★' || character == '⭐').count();
            if (filledStars > 0L) {
                return OptionalDouble.of(clamp(filledStars / 5.0F));
            }
            try {
                String numericText = text.replace("%", "").trim();
                if (numericText.matches("[1-5]\\s*/\\s*5")) {
                    return OptionalDouble.of(Integer.parseInt(numericText.substring(0, 1)) / 5.0D);
                }
                if (numericText.matches("[1-5]\\\\s*(?:stars?|\\\\u0437\\\\u0432\\\\u0451\\\\u0437\\\\u0434(?:\\\\u044b|\\\\u0430)?)")) {
                    return OptionalDouble.of(Integer.parseInt(numericText.substring(0, 1)) / 5.0D);
                }
                if (!numericText.isEmpty()) return OptionalDouble.of(normalizeQuality(Double.parseDouble(numericText)));
            } catch (NumberFormatException ignored) {
                // Unknown quality labels use the safe baseline.
            }
        }
        return OptionalDouble.empty();
    }

    private static float clamp(float value) {
        if (Float.isNaN(value)) return DEFAULT_QUALITY;
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
