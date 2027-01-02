package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server-owned Divine Path progression.
 *
 * Combat and patron-contract XP advances the 364-level Divine Path
 * automatically. Each level adds to a shared upgrade-point budget that
 * reaches exactly 729 points at level 364. Players spend those points on
 * eight attributes, connected active skills, passives and attribute nodes.
 */
public final class DivineProgress {
    private static final String DATA_KEY = "WorldsBeyondDivinePath";
    private static final String PATRON_KEY = "Patron";
    private static final String FAVOR_KEY = "Favor";
    private static final String POINTS_KEY = "Points";
    private static final String TRAINING_INITIALIZED_KEY = "TrainingInitialized";
    private static final String TRAINING_XP_KEY = "TrainingXP";
    private static final String INVESTED_XP_KEY = "InvestedXP";
    private static final String LEVEL_KEY = "PathLevel";
    private static final String LEVEL_XP_KEY = "LevelTrainingXP";
    private static final String SKILL_REFUNDS_KEY = "SkillRefunds";
    private static final String PAID_SKILL_REFUNDS_KEY = "PaidSkillRefunds";
    private static final String ATTRIBUTES_KEY = "Attributes";
    private static final String POINTS_EARNED_KEY = "PointsEarned";
    private static final String POINT_ECONOMY_INITIALIZED_KEY = "PointEconomyInitialized";
    private static final String AUTO_LEVEL_XP_MIGRATED_KEY = "AutoLevelXpMigrated";
    private static final String PATH_XP_CURVE_VERSION_KEY = "PathXpCurveVersion";
    private static final int PATH_XP_CURVE_VERSION = 2;
    private static final int LEGACY_PATH_XP_COEFFICIENT = 100;
    private static final int PATH_XP_COEFFICIENT = 22;

    public static final int MAX_LEVEL = 364;
    public static final int MAX_ATTRIBUTE = 99;
    public static final int MAX_UPGRADE_POINTS = 729;
    private static final int LEGACY_MAX_LEVEL = 40;
    private static final int MAX_TRAINING_XP = 250_000_000;

    public enum Attribute {
        STRENGTH("strength", "Сила"),
        PHYSIQUE("physique", "Телосложение"),
        AGILITY("agility", "Ловкость"),
        INTELLIGENCE("intelligence", "Интеллект"),
        MEMORY("memory", "Память"),
        CHARISMA("charisma", "Харизма"),
        ENERGY("energy", "Энергия"),
        ADVENTURE("adventure", "Авантюризм");

        private final String id;
        private final String displayName;

        Attribute(String id, String displayName) {
            this.id = id;
            this.displayName = displayName;
        }

        public String id() { return id; }
        public String displayName() { return displayName; }

        public static Attribute byId(String id) {
            if (id == null) return null;
            for (Attribute attribute : values()) {
                if (attribute.id.equalsIgnoreCase(id)
                    || attribute.name().equalsIgnoreCase(id)) return attribute;
            }
            return null;
        }
    }

    /** Nine named stages align the Divine Path with the eight relic awakenings. */
    public record PathStage(int index, String name, int requiredLevel) {}

    private static final PathStage[] PATH_STAGES = {
        new PathStage(0, "Искра покровителя", 1),
        new PathStage(1, "Первое пробуждение", 5),
        new PathStage(2, "Зов наследия", 57),
        new PathStage(3, "Сердцевина силы", 108),
        new PathStage(4, "Господство дара", 159),
        new PathStage(5, "Аватар божества", 211),
        new PathStage(6, "Вознесённый сосуд", 262),
        new PathStage(7, "Истинное воплощение", 313),
        new PathStage(8, "Божественное совершенство", 364)
    };

    /** Pure level-to-stage mapping; safe for both server logic and the client Atlas. */
    public static int pathStageIndex(int level) {
        int bounded = Math.max(1, Math.min(MAX_LEVEL, level));
        int stage = 0;
        for (int i = 1; i < PATH_STAGES.length; i++) {
            if (bounded < PATH_STAGES[i].requiredLevel()) break;
            stage = i;
        }
        return stage;
    }

    public static PathStage pathStage(int level) {
        return PATH_STAGES[pathStageIndex(level)];
    }

    /** Next named milestone, or zero when the final stage has been reached. */
    public static int nextPathStageLevel(int level) {
        int bounded = Math.max(1, Math.min(MAX_LEVEL, level));
        for (int i = 1; i < PATH_STAGES.length; i++) {
            if (bounded < PATH_STAGES[i].requiredLevel()) return PATH_STAGES[i].requiredLevel();
        }
        return 0;
    }

