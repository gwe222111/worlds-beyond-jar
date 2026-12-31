package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Reflection-only bridge to Sleep Rework. This keeps it an optional mod and
 * avoids linking its classes when it is not installed.
 */
public final class SleepReworkCompat {
    private static final String MOD_ID = "sleeprework";
    private static final String HANDLER_CLASS =
        "party.lemons.sleeprework.handler.ServerHandler";
    private static final String MAIN_CLASS =
        "party.lemons.sleeprework.SleepRework";

    private static volatile boolean resolved;
    private static volatile boolean available;
    private static Method getTirednessMethod;
    private static Method setTirednessMethod;
    private static Field configField;

    private SleepReworkCompat() {}

    public static boolean isAvailable() {
        resolve();
        return available;
    }

    public static Float getTiredness(ServerPlayer player) {
        if (player == null || !isAvailable()) return null;
        try {
            Object value = getTirednessMethod.invoke(null, player);
            return value instanceof Number number && Float.isFinite(number.floatValue())
                ? Math.max(0.0F, number.floatValue()) : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            return null;
        }
    }

    public static boolean setTiredness(ServerPlayer player, float value) {
        if (player == null || !Float.isFinite(value) || !isAvailable()) return false;
        try {
            setTirednessMethod.invoke(null, player, Math.max(0.0F, value));
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            return false;
        }
    }

    /** Reads the current config threshold; defaults to Sleep Rework's 1.0 value. */
    public static float minimumSleepLevel() {
        if (!isAvailable() || configField == null) {
            return SleepRecoveryRules.DEFAULT_SLEEP_THRESHOLD;
        }
        try {
            Object config = configField.get(null);
            if (config == null) return SleepRecoveryRules.DEFAULT_SLEEP_THRESHOLD;
            Object playerConfig = config.getClass().getMethod("playerConfig").invoke(config);
            if (playerConfig == null) return SleepRecoveryRules.DEFAULT_SLEEP_THRESHOLD;
            Object value = playerConfig.getClass().getMethod("minSleepLevel").invoke(playerConfig);
            if (value instanceof Number number && Float.isFinite(number.floatValue())
                && number.floatValue() > 0.0F) {
                return number.floatValue();
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // A custom or incompatible Sleep Rework build falls back to its documented default.
        }
        return SleepRecoveryRules.DEFAULT_SLEEP_THRESHOLD;
    }

    private static void resolve() {
        if (resolved) return;
        synchronized (SleepReworkCompat.class) {
            if (resolved) return;
            if (!ModList.get().isLoaded(MOD_ID)) {
                available = false;
                resolved = true;
                return;
            }
            try {
                ClassLoader loader = SleepReworkCompat.class.getClassLoader();
                Class<?> handler = Class.forName(HANDLER_CLASS, false, loader);
                Class<?> main = Class.forName(MAIN_CLASS, false, loader);
                getTirednessMethod = handler.getMethod("getPlayerTiredness", ServerPlayer.class);
                setTirednessMethod = handler.getMethod("setPlayerTiredness",
                    ServerPlayer.class, float.class);
                configField = main.getField("CONFIG");
                available = true;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
                available = false;
            } finally {
                resolved = true;
            }
        }
    }
}
