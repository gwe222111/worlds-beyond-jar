package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts numeric or star-based fabric quality saved by Weavers Paradise. */
public final class CloakLiningQuality {
    public static final String QUALITY_KEY = "WorldsBeyondLiningQuality";
    private static final float DEFAULT_QUALITY = 0.65F;
    private static final Pattern STAR_FRACTION = Pattern.compile(
        "^([0-5](?:[.,]\\d+)?)\\s*(?:/|of)\\s*5(?:\\s*stars?)?$");
    private static final Pattern STAR_WORDS = Pattern.compile(
        "^([0-5](?:[.,]\\d+)?)\\s*stars?$");
    private static final Pattern NUMBER = Pattern.compile("^[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)$");

    private CloakLiningQuality() {}

    public static float readStoredQuality(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return DEFAULT_QUALITY;
        Tag stored = stack.getTag().get(QUALITY_KEY);
        if (stored instanceof NumericTag number) return clamp((float) number.getAsDouble());
        OptionalDouble value = readFabricQuality(stack.getTag());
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

    private static boolean isStarKey(String key) {
        return key.contains("star") || key.contains("rating");
    }

    private static boolean isPercentageKey(String key) {
        String compact = key.replaceAll("[^a-z0-9]", "");
        return compact.contains("percent") || compact.endsWith("pct");
    }

    private static OptionalDouble parseQuality(String key, Tag tag) {
        if (tag instanceof NumericTag number) {
            double raw = number.getAsDouble();
            if (isPercentageKey(key)) {
                return OptionalDouble.of(clamp((float) (raw / 100.0D)));
            }
            if (isStarKey(key) && raw >= 0.0D && raw <= 5.0D) {
                return OptionalDouble.of(clamp((float) (raw / 5.0D)));
            }
            // Weavers Paradise stores cloth quality as an integer from 0 to 10.
            // Every two points are one full star, so its five-star cloth is quality=10.
            // Treat the exact generic "quality" key as that half-star scale.
            if (key.replaceAll("[^a-z0-9]", "").equals("quality")
                && raw >= 0.0D && raw <= 10.0D && raw == Math.rint(raw)) {
                return OptionalDouble.of(clamp((float) (raw / 10.0D)));
            }
            return OptionalDouble.of(normalizeQuality(raw));
        }

        if (tag == null) return OptionalDouble.empty();
        return parseTextQuality(key, tag.getAsString());
    }

    private static OptionalDouble parseTextQuality(String key, String value) {
        String text = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty()) return OptionalDouble.empty();

        long filledStars = text.chars().filter(character -> character == '★' || character == '⭐').count();
        if (filledStars > 0L) {
            return OptionalDouble.of(clamp(filledStars / 5.0F));
        }

        String normalized = text.replace(',', '.');
        Matcher fraction = STAR_FRACTION.matcher(normalized);
        if (fraction.matches()) {
            return OptionalDouble.of(clamp((float) (Double.parseDouble(fraction.group(1)) / 5.0D)));
        }
        Matcher starWords = STAR_WORDS.matcher(normalized);
        if (starWords.matches()) {
            return OptionalDouble.of(clamp((float) (Double.parseDouble(starWords.group(1)) / 5.0D)));
        }

        boolean explicitPercent = normalized.endsWith("%")
            || normalized.endsWith("percent") || normalized.endsWith("pct")
            || isPercentageKey(key);
        String numericText = normalized.replace("%", "")
            .replace("percent", "").replace("pct", "").trim();
        if (!NUMBER.matcher(numericText).matches()) return OptionalDouble.empty();

        double numeric = Double.parseDouble(numericText);
        if (explicitPercent) return OptionalDouble.of(clamp((float) (numeric / 100.0D)));
        if (isStarKey(key) && numeric >= 0.0D && numeric <= 5.0D) {
            return OptionalDouble.of(clamp((float) (numeric / 5.0D)));
        }
        return OptionalDouble.of(normalizeQuality(numeric));
    }

    private static float clamp(float value) {
        if (Float.isNaN(value)) return DEFAULT_QUALITY;
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
