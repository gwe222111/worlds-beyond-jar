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
                // Restore legacy patron data without requiring an active race selection.
                OriginsProgressSync.restoreLegacyPatronOrigin(player);
                DivineArtifactSystem.updateForProgress(player);
            } else {
                // New players can choose a patron immediately; no race selection is required.
                OriginsProgressSync.openPatronSelection(player);
            }
        }
    }
}
