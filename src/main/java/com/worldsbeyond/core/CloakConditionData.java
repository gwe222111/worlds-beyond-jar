package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/** Persistent weathering, maintenance and travel properties for Capes & Cloaks items. */
public final class CloakConditionData {
    public static final String NBT_KEY = "WorldsBeyondCloakCondition";
    private static final int MAX_LEVEL = 3;

    private CloakConditionData() {}

    public static State read(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return State.DEFAULT;
        CompoundTag root = stack.getTag();
        if (!root.contains(NBT_KEY, Tag.TAG_COMPOUND)) return State.DEFAULT;
        CompoundTag data = root.getCompound(NBT_KEY);
        return new State(data.getInt("Wear"), data.getInt("Wetness"), data.getInt("Dirt"),
            data.getInt("Reinforcement"), data.getInt("Waterproofing"),
            data.getBoolean("HoodRaised"));
    }

    public static void write(ItemStack stack, State state) {
        if (stack == null || stack.isEmpty() || state == null) return;
        CompoundTag data = new CompoundTag();
        data.putInt("SchemaVersion", 1);
        data.putInt("Wear", state.wear());
        data.putInt("Wetness", state.wetness());
        data.putInt("Dirt", state.dirt());
        data.putInt("Reinforcement", state.reinforcement());
        data.putInt("Waterproofing", state.waterproofing());
        data.putBoolean("HoodRaised", state.hoodRaised());
        stack.getOrCreateTag().put(NBT_KEY, data);
    }

    public static void addWear(ItemStack stack, int amount) {
        State state = read(stack);
        write(stack, state.withWear(state.wear() + Math.max(0, amount)));
    }

    public static void addDirt(ItemStack stack, int amount) {
        State state = read(stack);
        write(stack, state.withDirt(state.dirt() + Math.max(0, amount)));
    }

    public static void addWetness(ItemStack stack, int amount) {
        State state = read(stack);
        write(stack, state.withWetness(state.wetness() + Math.max(0, amount)));
    }

    public static void dry(ItemStack stack, int amount) {
        State state = read(stack);
        write(stack, state.withWetness(state.wetness() - Math.max(0, amount)));
    }

    /** Apply one maintenance item to the equipped cloak. Returns false when already at its limit. */
    public static boolean applyCare(ItemStack stack, CloakCareItem.Mode mode) {
        if (stack == null || stack.isEmpty() || mode == null) return false;
        State state = read(stack);
        State updated;
        switch (mode) {
            case REPAIR -> {
                if (state.wear() == 0) return false;
                updated = state.withWear(repairWear(state.wear(), 35));
            }
            case WATERPROOF -> {
                if (state.waterproofing() >= MAX_LEVEL) return false;
                updated = state.withWaterproofing(state.waterproofing() + 1);
            }
            case REINFORCE -> {
                if (state.reinforcement() >= MAX_LEVEL) return false;
                updated = state.withReinforcement(state.reinforcement() + 1);
            }
            case WASH -> {
                if (state.dirt() == 0 && state.wetness() == 0) return false;
                updated = state.withDirt(0).withWetness(Math.max(0, state.wetness() - 35));
            }
            case HOOD_TOGGLE -> updated = state.withHoodRaised(!state.hoodRaised());
            default -> { return false; }
        }
        write(stack, updated);
        return true;
    }

    public static int repairWear(int currentWear, int repairPoints) {
        return clamp(currentWear, 0, 100) - Math.min(clamp(currentWear, 0, 100), Math.max(0, repairPoints));
    }

    public static int nextUpgradeLevel(int current, int maximum) {
        return Math.min(Math.max(0, maximum), Math.max(0, current) + 1);
    }

    /** Higher textile ratings accumulate less grime during the same travel interval. */
    public static int dirtGainForResistance(int resistance) {
        int bounded = clamp(resistance, 0, 100);
        return bounded >= 75 ? 1 : bounded >= 45 ? 2 : 3;
    }

    /** Quiet fabric reduces hostile acquisition range only while the wearer is sneaking. */
    public static double detectionRangeMultiplier(int silence) {
        return 1.0D - clamp(silence, 0, 100) * 0.0025D;
    }

    /**
     * Advances moisture, dirt and travel wear once per second while a functional cloak is worn.
     * Cosmetic wardrobe copies are filtered by the caller and never enter this method.
     */
    public static void tick(ItemStack stack, String registryPath, boolean raining,
                            boolean submerged, boolean nearFire, boolean moving) {
        if (stack == null || stack.isEmpty()) return;
        State state = read(stack);
        if (!moving && !raining && !submerged && state.wetness() == 0) return;
        WeatherStats stats = weatherStats(registryPath, state);
        int wetness = state.wetness();
        if (submerged) {
            wetness += Math.max(1, 4 - state.waterproofing());
        } else if (raining) {
            wetness += stats.moistureResistance() >= 98 ? 0
                : Math.max(1, (100 - stats.moistureResistance()) / 30);
        } else {
            wetness -= nearFire ? 6 : Math.max(1, stats.breathability() / 40);
        }

        CompoundTag data = stack.getOrCreateTag().getCompound(NBT_KEY);
        int dirtTicks = data.getInt("DirtTravelTicks");
        int wearTicks = data.getInt("WearTravelTicks");
        int dirt = state.dirt();
        int wear = state.wear();
        if (moving) {
            dirtTicks += 20;
            wearTicks += 20;
            if (dirtTicks >= 2400) {
                dirt = Math.min(100, dirt + dirtGainForResistance(stats.dirtResistance()));
                dirtTicks %= 2400;
            }
            if (wearTicks >= 12000) {
                wear = Math.min(100, wear + 1);
                wearTicks %= 12000;
            }
        }
        write(stack, new State(wear, wetness, dirt, state.reinforcement(),
            state.waterproofing(), state.hoodRaised()));
        CompoundTag updated = stack.getOrCreateTag().getCompound(NBT_KEY);
        updated.putInt("DirtTravelTicks", dirtTicks);
        updated.putInt("WearTravelTicks", wearTicks);
    }

