package com.worldsbeyond.core;

import java.util.Locale;

/**
 * Individual, deliberately modest temperature profiles for all 28 Capes & Cloaks
 * cloak designs documented for the supported 1.20.1 release.
 *
 * Percentages are represented as fractions and capped at 22% per temperature
 * threshold. Visual recolours of one cloak share its profile; gliding variants
 * inherit the profile of the cloak they were made from.
 */
public final class CloakThermalProfile {
    private static final double MAX_RESISTANCE = 0.32D;

    private static final Resistance SHADOW = new Resistance(0.18D, 0.10D);
    private static final Resistance MIRAGE = new Resistance(0.14D, 0.14D);
    private static final Resistance WAYWARD = new Resistance(0.16D, 0.18D);
    private static final Resistance DREAD = new Resistance(0.07D, 0.22D);
    private static final Resistance INKBLOT = new Resistance(0.11D, 0.16D);
    private static final Resistance ECLIPSE = new Resistance(0.16D, 0.13D);
    private static final Resistance RAVEN = new Resistance(0.20D, 0.08D);
    private static final Resistance RONIN = new Resistance(0.12D, 0.17D);
    private static final Resistance SPIDER = new Resistance(0.10D, 0.15D);
    private static final Resistance VIPER = new Resistance(0.06D, 0.21D);
    private static final Resistance RUNIC = new Resistance(0.21D, 0.09D);
    private static final Resistance DESERT_WANDERER = new Resistance(0.05D, 0.22D);
    private static final Resistance HORIZON = new Resistance(0.13D, 0.15D);
    private static final Resistance KINGS = new Resistance(0.20D, 0.12D);
    private static final Resistance CRIMSON_KINGS = new Resistance(0.14D, 0.19D);
    private static final Resistance COMMANDERS = new Resistance(0.17D, 0.12D);
    private static final Resistance BURGUNDY_COMMANDERS = new Resistance(0.15D, 0.18D);
    private static final Resistance KNIGHTS_MANTLE = new Resistance(0.08D, 0.08D);
    private static final Resistance SILVER_KNIGHTS_MANTLE = new Resistance(0.10D, 0.12D);
    private static final Resistance COWBOY = new Resistance(0.11D, 0.20D);
    private static final Resistance WIZARD = new Resistance(0.19D, 0.15D);
    private static final Resistance ELVEN = new Resistance(0.21D, 0.08D);
    private static final Resistance ASCETIC = new Resistance(0.20D, 0.09D);
    private static final Resistance SHELLGUARD = new Resistance(0.22D, 0.11D);
    private static final Resistance ZENITH = new Resistance(0.12D, 0.21D);
    private static final Resistance MENTOR = new Resistance(0.18D, 0.13D);
    private static final Resistance TRAVELER = new Resistance(0.12D, 0.12D);

    private static final Resistance UMBRAL = new Resistance(0.17D, 0.17D);
    private static final Resistance UNKNOWN = new Resistance(0.10D, 0.10D);

    private CloakThermalProfile() {}

    /**
     * Resolves the item's own profile by its Capes & Cloaks registry path.
     * Known cloak names are matched as full tokens so unrelated words cannot
     * accidentally activate an elemental category. Singular and possessive
     * registry spellings are both accepted.
     */
    public static Resistance forRegistryPath(String path) {
        if (path == null) return null;
        String id = path.toLowerCase(Locale.ROOT);
        if (!isThermalCloakPath(id)) return null;

        // These aliases match the real Capes & Cloaks 1.3.0 registry IDs.
        // "cloak" is the base Shadow Cloak; its visual variants share the profile.
        if (id.equals("cloak") || id.startsWith("cloak_")) return SHADOW;
        if (containsToken(id, "crimson")) return CRIMSON_KINGS;
        if (containsToken(id, "dark")) return DREAD;
        if (containsToken(id, "royal")) return KINGS;
        if (containsToken(id, "umbral")) return UMBRAL;

        // Compound names must be checked before their shorter components.
        if (containsToken(id, "mirage")) return MIRAGE;
        if (containsToken(id, "burgundy") && containsAnyToken(id, "commander", "commanders")) return BURGUNDY_COMMANDERS;
        if (containsToken(id, "silver") && containsAnyToken(id, "knight", "knights")) return SILVER_KNIGHTS_MANTLE;
        if (containsAllTokens(id, "desert", "wanderer")) return DESERT_WANDERER;
        if (containsToken(id, "shadow")) return SHADOW;
        if (containsToken(id, "wayward")) return WAYWARD;
        if (containsToken(id, "dread")) return DREAD;
        if (containsToken(id, "inkblot")) return INKBLOT;
        if (containsToken(id, "eclipse")) return ECLIPSE;
        if (containsToken(id, "raven")) return RAVEN;
        if (containsToken(id, "ronin")) return RONIN;
        if (containsToken(id, "spider")) return SPIDER;
        if (containsToken(id, "viper")) return VIPER;
        if (containsToken(id, "runic")) return RUNIC;
        if (containsToken(id, "horizon")) return HORIZON;
        if (containsAnyToken(id, "king", "kings")) return KINGS;
        if (containsAnyToken(id, "commander", "commanders")) return COMMANDERS;
        if (containsAnyToken(id, "knight", "knights") || containsToken(id, "mantle")) return KNIGHTS_MANTLE;
        if (containsToken(id, "cowboy")) return COWBOY;
        if (containsAnyToken(id, "wizard", "wizards")) return WIZARD;
        if (containsToken(id, "elven")) return ELVEN;
        if (containsAnyToken(id, "ascetic", "ascetics")) return ASCETIC;
        if (containsToken(id, "shellguard")) return SHELLGUARD;
        if (containsToken(id, "zenith")) return ZENITH;
        if (containsAnyToken(id, "mentor", "mentors")) return MENTOR;
        if (containsAnyToken(id, "traveler", "travelers", "traveller", "travellers")) return TRAVELER;

        // New or third-party-looking cloak IDs remain modest rather than receiving
        // a strong elemental bonus based on a guessed name.
        return UNKNOWN;
    }

    /** Items eligible for the dedicated Curios cloak slot. */
    public static boolean isWearableCloakPath(String path) {
        if (path == null) return false;
        String id = path.toLowerCase(Locale.ROOT);
        if (isGlidingCloakPath(id) || containsAnyToken(id, "wing", "wings",
            "winged", "flight", "flying")) {
            return false;
        }
        return id.contains("cloak") || id.contains("mantle") || containsToken(id, "coat");
    }

    /** Gliding transformations remain in the vanilla chest slot. */
    public static boolean isGlidingCloakPath(String path) {
        if (path == null) return false;
        String id = path.toLowerCase(Locale.ROOT);
        if (!id.contains("cloak")) return false;
        return containsAnyToken(id, "glide", "gliding", "glider", "elytra",
            "wing", "wings", "winged", "flight", "flying");
    }

    /** All Capes & Cloaks cloak categories eligible for temperature protection. */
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

    private static boolean containsAllTokens(String value, String... expected) {
        for (String token : expected) {
            if (!containsToken(value, token)) return false;
        }
        return true;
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
