package com.worldsbeyond.core;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Campaign items, boss essences and wearable progression artifacts. */
public final class WorldsBeyondItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, WorldsBeyond.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WorldsBeyond.MOD_ID);

    public static final RegistryObject<Item> BRONZE_COIN = ITEMS.register("bronze_coin", () -> new LoreItem("bronze_coin"));
    public static final RegistryObject<Item> SILVER_COIN = ITEMS.register("silver_coin", () -> new LoreItem("silver_coin"));
    public static final RegistryObject<Item> GOLD_COIN = ITEMS.register("gold_coin", () -> new LoreItem("gold_coin"));
    public static final RegistryObject<Item> EXPLORER_ATLAS = ITEMS.register("explorer_atlas", () -> new ExplorerAtlasItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ROUND_TABLE_TALENT_BOOK = ITEMS.register(
        "round_table_talent_book", () -> new TalentBookItem(new Item.Properties(),
            "round_table", "round_table", 1));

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

    // First three unique quest relics for the Greek pantheon.
    public static final RegistryObject<Item> ZEUS_RELIC = artifact("zeus_relic");
    public static final RegistryObject<Item> ATHENA_RELIC = artifact("athena_relic");
    public static final RegistryObject<Item> ARES_RELIC = artifact("ares_relic");

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = TABS.register("main", () ->
        CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.worldsbeyond"))
            .icon(() -> EXPLORER_ATLAS.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(EXPLORER_ATLAS.get());
                output.accept(ROUND_TABLE_TALENT_BOOK.get());
                output.accept(BRONZE_COIN.get());
                output.accept(SILVER_COIN.get());
                output.accept(GOLD_COIN.get());
                output.accept(FOREST_ESSENCE.get());
                output.accept(DESERT_ESSENCE.get());
                output.accept(ICE_ESSENCE.get());
                output.accept(JUNGLE_ESSENCE.get());
                output.accept(EXECUTIONER_ESSENCE.get());
                output.accept(DEEP_ESSENCE.get());
                output.accept(ASH_ESSENCE.get());
                output.accept(RIFT_ESSENCE.get());
                output.accept(ARCHON_ESSENCE.get());
                output.accept(ARCHITECT_ESSENCE.get());
                output.accept(FOREST_HEART.get());
                output.accept(DESERT_SEAL.get());
                output.accept(ICE_CORE.get());
                output.accept(LIFE_SEED.get());
                output.accept(EXECUTIONER_MEDALLION.get());
                output.accept(DEEP_HEART.get());
                output.accept(ASH_SHARD.get());
                output.accept(RIFT_SHARD.get());
                output.accept(ARCHON_CROWN.get());
                output.accept(ARCHITECT_HEART.get());
                output.accept(ZEUS_RELIC.get());
                output.accept(ATHENA_RELIC.get());
                output.accept(ARES_RELIC.get());
            })
            .build()
    );

    private WorldsBeyondItems() {}

    private static RegistryObject<Item> essence(String id) {
        return ITEMS.register(id, () -> new LoreItem(id));
    }

    private static RegistryObject<Item> artifact(String id) {
        return ITEMS.register(id, () -> new ArtifactItem(id));
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
