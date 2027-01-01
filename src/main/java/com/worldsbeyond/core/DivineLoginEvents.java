package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID)
public final class DivineLoginEvents {
    private DivineLoginEvents() {}

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (DivineProgress.hasPatron(player)) {
                // A legacy deity is restored by the selected race's Origins callback.
                DivineArtifactSystem.updateForProgress(player);
            }
            String raceId=player.getPersistentData().getCompound("WorldsBeyondRaceEvolution")
                .getString("RaceId");
            if(RaceEvolutionProgress.isKnownRace(raceId)
                && (!DivineProgress.hasPatron(player)
                    || OriginsProgressSync.isPatronMigrationRequired(player))) {
                // Resume the initial/legacy patron-selection step after a relog.
                OriginsProgressSync.openPatronSelection(player);
            }
        }
    }
}
