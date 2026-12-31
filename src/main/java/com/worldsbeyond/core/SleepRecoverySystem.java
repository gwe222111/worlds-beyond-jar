package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.Map;

/**
 * Optional Sleep Rework bridge for armor/clothing rest quality.
 * Snapshots equipment when the player starts sleeping and only applies recovery
 * after Sleep Rework has actually reset its tiredness.
 */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class SleepRecoverySystem {
    private static final String TAG_WAS_SLEEPING = "WorldsBeyondSleepWasSleeping";
    private static final String TAG_START_TIREDNESS = "WorldsBeyondSleepStartTiredness";
    private static final String TAG_START_ARMOR = "WorldsBeyondSleepStartArmor";
    private static final String TAG_START_CLOTHING = "WorldsBeyondSleepStartClothing";
    private static final String TAG_WAKE_DELAY = "WorldsBeyondSleepWakeDelay";
    private static final String TAG_RESERVE = "WorldsBeyondSleepReserve";
    private static final int WAKE_CONFIRM_TICKS = 2;
    private static final float EPSILON = 0.0001F;

    private SleepRecoverySystem() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
            || !(event.player instanceof ServerPlayer player)
            || !SleepReworkCompat.isAvailable()) {
            return;
        }

        CompoundTag data = player.getPersistentData();
        if (player.isSleeping()) {
            if (!data.getBoolean(TAG_WAS_SLEEPING)) {
                beginSleepSnapshot(player, data);
            }
            return;
        }

        if (data.getBoolean(TAG_WAS_SLEEPING)) {
            data.putBoolean(TAG_WAS_SLEEPING, false);
            data.putInt(TAG_WAKE_DELAY, WAKE_CONFIRM_TICKS);
            return;
        }

        int wakeDelay = data.getInt(TAG_WAKE_DELAY);
        if (wakeDelay > 0) {
            wakeDelay--;
            data.putInt(TAG_WAKE_DELAY, wakeDelay);
            if (wakeDelay == 0) {
                applySuccessfulRest(player, data);
                clearWakeSnapshot(data);
            }
            return;
        }

        if (player.tickCount % 20 == 0) {
            consumeRestReserve(player, data);
        }
    }

    /** A relog must not turn an interrupted sleep into a free recovery. */
    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearWakeSnapshot(player.getPersistentData());
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearWakeSnapshot(player.getPersistentData());
        }
    }

    private static void beginSleepSnapshot(ServerPlayer player, CompoundTag data) {
        Float tiredness = SleepReworkCompat.getTiredness(player);
        if (tiredness == null) return;

        data.putBoolean(TAG_WAS_SLEEPING, true);
        data.putFloat(TAG_START_TIREDNESS, tiredness);
        data.putBoolean(TAG_START_ARMOR, isWearingArmor(player));
        data.putBoolean(TAG_START_CLOTHING, isWearingWeaversParadiseClothing(player));
    }

    private static void applySuccessfulRest(ServerPlayer player, CompoundTag data) {
        float startingTiredness = data.getFloat(TAG_START_TIREDNESS);
        Float currentTiredness = SleepReworkCompat.getTiredness(player);

        // Sleep Rework resets tiredness only after its wake-up handling succeeds.
        // If the player merely left the bed or an incompatible implementation is
        // installed, no recovery or reserve is granted.
        if (currentTiredness == null || currentTiredness >= startingTiredness - EPSILON) return;

        float minimumSleepLevel = SleepReworkCompat.minimumSleepLevel();
        SleepRecoveryRules.Recovery recovery = SleepRecoveryRules.afterSleep(
            startingTiredness,
            data.getBoolean(TAG_START_ARMOR),
            data.getBoolean(TAG_START_CLOTHING),
            minimumSleepLevel
        );

        // Preserve any tiredness Sleep Rework accumulated after its own reset.
        float targetTiredness = recovery.remainingTiredness() + currentTiredness;
        if (!SleepReworkCompat.setTiredness(player, targetTiredness)) return;

        float capacity = SleepRecoveryRules.reserveCapacity(minimumSleepLevel);
        float existingReserve = SleepRecoveryRules.clampReserve(
            data.getFloat(TAG_RESERVE), minimumSleepLevel);
        float reserve = Math.min(capacity, existingReserve + recovery.reserve());
        if (reserve > EPSILON) data.putFloat(TAG_RESERVE, reserve);
        else data.remove(TAG_RESERVE);
    }

    private static void consumeRestReserve(ServerPlayer player, CompoundTag data) {
        float minimumSleepLevel = SleepReworkCompat.minimumSleepLevel();
        float reserve = SleepRecoveryRules.clampReserve(
            data.getFloat(TAG_RESERVE), minimumSleepLevel);
        if (reserve <= EPSILON) {
            data.remove(TAG_RESERVE);
            return;
        }

        Float currentTiredness = SleepReworkCompat.getTiredness(player);
        if (currentTiredness == null) return;

        SleepRecoveryRules.ReserveStep step =
            SleepRecoveryRules.consumeReserve(currentTiredness, reserve);
        if (Math.abs(step.tiredness() - currentTiredness) <= EPSILON
            && Math.abs(step.remainingReserve() - reserve) <= EPSILON) {
            return;
        }
        if (!SleepReworkCompat.setTiredness(player, step.tiredness())) return;

        if (step.remainingReserve() > EPSILON) {
            data.putFloat(TAG_RESERVE, step.remainingReserve());
        } else {
            data.remove(TAG_RESERVE);
        }
    }

    private static boolean isWearingArmor(ServerPlayer player) {
        for (ItemStack armor : player.getArmorSlots()) {
            if (!armor.isEmpty()) return true;
        }
        return false;
    }

    private static boolean isWearingWeaversParadiseClothing(ServerPlayer player) {
        if (!ModList.get().isLoaded("weaversparadise")) return false;
        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        if (curios == null) return false;

        for (Map.Entry<String, ICurioStacksHandler> entry : curios.getCurios().entrySet()) {
            if (!SleepRecoveryRules.isWeaversClothingSlot(entry.getKey())) continue;
            ICurioStacksHandler slots = entry.getValue();
            for (int slot = 0; slot < slots.getSlots(); slot++) {
                ItemStack candidate = slots.getStacks().getStackInSlot(slot);
                if (candidate.isEmpty()) continue;
                ResourceLocation id = ForgeRegistries.ITEMS.getKey(candidate.getItem());
                if (id != null && SleepRecoveryRules.isWeaversClothing(
                    id.getNamespace(), id.getPath())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void clearWakeSnapshot(CompoundTag data) {
        data.remove(TAG_WAS_SLEEPING);
        data.remove(TAG_START_TIREDNESS);
        data.remove(TAG_START_ARMOR);
        data.remove(TAG_START_CLOTHING);
        data.remove(TAG_WAKE_DELAY);
    }
}