    public static int patronFocusRank(int pathLevel) {
        return pathStageIndex(pathLevel);
    }

    public static float patronPhysicalDamageMultiplier(DivineCatalog.Focus focus, int pathLevel) {
        int rank = patronFocusRank(pathLevel);
        return switch (focus == null ? DivineCatalog.Focus.BALANCED : focus) {
            case COMBAT -> 1.0F + rank * 0.006F;
            case BALANCED -> 1.0F + rank * 0.003F;
            default -> 1.0F;
        };
    }

    public static float patronSpellDamageMultiplier(DivineCatalog.Focus focus, int pathLevel) {
        int rank = patronFocusRank(pathLevel);
        return switch (focus == null ? DivineCatalog.Focus.BALANCED : focus) {
            case MAGIC -> 1.0F + rank * 0.0075F;
            case BALANCED -> 1.0F + rank * 0.003F;
            default -> 1.0F;
        };
    }

    /** Multiplier applied to incoming damage; focused guardians gain up to 4.5% mitigation. */
    public static float patronDamageTakenMultiplier(DivineCatalog.Focus focus, int pathLevel) {
        int rank = patronFocusRank(pathLevel);
        return switch (focus == null ? DivineCatalog.Focus.BALANCED : focus) {
            case DEFENSE -> 1.0F - rank * 0.0055F;
            case BALANCED -> 1.0F - rank * 0.002F;
            default -> 1.0F;
        };
    }

    public static double patronMovementSpeedBonus(DivineCatalog.Focus focus, int pathLevel) {
        return focus == DivineCatalog.Focus.EXPLORATION
            ? patronFocusRank(pathLevel) * 0.0045D : 0.0D;
    }

    public static float patronPeriodicHealingBonus(DivineCatalog.Focus focus, int pathLevel) {
        return focus == DivineCatalog.Focus.RECOVERY
            ? patronFocusRank(pathLevel) * 0.06F : 0.0F;
    }

    public static float patronAbilityPowerMultiplier(DivineCatalog.Focus focus, int pathLevel) {
        int rank = patronFocusRank(pathLevel);
        return switch (focus == null ? DivineCatalog.Focus.BALANCED : focus) {
            case COMBAT -> 1.0F + rank * 0.006F;
            case MAGIC -> 1.0F + rank * 0.0075F;
            case ELEMENTAL -> 1.0F + rank * 0.009F;
            case BALANCED -> 1.0F + rank * 0.003F;
            default -> 1.0F;
        };
    }

    public static int patronAbilityDurationBonus(DivineCatalog.Focus focus, int pathLevel) {
        int rank = patronFocusRank(pathLevel);
        return switch (focus == null ? DivineCatalog.Focus.BALANCED : focus) {
            case ELEMENTAL -> rank * 15;
            case MAGIC -> rank * 12;
            case RECOVERY -> rank * 8;
            case BALANCED -> rank * 4;
            default -> 0;
        };
    }

    public static double patronAbilityRadiusBonus(DivineCatalog.Focus focus, int pathLevel) {
        int rank = patronFocusRank(pathLevel);
        return switch (focus == null ? DivineCatalog.Focus.BALANCED : focus) {
            case ELEMENTAL -> rank * 0.14D;
            case EXPLORATION -> rank * 0.09D;
            case BALANCED -> rank * 0.05D;
            default -> 0.0D;
        };
    }

    /** Adventure training awakens small vanilla Luck tiers at meaningful stat breakpoints. */
    public static int adventureLuckAmplifier(int adventure) {
        int value = Math.max(0, adventure);
        if (value >= 90) return 2;
        if (value >= 60) return 1;
        if (value >= 25) return 0;
        return -1;
    }

    private DivineProgress() {}

    /** Memory increases earned Divine Path XP from every source (up to +18%). */
    public static int withMemoryTrainingBonus(int amount, int memory) {
        if (amount <= 0) return 0;
        int bonusPercent = Math.min(18, Math.max(0, memory) / 5);
        return (int) (((long) amount * (100 + bonusPercent) + 50L) / 100L);
    }

    /** Strength improves physical damage by up to 11.88% at the attribute cap. */
    public static float strengthDamageMultiplier(int strength) {
        return 1.0F + Math.min(0.1188F, Math.max(0, strength) * 0.0012F);
    }

    /** Agility improves precision and follow-through in Epic Fight by up to 5.94%. */
    public static float agilityDamageMultiplier(int agility) {
        return 1.0F + Math.min(0.0594F, Math.max(0, agility) * 0.0006F);
    }

