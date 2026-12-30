package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** Optional reflection-only bridge to Eternal Tales 1.7.x. It reads, but never changes, ET capability data. */
public final class EternalTalesIntegration {
    private static final String MOD_ID = "eternal_tales";
    private static final String VARIABLES_CLASS = "net.eternal_tales.network.EternalTalesModVariables";
    private static final String DATA_KEY = "WorldsBeyondEternalTales";
    private static final String MASTERY_KEY = "ImportedMastery";
    private static final String PLAYER_LEVEL_KEY = "ImportedPlayerLevel";
    private static final String FRACTIONAL_XP_KEY = "FractionalDivineXp";

    private static final List<DisciplineDefinition> DEFINITIONS = List.of(
        new DisciplineDefinition("digging", "РАСКОПКИ", "skill_digging_level", "skill_digging_points", "skill_digging_points_need", 0.1D),
        new DisciplineDefinition("fishing", "РЫБАЛКА", "skill_fishing_level", "skill_fishing_points", "skill_fishing_points_need", 0.0D),
        new DisciplineDefinition("growing", "ЗЕМЛЕДЕЛИЕ", "skill_growing_level", "skill_growing_points", "skill_growing_points_need", 0.0D),
        new DisciplineDefinition("sorcery", "ЧАРОДЕЙСТВО", "skill_sorcery_level", "skill_sorcery_points", "skill_sorcery_points_need", 0.0D),
        new DisciplineDefinition("fear", "СТРАХ", "skill_fear_level", "skill_fear_points", "skill_fear_points_need", 0.0D),
        new DisciplineDefinition("speech", "РЕЧЬ", "skill_speech_level", "skill_speech_points", "skill_speech_points_need", 0.0D),
        new DisciplineDefinition("catching", "ЛОВЛЯ", "skill_catching_level", "skill_catching_points", "skill_catching_points_need", 0.0D),
        new DisciplineDefinition("slaying", "УБИЙСТВО", "skill_slaying_level", "skill_slaying_points", "skill_slaying_points_need", 0.0D),
        // The source JAR spells this field "poins".
        new DisciplineDefinition("archaeology", "АРХЕОЛОГИЯ", "skill_archaeology_level", "skill_archaeology_points", "skill_archaeology_poins_need", 0.0D),
        new DisciplineDefinition("archery", "СТРЕЛЬБА", "skill_archery_level", "skill_archery_points", "skill_archery_points_need", 0.0D)
    );

    private EternalTalesIntegration() {}

    private record DisciplineDefinition(String id, String name, String levelField,
                                         String pointsField, String pointsNeedField,
                                         double baselineLevel) {}

    public record DisciplineSnapshot(String id, String name, double level,
                                     double points, double pointsNeeded) {}

    public record Snapshot(boolean installed, boolean capabilityAvailable,
                           double playerLevel, double levelPoints, double levelPointsNeeded,
                           double skillPoints, List<DisciplineSnapshot> disciplines) {
        public Snapshot {
            disciplines = disciplines == null ? List.of() : List.copyOf(disciplines);
        }
        public static Snapshot unavailable() {
            return new Snapshot(false, false, 0, 0, 0, 0, List.of());
        }
        public static Snapshot waitingForCapability() {
            return new Snapshot(true, false, 0, 0, 0, 0, List.of());
        }
    }

