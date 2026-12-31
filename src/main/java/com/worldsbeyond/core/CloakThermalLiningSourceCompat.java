package com.worldsbeyond.core;

import com.momosoftworks.coldsweat.api.temperature.modifier.FrigidnessTempModifier;
import com.momosoftworks.coldsweat.api.temperature.modifier.TempModifier;
import com.momosoftworks.coldsweat.api.temperature.modifier.ThermalSourceTempModifier;
import com.momosoftworks.coldsweat.api.temperature.modifier.WarmthTempModifier;
import com.momosoftworks.coldsweat.api.util.Temperature;
import com.momosoftworks.coldsweat.api.util.placement.Placement;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Applies Cold Sweat's built-in warming/cooling thermal sources while the active cloak is worn. */
public final class CloakThermalLiningSourceCompat {
    private static final String OWNER_KEY = "WorldsBeyondCloakThermalLining";
    private static final String MODE_KEY = "WorldsBeyondThermalLiningMode";
    private static final String KIND_KEY = "WorldsBeyondThermalLiningKind";

    private CloakThermalLiningSourceCompat() {}

    public static void refresh(Player player, ItemStack activeCloak) {
        if (player == null || player.level().isClientSide()) return;
        CloakThermalLiningItem.Mode mode = CloakThermalLiningData.mode(activeCloak);
        boolean needsWarmth = mode == CloakThermalLiningItem.Mode.WARMING
            || mode == CloakThermalLiningItem.Mode.COMBINED;
        boolean needsCooling = mode == CloakThermalLiningItem.Mode.COOLING
            || mode == CloakThermalLiningItem.Mode.COMBINED;

        List<TempModifier> current = Temperature.getModifiers(player, Temperature.Trait.WORLD);
        List<TempModifier> ours = current.stream().filter(CloakThermalLiningSourceCompat::isOwned).toList();
        if (isAlreadyCorrect(ours, mode, needsWarmth, needsCooling)) return;

        // Remove only modifiers carrying our private marker; potion effects and other mods remain untouched.
        Temperature.removeModifiers(player, Temperature.Trait.WORLD,
            CloakThermalLiningSourceCompat::isOwned);

        if (mode == null) return;
        if (needsWarmth) addSource(player, new WarmthTempModifier(1), mode, "warming");
        if (needsCooling) addSource(player, new FrigidnessTempModifier(1), mode, "cooling");
    }

    private static boolean isAlreadyCorrect(List<TempModifier> ours,
                                            CloakThermalLiningItem.Mode mode,
                                            boolean needsWarmth, boolean needsCooling) {
        int expected = (needsWarmth ? 1 : 0) + (needsCooling ? 1 : 0);
        if (ours.size() != expected) return false;
        if (expected == 0) return true;
        boolean warmth = !needsWarmth;
        boolean cooling = !needsCooling;
        for (TempModifier modifier : ours) {
            CompoundTag data = modifier.getNBT();
            if (mode == null || !mode.id().equals(data.getString(MODE_KEY))) return false;
            String kind = data.getString(KIND_KEY);
            if ("warming".equals(kind) && modifier instanceof WarmthTempModifier) warmth = true;
            else if ("cooling".equals(kind) && modifier instanceof FrigidnessTempModifier) cooling = true;
            else return false;
        }
        return warmth && cooling;
    }

    private static boolean isOwned(TempModifier modifier) {
        return modifier.getNBT().getBoolean(OWNER_KEY);
    }

    private static void addSource(Player player, ThermalSourceTempModifier modifier,
                                  CloakThermalLiningItem.Mode mode, String kind) {
        CompoundTag data = modifier.getNBT();
        data.putBoolean(OWNER_KEY, true);
        data.putString(MODE_KEY, mode.id());
        data.putString(KIND_KEY, kind);
        modifier.markDirty();
        Temperature.addModifier(player, modifier, Temperature.Trait.WORLD, Placement.LAST);
    }
}
