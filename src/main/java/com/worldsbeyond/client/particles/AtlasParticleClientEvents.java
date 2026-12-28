package com.worldsbeyond.client.particles;

import com.worldsbeyond.core.WorldsBeyond;
import com.worldsbeyond.core.WorldsBeyondParticles;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;

/** Registers sprite-backed Atlas particles on the client only. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID,
    bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AtlasParticleClientEvents {
    private AtlasParticleClientEvents() {}

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(WorldsBeyondParticles.ATLAS_DUST.get(),
            AtlasParticleProviders.Dust.Provider::new);
        event.registerSpriteSet(WorldsBeyondParticles.ATLAS_PAGE.get(),
            AtlasParticleProviders.Page.Provider::new);
        event.registerSpriteSet(WorldsBeyondParticles.ATLAS_SPARKLE.get(),
            AtlasParticleProviders.Sparkle.Provider::new);
    }
}