    /**
     * One earned ET overall level equals one Divine Path level's XP. In addition,
     * ten new discipline ranks together equal one Divine Path level's XP.
     * Fractional progress is retained. High-water marks prevent ET level/skill
     * resets from replaying old progression into the Divine Path.
     */
    public static int synchronize(ServerPlayer player) {
        if (player == null || !ModList.get().isLoaded(MOD_ID) || !DivineProgress.hasPatron(player)) return 0;
        Snapshot snapshot = readSnapshot(player);
        if (!snapshot.capabilityAvailable() || snapshot.disciplines().isEmpty()) return 0;

        CompoundTag root = player.getPersistentData();
        if (!root.contains(DATA_KEY, CompoundTag.TAG_COMPOUND)) root.put(DATA_KEY, new CompoundTag());
        CompoundTag state = root.getCompound(DATA_KEY);
        CompoundTag imported = state.getCompound(MASTERY_KEY);
        double disciplineDelta = 0.0D;

        for (DisciplineSnapshot discipline : snapshot.disciplines()) {
            double current = cumulativeMastery(discipline);
            double previous = imported.contains(discipline.id())
                ? finiteNonNegative(imported.getDouble(discipline.id())) : 0.0D;
            if (current > previous) disciplineDelta += current - previous;
            imported.putDouble(discipline.id(), Math.max(previous, current));
        }
        state.put(MASTERY_KEY, imported);

        double currentPlayerLevel = finiteNonNegative(snapshot.playerLevel());
        double previousPlayerLevel = state.contains(PLAYER_LEVEL_KEY)
            ? finiteNonNegative(state.getDouble(PLAYER_LEVEL_KEY)) : 0.0D;
        double playerLevelDelta = Math.max(0.0D, currentPlayerLevel - previousPlayerLevel);
        state.putDouble(PLAYER_LEVEL_KEY, Math.max(previousPlayerLevel, currentPlayerLevel));

        if (disciplineDelta <= 0.0D && playerLevelDelta <= 0.0D) {
            root.put(DATA_KEY, state);
            return 0;
        }

        int threshold = Math.max(1, DivineProgress.getXPForNextPathLevel(player));
        double equivalentPathLevels = playerLevelDelta + disciplineDelta / 10.0D;
        double total = finiteNonNegative(state.getDouble(FRACTIONAL_XP_KEY))
            + equivalentPathLevels * threshold;
        int award = (int) Math.min(250_000_000.0D, Math.floor(total));
        state.putDouble(FRACTIONAL_XP_KEY, Math.max(0.0D, total - award));
        root.put(DATA_KEY, state);
        if (award > 0) DivineProgress.addTrainingXP(player, award);
        return award;
    }

    private static double cumulativeMastery(DisciplineSnapshot discipline) {
        DisciplineDefinition definition = definition(discipline.id());
        double baseline = definition == null ? 0.0D : definition.baselineLevel();
        double rank = Math.max(0.0D, finiteNonNegative(discipline.level()) - baseline);
        double bar = discipline.pointsNeeded() <= 0.0D ? 0.0D
            : Math.min(1.0D, finiteNonNegative(discipline.points()) / discipline.pointsNeeded());
        return rank + bar;
    }

    private static DisciplineDefinition definition(String id) {
        for (DisciplineDefinition item : DEFINITIONS) if (item.id().equals(id)) return item;
        return null;
    }

    /** Accesses ET's registered player capability without a compile-time ET dependency. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Snapshot readSnapshot(ServerPlayer player) {
        if (player == null || !ModList.get().isLoaded(MOD_ID)) return Snapshot.unavailable();
        try {
            Class<?> owner = Class.forName(VARIABLES_CLASS, false, EternalTalesIntegration.class.getClassLoader());
            Field capabilityField = owner.getField("PLAYER_VARIABLES_CAPABILITY");
            Capability capability = (Capability) capabilityField.get(null);
            LazyOptional<?> optional = player.getCapability(capability, null);
            Object variables = optional.orElse(null);
            if (variables == null) return Snapshot.waitingForCapability();

            double playerLevel = readNumber(variables, "player_level");
            double levelPoints = readNumber(variables, "level_points");
            double levelPointsNeeded = readNumber(variables, "level_points_need");
            double skillPoints = readNumber(variables, "level_skill_points");
            List<DisciplineSnapshot> disciplines = new ArrayList<>(DEFINITIONS.size());
            for (DisciplineDefinition definition : DEFINITIONS) {
                disciplines.add(new DisciplineSnapshot(definition.id(), definition.name(),
                    finiteNonNegative(readNumber(variables, definition.levelField())),
                    finiteNonNegative(readNumber(variables, definition.pointsField())),
                    finiteNonNegative(readNumber(variables, definition.pointsNeedField()))));
            }
            return new Snapshot(true, true, finiteNonNegative(playerLevel),
                finiteNonNegative(levelPoints), finiteNonNegative(levelPointsNeeded),
                finiteNonNegative(skillPoints), disciplines);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            return Snapshot.waitingForCapability();
        }
    }

    private static double readNumber(Object instance, String fieldName) throws ReflectiveOperationException {
        Object value = instance.getClass().getField(fieldName).get(instance);
        return value instanceof Number number ? number.doubleValue() : 0.0D;
    }

    private static double finiteNonNegative(double value) {
        if (!Double.isFinite(value) || value < 0.0D) return 0.0D;
        return Math.min(value, 1_000_000_000.0D);
    }
}
