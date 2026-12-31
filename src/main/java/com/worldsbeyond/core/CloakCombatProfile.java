package com.worldsbeyond.core;

import java.util.Locale;

/**
 * Small, identity-preserving combat bonuses for the 28 supported Capes & Cloaks
 * designs. Bonuses are additive attribute modifiers while the functional cloak
 * is worn; cosmetic wardrobe appearances never activate them.
 */
public final class CloakCombatProfile {
    private static final Stats SHADOW = new Stats(0.35D, 0.60D, 0.00D);
    private static final Stats MIRAGE = new Stats(0.25D, 0.80D, 0.00D);
    private static final Stats WAYWARD = new Stats(0.45D, 0.55D, 0.00D);
    private static final Stats DREAD = new Stats(0.80D, 0.25D, 0.00D);
    private static final Stats INKBLOT = new Stats(0.30D, 0.70D, 0.00D);
    private static final Stats ECLIPSE = new Stats(0.50D, 0.50D, 0.05D);
    private static final Stats RAVEN = new Stats(0.55D, 0.35D, 0.00D);
    private static final Stats RONIN = new Stats(0.70D, 0.40D, 0.00D);
    private static final Stats SPIDER = new Stats(0.35D, 0.65D, 0.05D);
    private static final Stats VIPER = new Stats(0.85D, 0.25D, 0.00D);
    private static final Stats RUNIC = new Stats(0.30D, 0.90D, 0.10D);
    private static final Stats DESERT_WANDERER = new Stats(0.25D, 0.55D, 0.00D);
    private static final Stats HORIZON = new Stats(0.40D, 0.65D, 0.00D);
    private static final Stats KINGS = new Stats(0.45D, 1.00D, 0.10D);
    private static final Stats CRIMSON_KINGS = new Stats(0.75D, 0.55D, 0.05D);
    private static final Stats COMMANDERS = new Stats(0.50D, 0.85D, 0.10D);
    private static final Stats BURGUNDY_COMMANDERS = new Stats(0.55D, 0.75D, 0.10D);
    private static final Stats KNIGHTS_MANTLE = new Stats(0.20D, 1.20D, 0.20D);
    private static final Stats SILVER_KNIGHTS_MANTLE = new Stats(0.25D, 1.35D, 0.25D);
    private static final Stats COWBOY = new Stats(0.60D, 0.45D, 0.00D);
    private static final Stats WIZARD = new Stats(0.50D, 0.40D, 0.05D);
    private static final Stats ELVEN = new Stats(0.40D, 0.80D, 0.10D);
    private static final Stats ASCETIC = new Stats(0.25D, 1.05D, 0.20D);
    private static final Stats SHELLGUARD = new Stats(0.20D, 1.50D, 0.35D);
    private static final Stats ZENITH = new Stats(0.70D, 0.45D, 0.05D);
    private static final Stats MENTOR = new Stats(0.40D, 0.90D, 0.15D);
    private static final Stats TRAVELER = new Stats(0.35D, 0.70D, 0.00D);
    private static final Stats UMBRAL = new Stats(0.75D, 0.85D, 0.10D);
    private static final Stats UNKNOWN = new Stats(0.15D, 0.40D, 0.00D);

    private CloakCombatProfile() {}

    /** Resolves a cloak's base attack and defence bonuses by registry path. */
    public static Stats forRegistryPath(String path) {
        if (path == null || !CloakThermalProfile.isThermalCloakPath(path)) return null;
        String id = path.toLowerCase(Locale.ROOT);

        // Match the exact Capes & Cloaks 1.3.0 IDs as well as legacy aliases.
        if (id.equals("cloak") || id.startsWith("cloak_")) return SHADOW;
        if (containsToken(id, "crimson")) return CRIMSON_KINGS;
        if (containsToken(id, "dark")) return DREAD;
        if (containsToken(id, "royal")) return KINGS;
        if (containsToken(id, "umbral")) return UMBRAL;

        if (containsToken(id, "mirage")) return MIRAGE;
        if (containsToken(id, "burgundy") && containsAny(id, "commander", "commanders")) return BURGUNDY_COMMANDERS;
        if (containsToken(id, "silver") && containsAny(id, "knight", "knights")) return SILVER_KNIGHTS_MANTLE;
        if (containsAll(id, "desert", "wanderer")) return DESERT_WANDERER;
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
        if (containsAny(id, "king", "kings")) return KINGS;
        if (containsAny(id, "commander", "commanders")) return COMMANDERS;
        if (containsAny(id, "knight", "knights") || containsToken(id, "mantle")) return KNIGHTS_MANTLE;
        if (containsToken(id, "cowboy")) return COWBOY;
        if (containsAny(id, "wizard", "wizards")) return WIZARD;
        if (containsToken(id, "elven")) return ELVEN;
        if (containsAny(id, "ascetic", "ascetics")) return ASCETIC;
        if (containsToken(id, "shellguard")) return SHELLGUARD;
        if (containsToken(id, "zenith")) return ZENITH;
        if (containsAny(id, "mentor", "mentors")) return MENTOR;
        if (containsAny(id, "traveler", "travelers", "traveller", "travellers")) return TRAVELER;
        return UNKNOWN;
    }

    private static boolean containsAll(String value, String... tokens) {
        for (String token : tokens) if (!containsToken(value, token)) return false;
        return true;
    }

    private static boolean containsAny(String value, String... tokens) {
        for (String token : tokens) if (containsToken(value, token)) return true;
        return false;
    }

    private static boolean containsToken(String value, String expected) {
        for (String token : value.split("[^a-z0-9]+")) {
            if (expected.equals(token)) return true;
        }
        return false;
    }

    /** Values are additive Minecraft attributes, not percentages. */
    public record Stats(double attackDamage, double armor, double armorToughness) {
        public Stats {
            attackDamage = clamp(attackDamage, 3.0D);
            armor = clamp(armor, 6.0D);
            armorToughness = clamp(armorToughness, 2.0D);
        }

        public Stats plus(Stats other) {
            if (other == null) return this;
            return new Stats(attackDamage + other.attackDamage,
                armor + other.armor, armorToughness + other.armorToughness);
        }

        private static double clamp(double value, double maximum) {
            if (Double.isNaN(value)) return 0.0D;
            return Math.max(0.0D, Math.min(maximum, value));
        }
    }
}
