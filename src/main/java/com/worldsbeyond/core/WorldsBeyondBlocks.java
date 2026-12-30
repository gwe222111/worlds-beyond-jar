package com.worldsbeyond.core;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Blocks and block entities owned by Worlds Beyond. */
public final class WorldsBeyondBlocks {
    private static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, WorldsBeyond.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, WorldsBeyond.MOD_ID);

    public static final RegistryObject<CloakBedrollBlock> CLOAK_BEDROLL =
        BLOCKS.register("cloak_bedroll", () -> new CloakBedrollBlock(
            BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GRAY)
                .strength(0.2F)
                .sound(SoundType.WOOL)
                .noOcclusion()
                .noLootTable()));

    public static final RegistryObject<BlockEntityType<CloakBedrollBlockEntity>> CLOAK_BEDROLL_ENTITY =
        BLOCK_ENTITY_TYPES.register("cloak_bedroll",
            () -> BlockEntityType.Builder.of(CloakBedrollBlockEntity::new,
                CLOAK_BEDROLL.get()).build(null));

    private WorldsBeyondBlocks() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITY_TYPES.register(modBus);
    }
}
