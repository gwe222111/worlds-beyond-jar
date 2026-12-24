package com.worldsbeyond.core;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Campaign items, boss essences and wearable progression artifacts. */
public final class WorldsBeyondItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, WorldsBeyond.MOD_ID);

    public static final RegistryObject<Item> BRONZE_COIN = ITEMS.register("bronze_coin", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SILVER_COIN = ITEMS.register("silver_coin", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GOLD_COIN = ITEMS.register("gold_coin", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> EXPLORER_ATLAS = ITEMS.register("explorer_atlas", () -> new ExplorerAtlasItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> FOREST_ESSENCE = essence("forest_essence");
    public static final RegistryObject<Item> DESERT_ESSENCE = essence("desert_essence");
    public static final RegistryObject<Item> ICE_ESSENCE = essence("ice_essence");
    public static final RegistryObject<Item> JUNGLE_ESSENCE = essence("jungle_essence");
    public static final RegistryObject<Item> EXECUTIONER_ESSENCE = essence("executioner_essence");
    public static final RegistryObject<Item> DEEP_ESSENCE = essence("deep_essence");
    public static final RegistryObject<Item> ASH_ESSENCE = essence("ash_essence");
    public static final RegistryObject<Item> RIFT_ESSENCE = essence("rift_essence");
    public static final RegistryObject<Item> ARCHON_ESSENCE = essence("archon_essence");
    public static final RegistryObject<Item> ARCHITECT_ESSENCE = essence("architect_essence");

    public static final RegistryObject<Item> FOREST_HEART = artifact("forest_heart");
    public static final RegistryObject<Item> DESERT_SEAL = artifact("desert_seal");
    public static final RegistryObject<Item> ICE_CORE = artifact("ice_core");
    public static final RegistryObject<Item> LIFE_SEED = artifact("life_seed");
    public static final RegistryObject<Item> EXECUTIONER_MEDALLION = artifact("executioner_medallion");
    public static final RegistryObject<Item> DEEP_HEART = artifact("deep_heart");
    public static final RegistryObject<Item> ASH_SHARD = artifact("ash_shard");
    public static final RegistryObject<Item> RIFT_SHARD = artifact("rift_shard");
    public static final RegistryObject<Item> ARCHON_CROWN = artifact("archon_crown");
    public static final RegistryObject<Item> ARCHITECT_HEART = artifact("architect_heart");

    private WorldsBeyondItems() {}

    private static RegistryObject<Item> essence(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    private static RegistryObject<Item> artifact(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1)));
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
