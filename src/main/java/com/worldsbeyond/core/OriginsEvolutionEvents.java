package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Synchronizes floor gates and opens the next native Origins evolution layer. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class OriginsEvolutionEvents {
    private OriginsEvolutionEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
            || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!player.level().dimension().location().getNamespace().equals(WorldsBeyond.MOD_ID)) return;
        String path = player.level().dimension().location().getPath();
        if (!path.startsWith("floor_")) return;
        final int floor;
        try {
            floor = Integer.parseInt(path.substring("floor_".length()));
        } catch (NumberFormatException ignored) {
            return;
        }
        if (floor < 1 || floor > 100) return;
        OriginsProgressSync.syncFloorResource(player, floor);
        RaceEvolutionProgress.promptIfReady(player, floor);
        DivineEvolutionProgress.promptIfReady(player, floor);
    }
}
