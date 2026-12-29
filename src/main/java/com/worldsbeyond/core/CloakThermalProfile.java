package com.worldsbeyond.core;

import java.util.Locale;

/**
 * Small, data-free thermal profiles for Capes & Cloaks items.
 *
 * The result is deliberately capped below 0.25 per temperature threshold:
 * a cosmetic cloak helps with weather, but does not replace proper armor,
 * food, insulation items or environmental preparation.
 */
public final class CloakThermalProfile {
    private static final double MAX_RESISTANCE = 0.22D;

    private static final Resistance MANTLE = new Resistance(0.08D, 0.08D);
    private static final Resistance BALANCED = new Resistance(0.12D, 0.12D);
    private static final Resistance MIRAGE = new Resistance(0.14D, 0.14D);
    private static final Resistance COLD = new Resistance(0.22D, 0.05D);
    private static final Resistance HOT = new Resistance(0.05D, 0.22D);

    private CloakThermalProfile() {}

    /**
     * Resolves a cloak profile from its registry path.
     *
     * Normal cloaks and chest-slot gliding cloaks share the same thermal
     * ecosystem. A gliding variant keeps the theme of its base cloak, so a
     * gliding frost cloak remains cold-oriented and a gliding desert cloak
     * remains heat-oriented.
     *
     * Theme matching uses complete path tokens rather than substring matches:
     * this prevents names such as "price_cloak" or "sunday_cloak" from gaining
     * unintended elemental bonuses.
     */
    public static Resistance forRegistryPath(String path) {
        if (path == null) return null;
        String id = path.toLowerCase(Locale.ROOT);
        if (!isThermalCloakPath(id)) return null;

        if (containsToken(id, "mirage")) return MIRAGE;
        if (containsAnyToken(id, "frost", "frosted", "frosty", "frozen",
            "ice", "icy", "snow", "snowy", "winter", "arctic",
            "glacier", "glacial", "blizzard")) {
            return COLD;
        }
        if (containsAnyToken(id, "desert", "sun", "solar", "ember", "fire",
            "fiery", "ash", "volcanic", "volcano", "lava", "flame",
            "heat", "inferno", "burning")) {
            return HOT;
        }
        if (id.contains("mantle")) return MANTLE;
        return BALANCED;
    }

    /**
     * Items eligible for the dedicated Curios cloak slot.
     * Gliding variants deliberately stay out of Curios because Capes & Cloaks
     * uses the chest equipment slot to preserve elytra flight behaviour.
     */
    public static boolean isWearableCloakPath(String path) {
        if (path == null) return false;
        String id = path.toLowerCase(Locale.ROOT);
        if (isGlidingCloakPath(id) || containsAnyToken(id, "wing", "wings",
            "winged", "flight", "flying")) {
            return false;
        }
        return id.contains("cloak") || id.contains("mantle");
    }

    /**
     * Recognizes Capes & Cloaks' winged/gliding transformations by registry
     * path. These remain chest-slot equipment; this predicate only connects
     * them to the shared thermal system and tooltip.
     */
    public static boolean isGlidingCloakPath(String path) {
        if (path == null) return false;
        String id = path.toLowerCase(Locale.ROOT);
        if (!id.contains("cloak")) return false;
        return containsAnyToken(id, "glide", "gliding", "glider", "elytra",
            "wing", "wings", "winged", "flight", "flying");
    }

    /** All Capes & Cloaks variants that can receive thermal protection. */
    public static boolean isThermalCloakPath(String path) {
        return isWearableCloakPath(path) || isGlidingCloakPath(path);
    }

    /**
     * Chooses one best profile from all equipped cloaks. Values are never added:
     * the strongest overall single cloak wins. Balanced profiles win exact-power
     * ties, then a cold-oriented profile is used as a stable final tie-breaker.
     */
    public static Resistance strongestSingleProfile(Iterable<Resistance> profiles) {
        Resistance best = null;
        for (Resistance candidate : profiles) {
            if (candidate == null) continue;
            if (best == null || compareStrength(candidate, best) > 0) {
                best = candidate;
            }
        }
        return best;
    }

    private static int compareStrength(Resistance left, Resistance right) {
        int total = Double.compare(left.cold() + left.heat(), right.cold() + right.heat());
        if (total != 0) return total;

        int balance = Double.compare(Math.min(left.cold(), left.heat()),
            Math.min(right.cold(), right.heat()));
        if (balance != 0) return balance;

        return Double.compare(left.cold(), right.cold());
    }

    private static boolean containsAnyToken(String value, String... tokens) {
        for (String token : tokens) {
            if (containsToken(value, token)) return true;
        }
        return false;
    }

    private static boolean containsToken(String value, String expected) {
        for (String token : value.split("[^a-z0-9]+")) {
            if (expected.equals(token)) return true;
        }
        return false;
    }

    /** Positive values widen the player's comfortable range in that direction. */
    public record Resistance(double cold, double heat) {
        public Resistance {
            cold = clamp(cold);
            heat = clamp(heat);
        }

        private static double clamp(double value) {
            if (Double.isNaN(value)) return 0.0D;
            return Math.max(0.0D, Math.min(MAX_RESISTANCE, value));
        }

        /** Cold Sweat's freezing_point moves down to make cold environments safer. */
        public double freezingPointModifier() {
            return -cold;
        }

        /** Cold Sweat's burning_point moves up to make hot environments safer. */
        public double burningPointModifier() {
            return heat;
        }
    }
}
