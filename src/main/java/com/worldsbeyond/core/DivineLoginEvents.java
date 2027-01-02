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
                // A saved deity is preserved; the native race chooser validates compatibility.
                DivineArtifactSystem.updateForProgress(player);
            }
            String raceId = RaceEvolutionProgress.getRaceId(player);
            if (!RaceEvolutionProgress.isKnownRace(raceId)) {
                // New characters choose their race first; existing legacy patrons restrict the list.
                WorldsBeyondNetwork.openRaceSelection(player);
            } else if (!DivineProgress.hasPatron(player)) {
                // The native deity chooser follows race selection and is filtered by compatibility.
                WorldsBeyondNetwork.openDeitySelection(player);
            }
        }
    }
}
