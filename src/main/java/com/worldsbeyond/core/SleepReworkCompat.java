package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

/** Optional, reflection-only bridge to Sleep Rework so the mod stays optional. */
public final class SleepReworkCompat {
    private static final String HANDLER_CLASS =
        "party.lemons.sleeprework.handler.ServerHandler";

    private static volatile boolean checked;
    private static volatile Method getTiredness;
    private static volatile Method setTiredness;
    private static volatile boolean available;

    private SleepReworkCompat() {}

    public static boolean isAvailable() {
        if (!ModList.get().isLoaded("sleeprework")) return false;
        resolveMethods();
        return available;
    }

    public static float getTiredness(ServerPlayer player) {
        if (!isAvailable()) return 0.0F;
        try {
            Object value = getTiredness.invoke(null, player);
            return value instanceof Number number ? Math.max(0.0F, number.floatValue()) : 0.0F;
        } catch (ReflectiveOperationException | LinkageError exception) {
            WorldsBeyond.LOGGER.warn("Could not read Sleep Rework tiredness; its integration is disabled.", exception);
            available = false;
            return 0.0F;
        }
    }

    public static void setTiredness(ServerPlayer player, float value) {
        if (!isAvailable()) return;
        try {
            setTiredness.invoke(null, player, Math.max(0.0F, value));
        } catch (ReflectiveOperationException | LinkageError exception) {
            WorldsBeyond.LOGGER.warn("Could not update Sleep Rework tiredness; its integration is disabled.", exception);
            available = false;
        }
    }

    private static synchronized void resolveMethods() {
        if (checked) return;
        checked = true;
        try {
            Class<?> handler = Class.forName(HANDLER_CLASS, true,
                SleepReworkCompat.class.getClassLoader());
            getTiredness = handler.getMethod("getPlayerTiredness", ServerPlayer.class);
            setTiredness = handler.getMethod("setPlayerTiredness", ServerPlayer.class, float.class);
            available = true;
        } catch (ReflectiveOperationException | LinkageError exception) {
            WorldsBeyond.LOGGER.warn(
                "Sleep Rework is installed but its public tiredness bridge could not be found. "
                    + "Fatigue recovery integration is disabled.", exception);
            available = false;
        }
    }
}
