package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.Locale;
import java.util.Map;

/** Equipment-sensitive sleep recovery and bedroll wear. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class CloakSleepEvents {
    private static final String SESSION = "WorldsBeyondSleepSession";
    private static final String WAKE_READY = "WorldsBeyondSleepWakeReady";
    private static final String START_FATIGUE = "WorldsBeyondSleepStartFatigue";
    private static final String START_TICK = "WorldsBeyondSleepStartTick";
    private static final String START_POS = "WorldsBeyondSleepBedPos";
    private static final String IS_BEDROLL = "WorldsBeyondSleepBedroll";
    private static final String HAS_ARMOR = "WorldsBeyondSleepArmor";
    private static final String HAS_TEXTILE = "WorldsBeyondSleepTextile";
    private static final String HAS_SLEEP_REWORK = "WorldsBeyondSleepRework";
    private static final String RESTED_BUFFER = "WorldsBeyondRestedBuffer";
    private static final String LAST_FATIGUE = "WorldsBeyondRestedBufferLastFatigue";
    private static final long MINIMUM_COMPLETED_SLEEP_TICKS = 100L;
    private static final float FLOAT_EPSILON = 0.0001F;

    private CloakSleepEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void captureSleepStart(PlayerSleepInBedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Sleep Rework and other mods set a non-null status when sleep is refused.
        if (event.getResultStatus() != null) return;
        BlockPos pos = event.getOptionalPos().orElse(player.blockPosition());
        captureSession(player, pos);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void markWakeUp(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        if (data.getBoolean(SESSION)) data.putBoolean(WAKE_READY, true);
    }

    @SubscribeEvent
    public static void tickSleepRecovery(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
            || !(event.player instanceof ServerPlayer player)) return;

        CompoundTag data = player.getPersistentData();
        if (player.isSleeping() && !data.getBoolean(SESSION)) {
            BlockPos pos = player.getSleepingPos().orElse(player.blockPosition());
            captureSession(player, pos);
        }

        if (data.getBoolean(SESSION) && data.getBoolean(WAKE_READY) && !player.isSleeping()) {
            finishSleep(player, data);
        }

        absorbRestedBuffer(player, data);
    }

    private static void captureSession(ServerPlayer player, BlockPos pos) {
        CompoundTag data = player.getPersistentData();
        if (data.getBoolean(SESSION)) return;

        boolean bedroll = player.level().getBlockState(pos)
            .is(WorldsBeyondBlocks.CLOAK_BEDROLL.get());
        boolean sleepRework = SleepReworkCompat.isAvailable();

        data.putBoolean(SESSION, true);
        data.putBoolean(WAKE_READY, false);
        data.putFloat(START_FATIGUE,
            sleepRework ? SleepReworkCompat.getTiredness(player) : 0.0F);
        data.putLong(START_TICK, player.level().getGameTime());
        data.putLong(START_POS, pos.asLong());
        data.putBoolean(IS_BEDROLL, bedroll);
        data.putBoolean(HAS_ARMOR, isWearingArmor(player));
        data.putBoolean(HAS_TEXTILE, isWearingWeaversClothing(player));
        data.putBoolean(HAS_SLEEP_REWORK, sleepRework);
    }

    private static void finishSleep(ServerPlayer player, CompoundTag data) {
        long elapsed = Math.max(0L,
            player.level().getGameTime() - data.getLong(START_TICK));
        boolean completed = elapsed >= MINIMUM_COMPLETED_SLEEP_TICKS;

        if (data.getBoolean(HAS_SLEEP_REWORK) && SleepReworkCompat.isAvailable()) {
            float initialFatigue = data.getFloat(START_FATIGUE);
            if (!completed) {
                // Leaving the bed early must not exploit Sleep Rework's normal reset-to-zero callback.
                SleepReworkCompat.setTiredness(player, initialFatigue);
            } else {
                int recoveryPercent = CloakSleepRecoveryProfile.recoveryPercent(
                    data.getBoolean(IS_BEDROLL),
                    data.getBoolean(HAS_ARMOR),
                    data.getBoolean(HAS_TEXTILE));
                CloakSleepRecoveryProfile.RecoveryResult result =
                    CloakSleepRecoveryProfile.recover(initialFatigue, recoveryPercent);
                SleepReworkCompat.setTiredness(player, result.remainingTiredness());

                float oldBuffer = data.getFloat(RESTED_BUFFER);
                float newBuffer = oldBuffer + result.restedBuffer();
                if (newBuffer > FLOAT_EPSILON) {
                    data.putFloat(RESTED_BUFFER, newBuffer);
                    data.putFloat(LAST_FATIGUE, result.remainingTiredness());
                } else {
                    data.remove(RESTED_BUFFER);
                    data.remove(LAST_FATIGUE);
                }
            }
        }

        if (completed && data.getBoolean(IS_BEDROLL)) {
            damageUsedBedroll(player, BlockPos.of(data.getLong(START_POS)));
        }

        data.remove(SESSION);
        data.remove(WAKE_READY);
        data.remove(START_FATIGUE);
        data.remove(START_TICK);
        data.remove(START_POS);
        data.remove(IS_BEDROLL);
        data.remove(HAS_ARMOR);
        data.remove(HAS_TEXTILE);
        data.remove(HAS_SLEEP_REWORK);
    }

    private static void damageUsedBedroll(ServerPlayer player, BlockPos pos) {
        BlockEntity blockEntity = player.level().getBlockEntity(pos);
        if (!(blockEntity instanceof CloakBedrollBlockEntity bedroll)) return;
        int remaining = bedroll.damageStoredCloak(CloakDurabilityRules.SLEEP_WEAR);
        if (remaining <= 0) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Плащ на подстилке полностью износился. Забери его и почини нитью."));
        } else {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "Отдых завершён. Прочность плаща: " + remaining + "/"
                    + CloakDurabilityRules.MAX_DURABILITY + "."), true);
        }
    }

    private static void absorbRestedBuffer(ServerPlayer player, CompoundTag data) {
        if (!data.contains(RESTED_BUFFER) || !SleepReworkCompat.isAvailable()) return;
        float buffer = Math.max(0.0F, data.getFloat(RESTED_BUFFER));
        if (buffer <= FLOAT_EPSILON) {
            data.remove(RESTED_BUFFER);
            data.remove(LAST_FATIGUE);
            return;
        }

        float current = SleepReworkCompat.getTiredness(player);
        float previous = data.contains(LAST_FATIGUE) ? data.getFloat(LAST_FATIGUE) : current;
        if (current > previous + FLOAT_EPSILON) {
            float increase = current - previous;
            float absorbed = Math.min(buffer, increase);
            float adjusted = Math.max(0.0F, current - absorbed);
            if (absorbed > FLOAT_EPSILON) SleepReworkCompat.setTiredness(player, adjusted);
            buffer -= absorbed;
            if (buffer <= FLOAT_EPSILON) {
                data.remove(RESTED_BUFFER);
                data.remove(LAST_FATIGUE);
            } else {
                data.putFloat(RESTED_BUFFER, buffer);
                data.putFloat(LAST_FATIGUE, adjusted);
            }
        } else {
            data.putFloat(LAST_FATIGUE, current);
        }
    }

    private static boolean isWearingArmor(ServerPlayer player) {
        for (ItemStack stack : player.getArmorSlots()) {
            if (!stack.isEmpty()) return true;
        }
        return false;
    }

    private static boolean isWearingWeaversClothing(ServerPlayer player) {
        for (ItemStack stack : player.getArmorSlots()) {
            if (isWeaversClothing(stack)) return true;
        }

        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        if (curios == null) return false;
        for (Map.Entry<String, ICurioStacksHandler> entry : curios.getCurios().entrySet()) {
            ICurioStacksHandler handler = entry.getValue();
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                if (isWeaversClothing(handler.getStacks().getStackInSlot(slot))) return true;
            }
        }
        return false;
    }

    private static boolean isWeaversClothing(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !id.getNamespace().equals("weaversparadise")) return false;
        String path = id.getPath().toLowerCase(Locale.ROOT);
        String[] clothingTokens = {
            "shirt", "crop_top", "top", "poncho", "sweater", "hoodie", "overall",
            "vest", "ushanka", "pompon_hat", "cap", "thigh", "hand_warmer",
            "pants", "shorts", "skirt", "cape", "cosmetic_armor"
        };
        for (String token : clothingTokens) {
            if (path.contains(token)) return true;
        }
        return false;
    }
}
