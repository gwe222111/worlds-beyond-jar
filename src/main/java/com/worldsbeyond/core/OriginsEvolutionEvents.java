package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Synchronizes player-level gates and opens the next native Origins evolution layer. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class OriginsEvolutionEvents {
    private OriginsEvolutionEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
            || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        OriginsProgressSync.syncPlayerLevelResource(player);
        int level = player.experienceLevel;
        RaceEvolutionProgress.promptIfReady(player, level);
        DivineEvolutionProgress.promptIfReady(player, level);
    }
}
