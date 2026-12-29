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
    private static final Resistance MANTLE = new Resistance(0.08D, 0.08D);
    private static final Resistance BALANCED = new Resistance(0.12D, 0.12D);
    private static final Resistance MIRAGE = new Resistance(0.14D, 0.14D);
    private static final Resistance COLD = new Resistance(0.22D, 0.05D);
    private static final Resistance HOT = new Resistance(0.05D, 0.22D);

    private CloakThermalProfile() {}

    /** Returns null for non-cloaks and gliding cloaks, which must stay in the chest slot. */
    public static Resistance forRegistryPath(String path) {
        if (path == null) return null;
        String id = path.toLowerCase(Locale.ROOT);
        if (!isWearableCloakPath(id)) return null;

        // A one-sided mantle covers less of the body than a full cloak.
        if (id.contains("mantle")) return MANTLE;

        if (containsAny(id, "frost", "ice", "snow", "winter", "arctic")) return COLD;
        if (containsAny(id, "desert", "sun", "ember", "fire", "ash", "volcanic")) return HOT;
        if (id.contains("mirage")) return MIRAGE;
        return BALANCED;
    }

    public static boolean isWearableCloakPath(String path) {
        if (path == null) return false;
        String id = path.toLowerCase(Locale.ROOT);
        if (id.contains("gliding") || id.contains("elytra_wing")) return false;
        return id.contains("cloak") || id.contains("mantle");
    }

    private static boolean containsAny(String value, String... fragments) {
        for (String fragment : fragments) {
            if (value.contains(fragment)) return true;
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
            return Math.max(0.0D, Math.min(0.22D, value));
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