    public static CloakThermalProfile.Resistance applyThermal(
        CloakThermalProfile.Resistance base, ItemStack stack, String registryPath) {
        if (base == null || stack == null || stack.isEmpty()) return base;
        State state = read(stack);
        WeatherStats stats = weatherStats(registryPath, state);
        double condition = 1.0D - state.wear() * 0.0025D;
        double dampPenalty = (state.wetness() / 100.0D)
            * (0.12D * (100.0D - stats.moistureResistance()) / 100.0D);
        double windBonus = stats.windProtection() * 0.00025D
            + state.reinforcement() * 0.004D;
        double cold = base.cold() * condition + windBonus - dampPenalty;
        double heat = base.heat() * condition
            + stats.breathability() * 0.00015D + state.wetness() * 0.00025D;
        return new CloakThermalProfile.Resistance(cold, heat);
    }

    public static CloakCombatProfile.Stats applyCombat(
        CloakCombatProfile.Stats base, ItemStack stack) {
        if (base == null || stack == null || stack.isEmpty()) return base;
        double condition = 1.0D - read(stack).wear() * 0.0035D;
        return new CloakCombatProfile.Stats(base.attackDamage() * condition,
            base.armor() * condition, base.armorToughness() * condition);
    }

    public static WeatherStats weatherStats(String registryPath, State state) {
        String id = registryPath == null ? "" : registryPath.toLowerCase(Locale.ROOT);
        int wind = 48, moisture = 38, breathability = 62, dirt = 45, silence = 35;
        if (containsAny(id, "desert", "mirage", "sand")) {
            wind = 65; moisture = 20; breathability = 85; dirt = 80; silence = 40;
        } else if (containsAny(id, "wool", "winter", "fur", "frost", "shellguard")) {
            wind = 88; moisture = 60; breathability = 28; dirt = 58; silence = 25;
        } else if (containsAny(id, "silk", "elven", "wizard")) {
            wind = 32; moisture = 40; breathability = 90; dirt = 35; silence = 75;
        } else if (containsAny(id, "shadow", "raven", "dread", "leather", "ronin", "viper")) {
            wind = 70; moisture = 66; breathability = 45; dirt = 68; silence = 82;
        }
        State safe = state == null ? State.DEFAULT : state;
        wind = clamp(wind + safe.reinforcement() * 3 + (safe.hoodRaised() ? 8 : 0), 0, 100);
        moisture = clamp(moisture + safe.waterproofing() * 18 + (safe.hoodRaised() ? 8 : 0), 0, 100);
        dirt = clamp(dirt + safe.reinforcement() * 3, 0, 100);
        return new WeatherStats(wind, moisture, breathability, dirt, silence);
    }

    private static boolean containsAny(String value, String... tokens) {
        for (String token : tokens) if (value.contains(token)) return true;
        return false;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public record State(int wear, int wetness, int dirt, int reinforcement,
                        int waterproofing, boolean hoodRaised) {
        public static final State DEFAULT = new State(0, 0, 0, 0, 0, false);
        public State {
            wear = clamp(wear, 0, 100);
            wetness = clamp(wetness, 0, 100);
            dirt = clamp(dirt, 0, 100);
            reinforcement = clamp(reinforcement, 0, MAX_LEVEL);
            waterproofing = clamp(waterproofing, 0, MAX_LEVEL);
        }
        public State withWear(int value) { return new State(value, wetness, dirt, reinforcement, waterproofing, hoodRaised); }
        public State withWetness(int value) { return new State(wear, value, dirt, reinforcement, waterproofing, hoodRaised); }
        public State withDirt(int value) { return new State(wear, wetness, value, reinforcement, waterproofing, hoodRaised); }
        public State withReinforcement(int value) { return new State(wear, wetness, dirt, value, waterproofing, hoodRaised); }
        public State withWaterproofing(int value) { return new State(wear, wetness, dirt, reinforcement, value, hoodRaised); }
        public State withHoodRaised(boolean value) { return new State(wear, wetness, dirt, reinforcement, waterproofing, value); }
        public int conditionPercent() { return 100 - wear; }
    }

    public record WeatherStats(int windProtection, int moistureResistance,
                               int breathability, int dirtResistance, int silence) {}
}
