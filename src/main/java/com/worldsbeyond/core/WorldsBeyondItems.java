package com.worldsbeyond.core;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class WorldsBeyondItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, WorldsBeyond.MOD_ID);

    public static final RegistryObject<Item> BRONZE_COIN =
        ITEMS.register("bronze_coin", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SILVER_COIN =
        ITEMS.register("silver_coin", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GOLD_COIN =
        ITEMS.register("gold_coin", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> EXPLORER_ATLAS =
        ITEMS.register("explorer_atlas", () -> new ExplorerAtlasItem(new Item.Properties().stacksTo(1)));

    private WorldsBeyondItems() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
