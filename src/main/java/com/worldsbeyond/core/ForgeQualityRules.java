package com.worldsbeyond.core;

/** Pure quality, combat and mastery math for the optional combined forging workflow. */
public final class ForgeQualityRules {
    private static final int[] MASTERY_THRESHOLDS = {0, 100, 250, 450, 700, 1000};

    private ForgeQualityRules() {}

    public static int clampScore(int value) {
        return Math.max(0, Math.min(100, value));
    }

    /** Normalize common 0..1, 0..10 and 0..100 third-party scales to 0..100. */
    public static int normalizeScore(double value) {
        if (!Double.isFinite(value) || value < 0.0D) return -1;
        double normalized = value <= 1.0D ? value * 100.0D
            : value <= 10.0D ? value * 10.0D : value;
        return clampScore((int) Math.round(normalized));
    }

    /** Missing source scales are ignored; mastery and workshop add bounded craft experience. */
    public static int overallQuality(int realForging, int overgeared, int masteryLevel, int workshopTier) {
        int count = 0;
        int total = 0;
        if (realForging >= 0) { total += clampScore(realForging); count++; }
        if (overgeared >= 0) { total += clampScore(overgeared); count++; }
        int base = count == 0 ? 45 : Math.round((float) total / count);
        int masteryBonus = Math.max(0, Math.min(5, masteryLevel - 1)) * 2;
        int workshopBonus = Math.max(0, Math.min(4, workshopTier - 1)) * 2;
        return clampScore(base + masteryBonus + workshopBonus);
    }

    /** Race heritage, committed racial stages and forge-aligned patrons add a small capped craft bonus. */
    public static int heritageQualityBonus(String raceId, String patronId, int selectedRacePhases) {
        int raceBonus = switch (raceId == null ? "" : raceId) {
            case "dwarf" -> 3;
            case "construct" -> 2;
            case "dragonborn", "giant_descendant", "elf", "fairy" -> 1;
            default -> 0;
        };
        int patronBonus = switch (patronId == null ? "" : patronId) {
            case "hephaestus", "svarog" -> 3;
            case "athena" -> 1;
            default -> 0;
        };
        int phaseBonus = Math.max(0, Math.min(4, selectedRacePhases));
        return Math.min(10, raceBonus + patronBonus + phaseBonus);
    }

    public static int derivedRating(int sourceValue, int quality) {
        return clampScore(sourceValue >= 0 ? sourceValue : quality);
    }

    /** Maximum +5% weapon damage at a sharpness rating of 100. */
    public static float damageMultiplier(int sharpness) {
        return 1.0F + clampScore(sharpness) * 0.0005F;
    }

    /** Non-weapons never receive a combat bonus merely because they carry forging metadata. */
    public static float damageMultiplier(int sharpness, boolean eligibleWeapon) {
        return eligibleWeapon ? damageMultiplier(sharpness) : 1.0F;
    }

    /** Maximum +4% block breaking speed at a balance rating of 100. */
    public static float miningMultiplier(int balance) {
        return 1.0F + clampScore(balance) * 0.0004F;
    }

    /** Ingots, armour and other forged outputs do not become mining tools. */
    public static float miningMultiplier(int balance, boolean eligibleTool) {
        return eligibleTool ? miningMultiplier(balance) : 1.0F;
    }

    /**
     * Each of four forged armour pieces can reduce incoming damage by at most 1%.
     * The total durability score is therefore bounded to 0..400 and mitigation to 4%.
     */
    public static float armorDamageMultiplier(int totalDurability) {
        int score = Math.max(0, Math.min(400, totalDurability));
        return 1.0F - score * 0.0001F;
    }

    /** Forged material toughness reduces only Worlds Beyond's additional custom durability wear. */
    public static float durabilityWearMultiplier(int durability) {
        return 1.0F - clampScore(durability) * 0.0025F;
    }

    /** Better forged materials also take longer to accumulate exposure wear while carried unsheathed. */
    public static int exposureWearIntervalTicks(int baseTicks, int durability) {
        int base = Math.max(1, baseTicks);
        return (int) Math.round(base * (1.0D + clampScore(durability) * 0.003D));
    }

    public static int masteryLevel(int experience) {
        int safe = Math.max(0, experience);
        int level = 1;
        for (int i = 1; i < MASTERY_THRESHOLDS.length; i++) {
            if (safe >= MASTERY_THRESHOLDS[i]) level = i + 1;
        }
        return level;
    }

    public static int nextMasteryThreshold(int experience) {
        int safe = Math.max(0, experience);
        for (int threshold : MASTERY_THRESHOLDS) {
            if (safe < threshold) return threshold;
        }
        return MASTERY_THRESHOLDS[MASTERY_THRESHOLDS.length - 1];
    }
}
