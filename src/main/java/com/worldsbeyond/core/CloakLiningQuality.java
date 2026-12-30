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

/** Reads and normalizes fabric quality from Weavers Paradise and compatible item data. */
public final class CloakLiningQuality {
    public static final String QUALITY_KEY = "WorldsBeyondLiningQuality";
    public static final String QUALITY_SOURCE_KEY = "WorldsBeyondLiningQualitySource";
    public static final String SOURCE_WEAVERS_PARADISE = "weavers_paradise";
    public static final String SOURCE_FALLBACK = "fallback";

    public static final float DEFAULT_QUALITY = 0.65F;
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
        Tag carriedQuality = stack.getTag().get(QUALITY_KEY);
        if (carriedQuality instanceof NumericTag number) {
            return OptionalDouble.of(clamp((float) number.getAsDouble()));
        }
        return readFabricQuality(stack.getTag());
    }

    /** Reads quality from nested cloth or cloth-block NBT using deterministic key priority. */
    public static OptionalDouble readFabricQuality(CompoundTag tag) {
        if (tag == null) return OptionalDouble.empty();
        Candidate candidate = findBestQuality(tag, 0);
        return candidate == null ? OptionalDouble.empty() : OptionalDouble.of(candidate.quality());
    }

    /**
     * Normalizes an unlabelled score: 0..1 is already normalized and values above
     * 1 are interpreted as percentages. Star scales are handled by their named keys.
     */
    public static float normalizeQuality(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return DEFAULT_QUALITY;
        return clamp((float) (value > 1.0D ? value / 100.0D : value));
    }

    /**
     * Reads quality from an applied lining's nested NBT. The stored value is
     * normalized when written; older or incomplete save data safely uses 65%.
     */
    public static float qualityFromData(CompoundTag data) {
        if (data == null) return DEFAULT_QUALITY;
        Tag stored = data.get("Quality");
        if (stored instanceof NumericTag number) {
            // Worlds Beyond stores this field normalized (0..1), unlike
            // Weavers Paradise's source "quality" field (0..10).
            return normalizeQuality(number.getAsDouble());
        }
        if (stored != null) {
            OptionalDouble parsed = parseTextQuality("quality", stored.getAsString());
            if (parsed.isPresent()) return clamp((float) parsed.getAsDouble());
        }
        OptionalDouble nested = readFabricQuality(data);
        return nested.isPresent() ? clamp((float) nested.getAsDouble()) : DEFAULT_QUALITY;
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

    public static String sourceKey(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) {
            return "tooltip.worldsbeyond.lining.source.fallback";
        }
        CompoundTag root = stack.getTag();
        if (root.contains(CloakLiningItem.NBT_KEY, Tag.TAG_COMPOUND)) {
            return sourceKey(root.getCompound(CloakLiningItem.NBT_KEY));
        }
        return SOURCE_WEAVERS_PARADISE.equals(source(stack))
            ? "tooltip.worldsbeyond.lining.source.weavers_paradise"
            : "tooltip.worldsbeyond.lining.source.fallback";
    }

    /** Source stored inside an applied cloak's nested lining data. */
    public static String sourceKey(CompoundTag liningData) {
        return liningData != null
            && SOURCE_WEAVERS_PARADISE.equals(liningData.getString("QualitySource"))
            ? "tooltip.worldsbeyond.lining.source.weavers_paradise"
            : "tooltip.worldsbeyond.lining.source.fallback";
    }

    public static String source(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return SOURCE_FALLBACK;
        String source = stack.getTag().getString(QUALITY_SOURCE_KEY);
        return SOURCE_WEAVERS_PARADISE.equals(source) ? SOURCE_WEAVERS_PARADISE : SOURCE_FALLBACK;
    }

    public static void storeQuality(ItemStack lining, float quality) {
        storeQuality(lining, quality, SOURCE_FALLBACK);
    }

    public static void storeQuality(ItemStack lining, float quality, String source) {
        if (lining == null || lining.isEmpty()) return;
        lining.getOrCreateTag().putFloat(QUALITY_KEY, clamp(quality));
        lining.getOrCreateTag().putString(QUALITY_SOURCE_KEY,
            SOURCE_WEAVERS_PARADISE.equals(source) ? SOURCE_WEAVERS_PARADISE : SOURCE_FALLBACK);
    }

    private static Candidate findBestQuality(Tag tag, int depth) {
        if (tag == null || depth > 12) return null;
        Candidate best = null;

        if (tag instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys()) {
                Tag value = compound.get(key);
                String normalized = key.toLowerCase(Locale.ROOT);
                if (isQualityKey(normalized)) {
                    OptionalDouble parsed = parseQuality(normalized, value);
                    if (parsed.isPresent()) {
                        best = better(best, new Candidate(parsed.getAsDouble(), keyPriority(normalized), depth));
                    }
                }
                best = better(best, findBestQuality(value, depth + 1));
            }
        } else if (tag instanceof ListTag list) {
            for (Tag value : list) {
                best = better(best, findBestQuality(value, depth + 1));
            }
        }
        return best;
    }

    private static Candidate better(Candidate current, Candidate candidate) {
        if (candidate == null) return current;
        if (current == null) return candidate;
        if (candidate.priority() != current.priority()) {
            return candidate.priority() < current.priority() ? candidate : current;
        }
        if (candidate.depth() != current.depth()) {
            return candidate.depth() < current.depth() ? candidate : current;
        }
        return candidate.quality() > current.quality() ? candidate : current;
    }

    private static int keyPriority(String key) {
        String compact = compact(key);
        if ("quality".equals(compact)) return 0;
        if ("weavingquality".equals(compact) || "fabricquality".equals(compact)
            || "clothquality".equals(compact)) return 1;
        if (isPercentageKey(key) || isStarKey(key)) return 2;
        if (compact.endsWith("score")) return 3;
        return 4;
    }

    private static boolean isQualityKey(String key) {
        String compact = compact(key);
        return compact.contains("quality") || compact.endsWith("score")
            || compact.contains("star") || compact.contains("rating");
    }

    private static String compact(String key) {
        return key.replaceAll("[^a-z0-9]", "");
    }

    private static boolean isStarKey(String key) {
        String compact = compact(key);
        return compact.contains("star") || compact.contains("rating");
    }

    private static boolean isPercentageKey(String key) {
        String compact = compact(key);
        return compact.contains("percent") || compact.endsWith("pct");
    }

    private static OptionalDouble parseQuality(String key, Tag tag) {
        if (tag instanceof NumericTag number) {
            double raw = number.getAsDouble();
            if (isPercentageKey(key)) return OptionalDouble.of(clamp((float) (raw / 100.0D)));
            if (isStarKey(key) && raw >= 0.0D && raw <= 5.0D) {
                return OptionalDouble.of(clamp((float) (raw / 5.0D)));
            }
            if ("quality".equals(compact(key)) && isWholeNumber(raw) && raw >= 0.0D && raw <= 10.0D) {
                // Weavers Paradise uses 0..10: each two points are one full star.
                return OptionalDouble.of(clamp((float) (raw / 10.0D)));
            }
            return OptionalDouble.of(normalizeQuality(raw));
        }
        return tag == null ? OptionalDouble.empty() : parseTextQuality(key, tag.getAsString());
    }

    private static OptionalDouble parseTextQuality(String key, String value) {
        String text = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (text.isEmpty()) return OptionalDouble.empty();

        long filledStars = text.chars().filter(character -> character == '★' || character == '⭐').count();
        if (filledStars > 0L) return OptionalDouble.of(clamp(filledStars / 5.0F));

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
        if ("quality".equals(compact(key)) && isWholeNumber(numeric)
            && numeric >= 0.0D && numeric <= 10.0D) {
            return OptionalDouble.of(clamp((float) (numeric / 10.0D)));
        }
        return OptionalDouble.of(normalizeQuality(numeric));
    }

    private static boolean isWholeNumber(double value) {
        return Double.isFinite(value) && value == Math.rint(value);
    }

    private static float clamp(float value) {
        if (Float.isNaN(value)) return DEFAULT_QUALITY;
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private record Candidate(double quality, int priority, int depth) {}
}