    /** Physique reduces incoming damage by up to 11.88%, before skill-tree bonuses. */
    public static float physiqueDamageTakenMultiplier(int physique) {
        return 1.0F - Math.min(0.1188F, Math.max(0, physique) * 0.0012F);
    }

    /** Intelligence increases Iron's spell damage by up to 19.8%. */
    public static float intelligenceSpellDamageMultiplier(int intelligence) {
        return 1.0F + Math.min(0.198F, Math.max(0, intelligence) * 0.002F);
    }

    /** Energy reduces Iron's spell mana cost by up to 15%, never making a cast free. */
    public static int applyEnergyManaCostReduction(int manaCost, int energy) {
        if (manaCost <= 0) return Math.max(0, manaCost);
        int reductionPercent = Math.min(15, Math.max(0, energy) / 6);
        long adjusted = ((long) manaCost * (100 - reductionPercent) + 99L) / 100L;
        return Math.max(1, (int) Math.min(Integer.MAX_VALUE, adjusted));
    }

    /** Charisma improves substantial favor rewards, not the tiny favor from routine kills (up to +15%). */
    public static int withCharismaFavorBonus(int amount, int charisma) {
        if (amount <= 0 || amount < 25) return Math.max(0, amount);
        int bonusPercent = Math.min(15, Math.max(0, charisma) / 6);
        return (int) Math.min(Integer.MAX_VALUE,
            ((long) amount * (100 + bonusPercent)) / 100L);
    }

    /** Energy shortens long patron-ability cooldowns, while preserving the 5-second minimum. */
    public static int applyEnergyCooldownReduction(int cooldownTicks, int energy) {
        if (cooldownTicks <= 300) return Math.max(0, cooldownTicks);
        int reductionPercent = Math.min(18, Math.max(0, energy) / 5);
        long reduced = (long) cooldownTicks * (100 - reductionPercent);
        return Math.max(300, (int) ((reduced + 99L) / 100L));
    }

    /** Passive divine reserve trims a further 5% from long cooldowns, never below five seconds. */
    public static int applyCelestialCooldownReduction(int cooldownTicks, boolean unlocked) {
        if (!unlocked || cooldownTicks <= 300) return Math.max(0, cooldownTicks);
        return Math.max(300, (int) (((long) cooldownTicks * 95L + 99L) / 100L));
    }

    /** Passive arcane efficiency discounts Iron's spell mana cost without allowing a free cast. */
    public static int applyArcaneEfficiencyDiscount(int manaCost, boolean unlocked) {
        if (manaCost <= 0) return Math.max(0, manaCost);
        if (!unlocked) return manaCost;
        return Math.max(1, (int) (((long) manaCost * 95L + 99L) / 100L));
    }

    /** Passive divine bounty adds 10% to meaningful favor rewards, not routine one-point gains. */
    public static int withDivineBountyBonus(int amount, boolean unlocked) {
        if (amount <= 0 || amount < 25 || !unlocked) return Math.max(0, amount);
        return (int) Math.min(Integer.MAX_VALUE, ((long) amount * 110L + 99L) / 100L);
    }

