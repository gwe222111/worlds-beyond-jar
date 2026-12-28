package com.worldsbeyond.core;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registered client particles used by the Explorer Atlas presentation. */
public final class WorldsBeyondParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
        DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, WorldsBeyond.MOD_ID);

    public static final RegistryObject<SimpleParticleType> ATLAS_DUST =
        PARTICLE_TYPES.register("atlas_dust", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> ATLAS_PAGE =
        PARTICLE_TYPES.register("atlas_page", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> ATLAS_SPARKLE =
        PARTICLE_TYPES.register("atlas_sparkle", () -> new SimpleParticleType(true));

    private WorldsBeyondParticles() {}

    public static void register(IEventBus modEventBus) {
        PARTICLE_TYPES.register(modEventBus);
    }
}
