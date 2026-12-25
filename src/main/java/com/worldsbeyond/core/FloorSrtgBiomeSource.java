package com.worldsbeyond.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.terraintool.world.Native;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Biome source bound to the independent native context of one campaign floor. */
public final class FloorSrtgBiomeSource extends BiomeSource {
    public static final Codec<FloorSrtgBiomeSource> CODEC = RecordCodecBuilder.create(i ->
        i.group(
            RegistryOps.retrieveGetter(Registries.BIOME),
            Codec.INT.fieldOf("floor").forGetter(source -> source.floor)
        ).apply(i, i.stable(FloorSrtgBiomeSource::new))
    );

    private final HolderGetter<Biome> getter;
    private final int floor;
    private final Holder<Biome> fallback;
    private volatile List<Holder<Biome>> holders;
    private volatile FloorSrtgContext context;

    public FloorSrtgBiomeSource(HolderGetter<Biome> getter, int floor) {
        this.getter = getter;
        this.floor = Math.max(1, Math.min(100, floor));
        this.fallback = getter.getOrThrow(Biomes.PLAINS);
    }

    public int floor() { return floor; }

    void bind(FloorSrtgContext context) {
        if (context.floor() != floor) {
            throw new IllegalArgumentException("Biome source floor " + floor
                + " cannot bind to SRTG floor " + context.floor());
        }
        this.context = context;
    }

    List<Holder<Biome>> holders() {
        List<Holder<Biome>> current = holders;
        if (current == null) {
            synchronized (this) {
                current = holders;
                if (current == null) {
                    current = new ArrayList<>();
                    Native lib = Native.get();
                    for (int i = 0; i < lib.biomeCount(); i++) {
                        ResourceKey<Biome> key = ResourceKey.create(
                            Registries.BIOME, new ResourceLocation(lib.biomeName(i)));
                        current.add(getter.get(key).<Holder<Biome>>map(holder -> holder).orElse(fallback));
                    }
                    holders = current;
                }
            }
        }
        return current;
    }

    public Holder<Biome> holder(int index) {
        List<Holder<Biome>> all = holders();
        return index >= 0 && index < all.size() ? all.get(index) : fallback;
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return holders().stream().distinct();
    }

    private static final ThreadLocal<LastBiomes> LAST = ThreadLocal.withInitial(LastBiomes::new);

    private static final class LastBiomes {
        private FloorSrtgContext context;
        private int chunkX = Integer.MIN_VALUE;
        private int chunkZ;
        private byte[] biomes;

        byte[] get(FloorSrtgContext requested, int x, int z) {
            if (context != requested || chunkX != x || chunkZ != z) {
                biomes = requested.biomes3d(x, z);
                context = requested;
                chunkX = x;
                chunkZ = z;
            }
            return biomes;
        }
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        FloorSrtgContext current = context;
        if (current == null) {
            return fallback;
        }
        if (current.isClosed()) {
            current = FloorSrtgContext.get(
                current.worldSeed(), floor, current.minY(), current.height());
            context = current;
        }
        byte[] values = LAST.get().get(current, quartX >> 2, quartZ >> 2);
        int layers = values.length / 16;
        int layer = Math.max(0, Math.min(layers - 1, quartY - (current.minY() >> 2)));
        int index = layer * 16 + (quartZ & 3) * 4 + (quartX & 3);
        return holder(Byte.toUnsignedInt(values[index]));
    }
}