    private static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(DATA_KEY, CompoundTag.TAG_COMPOUND)) {
            root.put(DATA_KEY, new CompoundTag());
        }
        return root.getCompound(DATA_KEY);
    }

    /**
     * One-time migration: keep the old patron, favor, points and unlocked-tree
     * data. Existing favor-derived path levels become the starting level;
     * existing points are not erased or re-awarded.
     */
    private static void ensureTrainingData(ServerPlayer player) {
        CompoundTag tag = data(player);
        if (!tag.getBoolean(TRAINING_INITIALIZED_KEY)) {
            int legacyLevel = Math.min(LEGACY_MAX_LEVEL,
                1 + Math.max(0, tag.getInt(FAVOR_KEY)) / 250);
            tag.putInt(LEVEL_KEY, Math.max(1, legacyLevel));
            tag.putInt(LEVEL_XP_KEY, 0);
            tag.putInt(TRAINING_XP_KEY, 0);
            tag.putInt(INVESTED_XP_KEY, 0);
            tag.putInt(SKILL_REFUNDS_KEY, Math.max(0, legacyLevel - 1));
            tag.putInt(PAID_SKILL_REFUNDS_KEY, 0);
            tag.put(ATTRIBUTES_KEY, new CompoundTag());
            tag.putBoolean(TRAINING_INITIALIZED_KEY, true);
        }
        ensurePathXpCurve(player, tag);
    }

    /**
     * Converts existing level progress and saved XP once from the former 100x
     * curve to the balanced 22x curve. The progress bar keeps its relative fill.
     */
    private static void ensurePathXpCurve(ServerPlayer player, CompoundTag tag) {
        if (tag.getInt(PATH_XP_CURVE_VERSION_KEY) >= PATH_XP_CURVE_VERSION) return;

        int level = Math.max(1, Math.min(MAX_LEVEL, tag.getInt(LEVEL_KEY)));
        if (level >= MAX_LEVEL) {
            tag.putInt(LEVEL_XP_KEY, 0);
        } else {
            long oldProgress = Math.max(0, tag.getInt(LEVEL_XP_KEY));
            int oldRequired = legacyPathXpRequiredForLevel(level);
            int newRequired = pathXpRequiredForLevel(level);
            long scaledProgress = oldProgress * newRequired / Math.max(1, oldRequired);
            tag.putInt(LEVEL_XP_KEY, (int) Math.min(newRequired - 1L, scaledProgress));
        }

        tag.putInt(TRAINING_XP_KEY, scaleLegacyPathXp(tag.getInt(TRAINING_XP_KEY)));
        tag.putInt(INVESTED_XP_KEY, scaleLegacyPathXp(tag.getInt(INVESTED_XP_KEY)));
        tag.putInt(PATH_XP_CURVE_VERSION_KEY, PATH_XP_CURVE_VERSION);
    }

    private static int scaleLegacyPathXp(int xp) {
        if (xp <= 0) return 0;
        long converted = ((long) xp * PATH_XP_COEFFICIENT + LEGACY_PATH_XP_COEFFICIENT / 2)
            / LEGACY_PATH_XP_COEFFICIENT;
        return (int) Math.min(MAX_TRAINING_XP, converted);
    }

    private static int legacyPathXpRequiredForLevel(int level) {
        int bounded = Math.max(1, Math.min(MAX_LEVEL, level));
        return (int) Math.ceil(LEGACY_PATH_XP_COEFFICIENT * Math.pow(bounded, 1.5D) + 150.0D);
    }

    /** XP required to reach the next level in the balanced 364-level curve. */
    public static int pathXpRequiredForLevel(int level) {
        int bounded = Math.max(1, Math.min(MAX_LEVEL, level));
        return (int) Math.ceil(PATH_XP_COEFFICIENT * Math.pow(bounded, 1.5D) + 150.0D);
    }

    /** Total lifetime point budget earned by reaching this level (level 1 starts with one). */
    public static int pointsEarnedAtLevel(int level) {
        int bounded = Math.max(1, Math.min(MAX_LEVEL, level));
        return 1 + (int) (((long) (bounded - 1) * (MAX_UPGRADE_POINTS - 1)) / (MAX_LEVEL - 1));
    }

    /**
     * One-time migration for existing saves. Preserve unspent points and account
     * for already unlocked nodes before calculating the remaining level rewards.
     */
    /** Reconstruct points spent on direct attribute training in older saves. */
    private static int pointsSpentOnDirectAttributes(ServerPlayer player) {
        int spent = 0;
        for (Attribute attribute : Attribute.values()) {
            int trained = getTrainedAttributeValue(player, attribute);
            for (int increment = 0; increment < trained; increment++) {
                spent += 1 + increment / 20;
                if (spent >= MAX_UPGRADE_POINTS) return MAX_UPGRADE_POINTS;
            }
        }
        return spent;
    }

    private static void ensurePointEconomy(ServerPlayer player) {
        ensureTrainingData(player);
        CompoundTag tag = data(player);
        if (tag.getBoolean(POINT_ECONOMY_INITIALIZED_KEY)) {
            ensureLegacyTrainingXPApplied(player);
            return;
        }

        int level = Math.max(1, Math.min(MAX_LEVEL, tag.getInt(LEVEL_KEY)));
        int unspent = Math.max(0, Math.min(MAX_UPGRADE_POINTS, tag.getInt(POINTS_KEY)));
        int alreadySpent = DivineSkillTree.spentPoints(player) + pointsSpentOnDirectAttributes(player);
        int legacyEarned = Math.min(MAX_UPGRADE_POINTS, unspent + alreadySpent);
        int levelEntitlement = pointsEarnedAtLevel(level);
        int earned = Math.max(legacyEarned, levelEntitlement);
        int catchUp = Math.max(0, earned - legacyEarned);
        tag.putInt(POINTS_KEY, Math.min(MAX_UPGRADE_POINTS, unspent + catchUp));
        tag.putInt(POINTS_EARNED_KEY, earned);
        tag.putBoolean(POINT_ECONOMY_INITIALIZED_KEY, true);
        ensureLegacyTrainingXPApplied(player);
    }

    /** Apply XP that was already banked by earlier versions to the new automatic level track once. */
    private static void ensureLegacyTrainingXPApplied(ServerPlayer player) {
        CompoundTag tag = data(player);
        if (tag.getBoolean(AUTO_LEVEL_XP_MIGRATED_KEY)) return;
        int legacyBank = Math.max(0, tag.getInt(TRAINING_XP_KEY));
        tag.putBoolean(AUTO_LEVEL_XP_MIGRATED_KEY, true);
        advancePathLevelsFromXP(player, legacyBank);
    }

    private static void advancePathLevelsFromXP(ServerPlayer player, long xp) {
        if (xp <= 0L) return;
        CompoundTag tag = data(player);
        int level = Math.max(1, Math.min(MAX_LEVEL, tag.getInt(LEVEL_KEY)));
        long progress = Math.max(0, tag.getInt(LEVEL_XP_KEY)) + xp;
        while (level < MAX_LEVEL) {
            int required = pathXpRequiredForLevel(level);
            if (progress < required) break;
            progress -= required;
            level++;
            grantPointsForLevel(player, level);
        }
        tag.putInt(LEVEL_KEY, level);
        tag.putInt(LEVEL_XP_KEY, level >= MAX_LEVEL ? 0
            : (int) Math.min(Integer.MAX_VALUE, progress));
    }

    private static void grantPointsForLevel(ServerPlayer player, int newLevel) {
        CompoundTag tag = data(player);
        int target = pointsEarnedAtLevel(newLevel);
        int earned = Math.max(0, tag.getInt(POINTS_EARNED_KEY));
        int award = Math.max(0, target - earned);
        int unspent = Math.max(0, tag.getInt(POINTS_KEY));
        tag.putInt(POINTS_KEY, Math.min(MAX_UPGRADE_POINTS, unspent + award));
        tag.putInt(POINTS_EARNED_KEY, Math.max(earned, target));
        if (newLevel > 1) {
            tag.putInt(SKILL_REFUNDS_KEY, Math.min(1000,
                tag.getInt(SKILL_REFUNDS_KEY) + 1));
        }
    }

    public static String getPatron(ServerPlayer player) {
        return data(player).getString(PATRON_KEY);
    }

    public static boolean hasPatron(ServerPlayer player) {
        String id = getPatron(player);
        return !id.isBlank() && DivineCatalog.byId(id) != null;
    }

    /** The chosen deity's focus is the permanent specialization for this path. */
    public static DivineCatalog.Focus getPatronFocus(ServerPlayer player) {
        if (player == null) return null;
        DivineCatalog.Deity deity = DivineCatalog.byId(getPatron(player));
        return deity == null ? null : deity.focus();
    }

    public static int getPatronFocusRank(ServerPlayer player) {
        return player == null || !hasPatron(player) ? 0 : patronFocusRank(getPathLevel(player));
    }

    /** The first choice is permanent for now; existing patron IDs are preserved. */
    public static boolean choosePatron(ServerPlayer player, String deityId) {
        DivineCatalog.Deity deity = DivineCatalog.byId(deityId);
        String raceId = RaceEvolutionProgress.getRaceId(player);
        if (hasPatron(player) || deity == null || !RaceEvolutionProgress.isKnownRace(raceId)
            || !RacePatronCompatibility.isCompatible(raceId, deity)) return false;
        data(player).putString(PATRON_KEY, deityId);
        ensureTrainingData(player);
        DivineArtifactSystem.updateForProgress(player);
        player.sendSystemMessage(Component.literal("Выбран божественный покровитель: " + deity.name() + "."));
        return true;
    }

    /**
     * Safely replaces a legacy patron only when its legacy race/pantheon pairing
     * is no longer available. All earned XP, levels, attributes, favor and skills stay intact.
     */
    public static boolean replacePatronForOriginsMigration(ServerPlayer player, String deityId) {
        if (!hasPatron(player) || DivineCatalog.byId(deityId) == null) return false;
        CompoundTag tag = data(player);
        String previous = getPatron(player);
        if (previous.equals(deityId)) return true;
        tag.putString("PreviousOriginsPatron", previous);
        tag.putString(PATRON_KEY, deityId);
        DivineArtifactSystem.updateForProgress(player);
        return true;
    }

    public static int getFavor(ServerPlayer player) {
        return Math.max(0, data(player).getInt(FAVOR_KEY));
    }

    /** Favor remains a separate reputation/blessing track; it no longer grants level or skill points. */
    public static void addFavor(ServerPlayer player, int amount) {
        if (amount <= 0 || !hasPatron(player)) return;
        ensureTrainingData(player);
        int adjusted = withCharismaFavorBonus(amount,
            getAttributeValue(player, Attribute.CHARISMA));
        adjusted = withDivineBountyBonus(adjusted,
            DivineSkillTree.hasNode(player, "divine_bounty"));
        CompoundTag tag = data(player);
        long total = (long) getFavor(player) + adjusted;
        tag.putInt(FAVOR_KEY, (int) Math.min(10000L, total));
    }

    /** Lifetime training XP earned; current-level progress is tracked separately. */
    public static int getTrainingXP(ServerPlayer player) {
        ensureTrainingData(player);
        return Math.max(0, data(player).getInt(TRAINING_XP_KEY));
    }

    /** Earned XP advances the Divine Path automatically; each level adds to the 729-point budget. */
    public static void addTrainingXP(ServerPlayer player, int amount) {
        if (amount <= 0 || !hasPatron(player)) return;
        ensurePointEconomy(player);
        int adjusted = withMemoryTrainingBonus(amount,
            getAttributeValue(player, Attribute.MEMORY));
        CompoundTag tag = data(player);
        long totalEarned = (long) tag.getInt(TRAINING_XP_KEY) + adjusted;
        tag.putInt(TRAINING_XP_KEY, (int) Math.min(MAX_TRAINING_XP, totalEarned));

        advancePathLevelsFromXP(player, adjusted);
    }

    public static int getPathLevel(ServerPlayer player) {
        // Ensure level and legacy-XP migration has run before exposing the current level.
        ensurePointEconomy(player);
        return Math.max(1, Math.min(MAX_LEVEL, data(player).getInt(LEVEL_KEY)));
    }

    /** Earned XP progress toward the next level threshold. */
    public static int getPathProgressXP(ServerPlayer player) {
        ensureTrainingData(player);
        return Math.max(0, data(player).getInt(LEVEL_XP_KEY));
    }

    /** Level threshold: ceil(22 * level^1.5 + 150) earned combat/contract XP. */
    public static int getXPForNextPathLevel(ServerPlayer player) {
        int level = getPathLevel(player);
        return level >= MAX_LEVEL ? 0
            : pathXpRequiredForLevel(level);
    }

    /** Kept for older UI callers; these now expose the training bar, not favor. */
    public static int getFavorIntoPathLevel(ServerPlayer player) {
        return getPathProgressXP(player);
    }

    public static int getFavorForNextPathLevel(ServerPlayer player) {
        return getXPForNextPathLevel(player);
    }

    /** Base attribute training stored in the player's persistent data. */
    private static int getTrainedAttributeValue(ServerPlayer player, Attribute attribute) {
        ensureTrainingData(player);
        if (attribute == null) return 0;
        return Math.max(0, Math.min(MAX_ATTRIBUTE,
            data(player).getCompound(ATTRIBUTES_KEY).getInt(attribute.id())));
    }

    /** Effective stat = direct training plus every unlocked +1 attribute node. */
    public static int getAttributeValue(ServerPlayer player, Attribute attribute) {
        if (attribute == null) return 0;
        int trained = getTrainedAttributeValue(player, attribute);
        int treeBonus = DivineSkillTree.attributeBonus(player, attribute);
        return Math.max(0, Math.min(MAX_ATTRIBUTE, trained + treeBonus));
    }

    public static int getAttributeBaseCost(ServerPlayer player, Attribute attribute) {
        if (attribute == null) return 0;
        ensureTrainingData(player);
        DivineCatalog.Deity deity = DivineCatalog.byId(getPatron(player));
        if (deity == null) return 0;

        int base = switch (deity.focus()) {
            case COMBAT -> switch (attribute) {
                case STRENGTH -> 120; case PHYSIQUE -> 150; case AGILITY -> 170;
                case INTELLIGENCE -> 250; case MEMORY -> 230; case CHARISMA -> 220;
                case ENERGY -> 140; case ADVENTURE -> 190;
            };
            case MAGIC -> switch (attribute) {
                case STRENGTH -> 240; case PHYSIQUE -> 220; case AGILITY -> 200;
                case INTELLIGENCE -> 120; case MEMORY -> 130; case CHARISMA -> 160;
                case ENERGY -> 150; case ADVENTURE -> 180;
            };
            case DEFENSE -> switch (attribute) {
                case STRENGTH -> 170; case PHYSIQUE -> 120; case AGILITY -> 210;
                case INTELLIGENCE -> 220; case MEMORY -> 190; case CHARISMA -> 180;
                case ENERGY -> 140; case ADVENTURE -> 200;
            };
            case RECOVERY -> switch (attribute) {
                case STRENGTH -> 200; case PHYSIQUE -> 150; case AGILITY -> 180;
                case INTELLIGENCE -> 170; case MEMORY -> 160; case CHARISMA -> 130;
                case ENERGY -> 150; case ADVENTURE -> 190;
            };
            case EXPLORATION -> switch (attribute) {
                case STRENGTH -> 220; case PHYSIQUE -> 190; case AGILITY -> 120;
                case INTELLIGENCE -> 180; case MEMORY -> 170; case CHARISMA -> 200;
                case ENERGY -> 160; case ADVENTURE -> 130;
            };
            case ELEMENTAL -> switch (attribute) {
                case STRENGTH -> 180; case PHYSIQUE -> 190; case AGILITY -> 180;
                case INTELLIGENCE -> 140; case MEMORY -> 150; case CHARISMA -> 200;
                case ENERGY -> 120; case ADVENTURE -> 170;
            };
            case BALANCED -> 170;
        };

        // Small deterministic deity variation makes each patron's training profile distinct.
        int variation = (Math.floorMod(deity.id().hashCode()
            + attribute.ordinal() * 31, 5) - 2) * 10;
        return Math.max(120, Math.min(280, base + variation));
    }

    /** Direct attribute training shares the 729-point budget with the skill tree. */
    public static int getAttributeTrainingCost(ServerPlayer player, Attribute attribute) {
        if (attribute == null) return 0;
        int trainedPoints = getAttributeValue(player, attribute);
        return 1 + trainedPoints / 20;
    }

    /** Spend upgrade points on one permanent attribute increment. XP is earned separately for levels. */
    public static boolean trainAttribute(ServerPlayer player, Attribute attribute) {
        if (!hasPatron(player) || attribute == null) return false;
        ensurePointEconomy(player);
        if (getAttributeValue(player, attribute) >= MAX_ATTRIBUTE) return false;

        int cost = getAttributeTrainingCost(player, attribute);
        if (!spendPoints(player, cost)) return false;

        CompoundTag tag = data(player);
        CompoundTag attributes = tag.getCompound(ATTRIBUTES_KEY);
        attributes.putInt(attribute.id(), getTrainedAttributeValue(player, attribute) + 1);
        tag.put(ATTRIBUTES_KEY, attributes);
        return true;
    }

    public static int getInvestedTrainingXP(ServerPlayer player) {
        ensureTrainingData(player);
        return Math.max(0, data(player).getInt(INVESTED_XP_KEY));
    }

    /**
     * Full attribute respec. Invested training XP returns to the reserve, while
     * level-derived skill points, tree unlocks and artifact rank are reset too.
     * This keeps the level/reward relationship consistent and prevents repeat
     * level rewards from being farmed through repeated respecs.
     */
    public static boolean refundAttributes(ServerPlayer player) {
        if (!hasPatron(player)) return false;
        ensurePointEconomy(player);
        boolean hasAttributeInvestment = false;
        for (Attribute attribute : Attribute.values()) {
            if (getAttributeValue(player, attribute) > 0) {
                hasAttributeInvestment = true;
                break;
            }
        }
        boolean hasProgress = getPathLevel(player) > 1 || hasAttributeInvestment
            || DivineSkillTree.unlockedCount(player) > 0;
        if (!hasProgress || !CurrencyWallet.spend(player, CurrencyWallet.Coin.GOLD, 500)) {
            return false;
        }

        CompoundTag tag = data(player);
        int returnedXP = Math.max(0, tag.getInt(INVESTED_XP_KEY));
        long bank = (long) Math.max(0, tag.getInt(TRAINING_XP_KEY)) + returnedXP;
        tag.putInt(TRAINING_XP_KEY, (int) Math.min(MAX_TRAINING_XP, bank));
        tag.putInt(INVESTED_XP_KEY, 0);
        tag.putInt(LEVEL_KEY, 1);
        tag.putInt(LEVEL_XP_KEY, 0);
        tag.putInt(POINTS_KEY, 1);
        tag.putInt(POINTS_EARNED_KEY, 1);
        tag.putBoolean(POINT_ECONOMY_INITIALIZED_KEY, true);
        tag.putBoolean(AUTO_LEVEL_XP_MIGRATED_KEY, true);
        tag.putInt(SKILL_REFUNDS_KEY, 0);
        tag.put(ATTRIBUTES_KEY, new CompoundTag());
        DivineSkillTree.resetForAttributeRefund(player);
        DivineArtifactSystem.resetForAttributeRefund(player);
        return true;
    }

    public static int getSkillRefunds(ServerPlayer player) {
        ensureTrainingData(player);
        return Math.max(0, data(player).getInt(SKILL_REFUNDS_KEY));
    }

    public static boolean consumeFreeSkillRefund(ServerPlayer player) {
        ensureTrainingData(player);
        CompoundTag tag = data(player);
        int refunds = tag.getInt(SKILL_REFUNDS_KEY);
        if (refunds <= 0) return false;
        tag.putInt(SKILL_REFUNDS_KEY, refunds - 1);
        return true;
    }

    /** Stepwise whole-coin approximation of Dimraeth's rising paid-refund price. */
    public static long getPaidSkillRefundCost(ServerPlayer player) {
        ensureTrainingData(player);
        int paid = Math.max(0, data(player).getInt(PAID_SKILL_REFUNDS_KEY));
        return paid < 15 ? 1L : 2L;
    }

    /** One free refund per earned level; subsequent refunds consume gold. */
    public static boolean consumeSkillRefund(ServerPlayer player) {
        if (consumeFreeSkillRefund(player)) return true;
        long cost = getPaidSkillRefundCost(player);
        if (!CurrencyWallet.spend(player, CurrencyWallet.Coin.GOLD, cost)) return false;
        CompoundTag tag = data(player);
        tag.putInt(PAID_SKILL_REFUNDS_KEY, Math.min(1000,
            tag.getInt(PAID_SKILL_REFUNDS_KEY) + 1));
        return true;
    }

    /** Grants maximum Divine Path progression for operator testing. */
    public static void setMaxProgress(ServerPlayer player) {
        ensureTrainingData(player);
        CompoundTag tag = data(player);
        tag.putInt(FAVOR_KEY, 10000);
        tag.putInt(LEVEL_KEY, MAX_LEVEL);
        tag.putInt(LEVEL_XP_KEY, 0);
        tag.putInt(TRAINING_XP_KEY, MAX_TRAINING_XP);
        tag.putInt(INVESTED_XP_KEY, 0);
        tag.putInt(POINTS_KEY, MAX_UPGRADE_POINTS);
        tag.putInt(POINTS_EARNED_KEY, MAX_UPGRADE_POINTS);
        tag.putBoolean(POINT_ECONOMY_INITIALIZED_KEY, true);
        tag.putBoolean(AUTO_LEVEL_XP_MIGRATED_KEY, true);
        tag.putInt(SKILL_REFUNDS_KEY, 1000);
        CompoundTag attributes = new CompoundTag();
        for (Attribute attribute : Attribute.values()) attributes.putInt(attribute.id(), MAX_ATTRIBUTE);
        tag.put(ATTRIBUTES_KEY, attributes);
        DivineSkillTree.unlockAllForTesting(player);
        DivineArtifactSystem.updateForProgress(player);
    }

    /** Unspent portion of the universal 729-point upgrade budget. */
    public static int getPoints(ServerPlayer player) {
        ensurePointEconomy(player);
        return Math.max(0, Math.min(MAX_UPGRADE_POINTS, data(player).getInt(POINTS_KEY)));
    }

    public static int getPointsEarned(ServerPlayer player) {
        ensurePointEconomy(player);
        return Math.max(0, Math.min(MAX_UPGRADE_POINTS, data(player).getInt(POINTS_EARNED_KEY)));
    }

    /** Saturating arithmetic shared with tests so extreme rewards cannot wrap negative. */
    static int cappedPointTotal(int current, int amount) {
        long safeCurrent = Math.max(0L, Math.min(MAX_UPGRADE_POINTS, (long) current));
        if (amount <= 0) return (int) safeCurrent;
        return (int) Math.min(MAX_UPGRADE_POINTS, safeCurrent + (long) amount);
    }

    public static void addPoints(ServerPlayer player, int amount) {
        if (amount > 0) {
            ensurePointEconomy(player);
            data(player).putInt(POINTS_KEY, cappedPointTotal(getPoints(player), amount));
        }
    }

    /** Spend universal upgrade points only after the server validates the chosen upgrade. */
    public static boolean spendPoints(ServerPlayer player, int amount) {
        if (amount <= 0) return false;
        ensurePointEconomy(player);
        int available = getPoints(player);
        if (available < amount) return false;
        data(player).putInt(POINTS_KEY, available - amount);
        return true;
    }
}
