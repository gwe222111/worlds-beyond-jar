package com.worldsbeyond.core;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;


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
    /** Every weapon profile has a dedicated sheath for every supported material. */
    public static final Map<String, RegistryObject<Item>> WEAPON_SHEATHS = registerWeaponSheaths();
    public static final RegistryObject<Item> PAPER_WEAPON_SHEATH = ITEMS.register(
        "paper_weapon_sheath", () -> new WeaponSheathItem(new Item.Properties()));
    /** Separate four-compartment arrow container; it never shares sheath storage. */
    public static final RegistryObject<Item> QUIVER = ITEMS.register(
        "quiver", () -> new QuiverItem(new Item.Properties().stacksTo(1)));
    /** Independent belt with four quick-use pockets for drinkable potions. */
    public static final RegistryObject<Item> POTION_BELT = ITEMS.register(
        "potion_belt", () -> new PotionBeltItem(new Item.Properties().stacksTo(1)));
    /** Dedicated anvil material for installing the second compact-weapon retention loop. */
    public static final RegistryObject<Item> SHEATH_PAIRING_MOUNT = ITEMS.register(
        "sheath_pairing_mount", () -> new LoreItem("sheath_pairing_mount"));

    // Special alloy ingots used by advanced forging, sheath reinforcement and cloak maintenance.
    public static final RegistryObject<Item> SKY_STEEL_INGOT = forgeMetal("sky_steel_ingot");
    public static final RegistryObject<Item> ANCIENT_STEEL_INGOT = forgeMetal("ancient_steel_ingot");
    public static final RegistryObject<Item> RUNIC_IRON_INGOT = forgeMetal("runic_iron_ingot");
    public static final RegistryObject<Item> VOID_METAL_INGOT = forgeMetal("void_metal_ingot");
    public static final RegistryObject<Item> DRAGON_STEEL_INGOT = forgeMetal("dragon_steel_ingot");
    public static final RegistryObject<Item> DIVINE_METAL_INGOT = forgeMetal("divine_metal_ingot");
    // Reversible Simply Swords weapon disassembly; each part stores the complete original stack.
    public static final RegistryObject<Item> SWORD_BLADE = ITEMS.register(
        "sword_blade", () -> new SwordPartItem(new Item.Properties().stacksTo(1), SwordPartItem.Part.BLADE));
    public static final RegistryObject<Item> SWORD_HILT = ITEMS.register(
        "sword_hilt", () -> new SwordPartItem(new Item.Properties().stacksTo(1), SwordPartItem.Part.HILT));

    // Stage one: forge the blade/working part before any handle is made.
    public static final RegistryObject<Item> DUNGEONS_COMBAT_BLADE = ITEMS.register(
        "dungeons_combat_blade", () -> new DungeonsCombatPartItem(
            new Item.Properties().stacksTo(1), DungeonsCombatPartItem.Part.BLADE));
    public static final RegistryObject<Item> DUNGEONS_COMBAT_PICKAXE_HEAD = ITEMS.register(
        "dungeons_combat_pickaxe_head", () -> new DungeonsCombatPartItem(
            new Item.Properties().stacksTo(1), DungeonsCombatPartItem.Part.PICKAXE_HEAD));

    public static final RegistryObject<Item> DUNGEONS_COMBAT_WEAPON_HANDLE = ITEMS.register(
        "dungeons_combat_weapon_handle", () -> new DungeonsCombatPartItem(
            new Item.Properties().stacksTo(1), DungeonsCombatPartItem.Part.WEAPON_HANDLE));
    /** Dedicated silhouette and profile for each of the 33 existing weapon categories. */
    public static final Map<String, RegistryObject<Item>> DUNGEONS_COMBAT_WEAPON_HANDLES =
        registerDungeonsCombatWeaponHandles();
    public static final RegistryObject<Item> DUNGEONS_COMBAT_PICKAXE_HANDLE = ITEMS.register(
        "dungeons_combat_pickaxe_handle", () -> new DungeonsCombatPartItem(
            new Item.Properties().stacksTo(1), DungeonsCombatPartItem.Part.PICKAXE_HANDLE));

    // Single-use shape templates. The Dungeons & Combat blacksmith hammer is the forging tool.
    public static final RegistryObject<Item> DUNGEONS_COMBAT_BLADE_TEMPLATE =
        ITEMS.register("dungeons_combat_blade_template", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> DUNGEONS_COMBAT_PICKAXE_TEMPLATE =
        ITEMS.register("dungeons_combat_pickaxe_template", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> DUNGEONS_COMBAT_WEAPON_HANDLE_TEMPLATE =
        ITEMS.register("dungeons_combat_weapon_handle_template",
            () -> new DungeonsCombatGripTemplateItem(new Item.Properties()));
    public static final RegistryObject<Item> DUNGEONS_COMBAT_PICKAXE_HANDLE_TEMPLATE =
        ITEMS.register("dungeons_combat_pickaxe_handle_template", () -> new Item(new Item.Properties().stacksTo(64)));

    private static final String[] HEATED_METAL_SOURCE_IDS = {
        "dungeons_and_combat:blazing_ingot",
        "dungeons_and_combat:blessed_gold_ingot",
        "dungeons_and_combat:bronze_ingot",
        "dungeons_and_combat:crimson_ingot",
        "dungeons_and_combat:ebony_ingot",
        "dungeons_and_combat:molten_dark_steel_ingot",
        "dungeons_and_combat:silver_ingot",
        "dungeons_and_combat:steel_ingot",
        "dungeons_and_combat:titanium_ingot",
        "minecraft:copper_ingot",
        "minecraft:iron_ingot",
        "minecraft:gold_ingot",
        "minecraft:netherite_ingot",
        "tohiro_ores:cobalt_ingot",
        "tohiro_ores:tin_ingot",
        "tohiro_ores:wulfrum_ingot",
        "aquaculture:neptunium_ingot",
        "iceandfire:dragonsteel_fire_ingot",
        "iceandfire:dragonsteel_ice_ingot",
        "iceandfire:dragonsteel_lightning_ingot",
        "worldsbeyond:sky_steel_ingot",
        "worldsbeyond:ancient_steel_ingot",
        "worldsbeyond:runic_iron_ingot",
        "worldsbeyond:void_metal_ingot",
        "worldsbeyond:dragon_steel_ingot",
        "worldsbeyond:divine_metal_ingot"
    };
    public static final Map<String, RegistryObject<Item>> HEATED_METAL_INGOTS = registerHeatedMetalIngots();
    public static final RegistryObject<Item> ROUND_TABLE_TALENT_BOOK = ITEMS.register(
        "round_table_talent_book", () -> new TalentBookItem(new Item.Properties(),
            "round_table", "round_table", 1));

    // Quality-based fabric linings for Capes & Cloaks.
    public static final RegistryObject<Item> COTTON_CLOAK_LINING = lining("cotton_cloak_lining", CloakLiningItem.Tier.COTTON);
    public static final RegistryObject<Item> WOOL_CLOAK_LINING = lining("wool_cloak_lining", CloakLiningItem.Tier.WOOL);
    public static final RegistryObject<Item> SILK_CLOAK_LINING = lining("silk_cloak_lining", CloakLiningItem.Tier.SILK);
    public static final RegistryObject<Item> CURSED_CLOAK_LINING = lining("cursed_cloak_lining", CloakLiningItem.Tier.CURSED);
    public static final RegistryObject<Item> TIDAL_CLOAK_LINING = lining("tidal_cloak_lining", CloakLiningItem.Tier.TIDAL);
    public static final RegistryObject<Item> STORM_CLOAK_LINING = lining("storm_cloak_lining", CloakLiningItem.Tier.STORM);
    public static final RegistryObject<Item> VERDANT_CLOAK_LINING = lining("verdant_cloak_lining", CloakLiningItem.Tier.VERDANT);
    public static final RegistryObject<Item> ICHOR_CLOAK_LINING = lining("ichor_cloak_lining", CloakLiningItem.Tier.ICHOR);
    public static final RegistryObject<Item> BOTANIA_CLOAK_LINING = lining("botania_cloak_lining", CloakLiningItem.Tier.BOTANIA);
    public static final RegistryObject<Item> EXTRABOTANY_CLOAK_LINING = lining("extrabotany_cloak_lining", CloakLiningItem.Tier.EXTRABOTANY);
    public static final RegistryObject<Item> ARCANE_CLOAK_LINING = lining("arcane_cloak_lining", CloakLiningItem.Tier.ARCANE);
    public static final RegistryObject<Item> CRIMSON_CLOAK_LINING = lining("crimson_cloak_lining", CloakLiningItem.Tier.CRIMSON);
    public static final RegistryObject<Item> EBONY_CLOAK_LINING = lining("ebony_cloak_lining", CloakLiningItem.Tier.EBONY);
    public static final RegistryObject<Item> PYRONZYTE_CLOAK_LINING = lining("pyronzyte_cloak_lining", CloakLiningItem.Tier.PYRONZYTE);
    public static final RegistryObject<Item> GAIA_CLOAK_LINING = lining("gaia_cloak_lining", CloakLiningItem.Tier.GAIA);
    public static final RegistryObject<Item> SANGUINE_CLOAK_LINING = lining("sanguine_cloak_lining", CloakLiningItem.Tier.SANGUINE);
    public static final RegistryObject<Item> FROSTBOUND_CLOAK_LINING = lining("frostbound_cloak_lining", CloakLiningItem.Tier.FROSTBOUND);
    public static final RegistryObject<Item> PYREBOUND_CLOAK_LINING = lining("pyrebound_cloak_lining", CloakLiningItem.Tier.PYREBOUND);
    public static final RegistryObject<Item> ELDRITCH_CLOAK_LINING = lining("eldritch_cloak_lining", CloakLiningItem.Tier.ELDRITCH);
    public static final RegistryObject<Item> ELEMENTIUM_CLOAK_LINING = lining("elementium_cloak_lining", CloakLiningItem.Tier.ELEMENTIUM);
    public static final RegistryObject<Item> SHADOWIUM_CLOAK_LINING = lining("shadowium_cloak_lining", CloakLiningItem.Tier.SHADOWIUM);

    // Independent permanent temperature sources; these do not replace legacy resistance linings.
    public static final RegistryObject<Item> WARMING_CLOAK_LINING = ITEMS.register(
        "warming_cloak_lining", () -> new CloakThermalLiningItem(new Item.Properties(), CloakThermalLiningItem.Mode.WARMING));
    public static final RegistryObject<Item> COOLING_CLOAK_LINING = ITEMS.register(
        "cooling_cloak_lining", () -> new CloakThermalLiningItem(new Item.Properties(), CloakThermalLiningItem.Mode.COOLING));
    public static final RegistryObject<Item> COMBINED_CLOAK_LINING = ITEMS.register(
        "combined_cloak_lining", () -> new CloakThermalLiningItem(new Item.Properties(), CloakThermalLiningItem.Mode.COMBINED));

    // Maintenance tools for weathered Capes & Cloaks garments.
    public static final RegistryObject<Item> CLOAK_REPAIR_PATCH =
        careItem("cloak_repair_patch", CloakCareItem.Mode.REPAIR, new Item.Properties().stacksTo(16));
    public static final RegistryObject<Item> CLOAK_WATERPROOFING_WAX =
        careItem("cloak_waterproofing_wax", CloakCareItem.Mode.WATERPROOF, new Item.Properties().stacksTo(16));
    public static final RegistryObject<Item> CLOAK_REINFORCEMENT_THREAD =
        careItem("cloak_reinforcement_thread", CloakCareItem.Mode.REINFORCE, new Item.Properties().stacksTo(16));
    public static final RegistryObject<Item> CLOAK_CLEANING_SOAP =
        careItem("cloak_cleaning_soap", CloakCareItem.Mode.WASH, new Item.Properties().stacksTo(16));
    public static final RegistryObject<Item> CLOAK_HOOD_CLASP =
        careItem("cloak_hood_clasp", CloakCareItem.Mode.HOOD_TOGGLE, new Item.Properties().durability(64));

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

    // One registered, non-equippable quest relic for every deity in the 11 pantheons.
    public static final RegistryObject<Item> ZEUS_RELIC = artifact("zeus_relic");
    public static final RegistryObject<Item> ATHENA_RELIC = artifact("athena_relic");
    public static final RegistryObject<Item> ARES_RELIC = artifact("ares_relic");
    public static final RegistryObject<Item> POSEIDON_RELIC = artifact("poseidon_relic");
    public static final RegistryObject<Item> APOLLO_RELIC = artifact("apollo_relic");
    public static final RegistryObject<Item> HEPHAESTUS_RELIC = artifact("hephaestus_relic");
    public static final RegistryObject<Item> HERMES_RELIC = artifact("hermes_relic");
    public static final RegistryObject<Item> HADES_RELIC = artifact("hades_relic");
    public static final RegistryObject<Item> HECATE_RELIC = artifact("hecate_relic");
    public static final RegistryObject<Item> ODIN_RELIC = artifact("odin_relic");
    public static final RegistryObject<Item> THOR_RELIC = artifact("thor_relic");
    public static final RegistryObject<Item> FREYA_RELIC = artifact("freya_relic");
    public static final RegistryObject<Item> TYR_RELIC = artifact("tyr_relic");
    public static final RegistryObject<Item> HEIMDALL_RELIC = artifact("heimdall_relic");
    public static final RegistryObject<Item> LOKI_RELIC = artifact("loki_relic");
    public static final RegistryObject<Item> BALDR_RELIC = artifact("baldr_relic");
    public static final RegistryObject<Item> HEL_RELIC = artifact("hel_relic");
    public static final RegistryObject<Item> RA_RELIC = artifact("ra_relic");
    public static final RegistryObject<Item> ANUBIS_RELIC = artifact("anubis_relic");
    public static final RegistryObject<Item> ISIS_RELIC = artifact("isis_relic");
    public static final RegistryObject<Item> SET_RELIC = artifact("set_relic");
    public static final RegistryObject<Item> HORUS_RELIC = artifact("horus_relic");
    public static final RegistryObject<Item> THOTH_RELIC = artifact("thoth_relic");
    public static final RegistryObject<Item> HATHOR_RELIC = artifact("hathor_relic");
    public static final RegistryObject<Item> SOBEK_RELIC = artifact("sobek_relic");
    public static final RegistryObject<Item> AMATERASU_RELIC = artifact("amaterasu_relic");
    public static final RegistryObject<Item> SUSANOO_RELIC = artifact("susanoo_relic");
    public static final RegistryObject<Item> TSUKUYOMI_RELIC = artifact("tsukuyomi_relic");
    public static final RegistryObject<Item> IZANAGI_RELIC = artifact("izanagi_relic");
    public static final RegistryObject<Item> IZANAMI_RELIC = artifact("izanami_relic");
    public static final RegistryObject<Item> INARI_RELIC = artifact("inari_relic");
    public static final RegistryObject<Item> RAIJIN_RELIC = artifact("raijin_relic");
    public static final RegistryObject<Item> FUUJIN_RELIC = artifact("fuujin_relic");
    public static final RegistryObject<Item> PERUN_RELIC = artifact("perun_relic");
    public static final RegistryObject<Item> VELES_RELIC = artifact("veles_relic");
    public static final RegistryObject<Item> MOKOSH_RELIC = artifact("mokosh_relic");
    public static final RegistryObject<Item> SVAROG_RELIC = artifact("svarog_relic");
    public static final RegistryObject<Item> DAZHBOG_RELIC = artifact("dazhbog_relic");
    public static final RegistryObject<Item> STRIBOG_RELIC = artifact("stribog_relic");
    public static final RegistryObject<Item> MARA_RELIC = artifact("mara_relic");
    public static final RegistryObject<Item> YARILO_RELIC = artifact("yarilo_relic");
    public static final RegistryObject<Item> DAGDA_RELIC = artifact("dagda_relic");
    public static final RegistryObject<Item> MORRIGAN_RELIC = artifact("morrigan_relic");
    public static final RegistryObject<Item> LUGH_RELIC = artifact("lugh_relic");
    public static final RegistryObject<Item> CERNUNNOS_RELIC = artifact("cernunnos_relic");
    public static final RegistryObject<Item> JADE_EMPEROR_RELIC = artifact("jade_emperor_relic");
    public static final RegistryObject<Item> NEZHA_RELIC = artifact("nezha_relic");
    public static final RegistryObject<Item> DRAGON_KING_RELIC = artifact("dragon_king_relic");
    public static final RegistryObject<Item> SUN_WUKONG_RELIC = artifact("sun_wukong_relic");
    public static final RegistryObject<Item> SHIVA_RELIC = artifact("shiva_relic");
    public static final RegistryObject<Item> VISHNU_RELIC = artifact("vishnu_relic");
    public static final RegistryObject<Item> DURGA_RELIC = artifact("durga_relic");
    public static final RegistryObject<Item> GANESHA_RELIC = artifact("ganesha_relic");
    public static final RegistryObject<Item> QUETZALCOATL_RELIC = artifact("quetzalcoatl_relic");
    public static final RegistryObject<Item> HUITZILOPOCHTLI_RELIC = artifact("huitzilopochtli_relic");
    public static final RegistryObject<Item> TEZCATLIPOCA_RELIC = artifact("tezcatlipoca_relic");
    public static final RegistryObject<Item> TLALOC_RELIC = artifact("tlaloc_relic");
    public static final RegistryObject<Item> MARDUK_RELIC = artifact("marduk_relic");
    public static final RegistryObject<Item> ISHTAR_RELIC = artifact("ishtar_relic");
    public static final RegistryObject<Item> ENKI_RELIC = artifact("enki_relic");
    public static final RegistryObject<Item> SHAMASH_RELIC = artifact("shamash_relic");
    public static final RegistryObject<Item> MAUI_RELIC = artifact("maui_relic");
    public static final RegistryObject<Item> PELE_RELIC = artifact("pele_relic");
    public static final RegistryObject<Item> TANGAROA_RELIC = artifact("tangaroa_relic");
    public static final RegistryObject<Item> TANE_RELIC = artifact("tane_relic");

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = TABS.register("main", () ->
        CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.worldsbeyond"))
            .icon(() -> EXPLORER_ATLAS.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(EXPLORER_ATLAS.get());
                WEAPON_SHEATHS.values().forEach(sheath -> output.accept(sheath.get()));
                output.accept(PAPER_WEAPON_SHEATH.get());
                output.accept(SHEATH_PAIRING_MOUNT.get());
                output.accept(SKY_STEEL_INGOT.get());
                output.accept(ANCIENT_STEEL_INGOT.get());
                output.accept(RUNIC_IRON_INGOT.get());
                output.accept(VOID_METAL_INGOT.get());
                output.accept(DRAGON_STEEL_INGOT.get());
                output.accept(DIVINE_METAL_INGOT.get());
                output.accept(QUIVER.get());
                output.accept(POTION_BELT.get());
                output.accept(SWORD_BLADE.get());
                output.accept(SWORD_HILT.get());
                output.accept(DUNGEONS_COMBAT_BLADE.get());
                output.accept(DUNGEONS_COMBAT_PICKAXE_HEAD.get());
                output.accept(DUNGEONS_COMBAT_BLADE_TEMPLATE.get());
                output.accept(DUNGEONS_COMBAT_PICKAXE_TEMPLATE.get());
                output.accept(DUNGEONS_COMBAT_WEAPON_HANDLE.get());
                output.accept(DUNGEONS_COMBAT_PICKAXE_HANDLE.get());
                DUNGEONS_COMBAT_WEAPON_HANDLES.values().forEach(handle -> output.accept(handle.get()));
                output.accept(DUNGEONS_COMBAT_WEAPON_HANDLE_TEMPLATE.get());
                output.accept(DUNGEONS_COMBAT_PICKAXE_HANDLE_TEMPLATE.get());
                HEATED_METAL_INGOTS.values().forEach(item -> output.accept(item.get()));
                output.accept(COTTON_CLOAK_LINING.get());
                output.accept(WOOL_CLOAK_LINING.get());
                output.accept(SILK_CLOAK_LINING.get());
                output.accept(CURSED_CLOAK_LINING.get());
                output.accept(TIDAL_CLOAK_LINING.get());
                output.accept(STORM_CLOAK_LINING.get());
                output.accept(VERDANT_CLOAK_LINING.get());
                output.accept(ICHOR_CLOAK_LINING.get());
                output.accept(BOTANIA_CLOAK_LINING.get());
                output.accept(EXTRABOTANY_CLOAK_LINING.get());
                output.accept(ARCANE_CLOAK_LINING.get());
                output.accept(CRIMSON_CLOAK_LINING.get());
                output.accept(EBONY_CLOAK_LINING.get());
                output.accept(PYRONZYTE_CLOAK_LINING.get());
                output.accept(GAIA_CLOAK_LINING.get());
                output.accept(SANGUINE_CLOAK_LINING.get());
                output.accept(FROSTBOUND_CLOAK_LINING.get());
                output.accept(PYREBOUND_CLOAK_LINING.get());
                output.accept(ELDRITCH_CLOAK_LINING.get());
                output.accept(ELEMENTIUM_CLOAK_LINING.get());
                output.accept(SHADOWIUM_CLOAK_LINING.get());
                output.accept(WARMING_CLOAK_LINING.get());
                output.accept(COOLING_CLOAK_LINING.get());
                output.accept(COMBINED_CLOAK_LINING.get());
                output.accept(CLOAK_REPAIR_PATCH.get());
                output.accept(CLOAK_WATERPROOFING_WAX.get());
                output.accept(CLOAK_REINFORCEMENT_THREAD.get());
                output.accept(CLOAK_CLEANING_SOAP.get());
                output.accept(CLOAK_HOOD_CLASP.get());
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
                output.accept(POSEIDON_RELIC.get());
                output.accept(APOLLO_RELIC.get());
                output.accept(HEPHAESTUS_RELIC.get());
                output.accept(HERMES_RELIC.get());
                output.accept(HADES_RELIC.get());
                output.accept(HECATE_RELIC.get());
                output.accept(ODIN_RELIC.get());
                output.accept(THOR_RELIC.get());
                output.accept(FREYA_RELIC.get());
                output.accept(TYR_RELIC.get());
                output.accept(HEIMDALL_RELIC.get());
                output.accept(LOKI_RELIC.get());
                output.accept(BALDR_RELIC.get());
                output.accept(HEL_RELIC.get());
                output.accept(RA_RELIC.get());
                output.accept(ANUBIS_RELIC.get());
                output.accept(ISIS_RELIC.get());
                output.accept(SET_RELIC.get());
                output.accept(HORUS_RELIC.get());
                output.accept(THOTH_RELIC.get());
                output.accept(HATHOR_RELIC.get());
                output.accept(SOBEK_RELIC.get());
                output.accept(AMATERASU_RELIC.get());
                output.accept(SUSANOO_RELIC.get());
                output.accept(TSUKUYOMI_RELIC.get());
                output.accept(IZANAGI_RELIC.get());
                output.accept(IZANAMI_RELIC.get());
                output.accept(INARI_RELIC.get());
                output.accept(RAIJIN_RELIC.get());
                output.accept(FUUJIN_RELIC.get());
                output.accept(PERUN_RELIC.get());
                output.accept(VELES_RELIC.get());
                output.accept(MOKOSH_RELIC.get());
                output.accept(SVAROG_RELIC.get());
                output.accept(DAZHBOG_RELIC.get());
                output.accept(STRIBOG_RELIC.get());
                output.accept(MARA_RELIC.get());
                output.accept(YARILO_RELIC.get());
                output.accept(DAGDA_RELIC.get());
                output.accept(MORRIGAN_RELIC.get());
                output.accept(LUGH_RELIC.get());
                output.accept(CERNUNNOS_RELIC.get());
                output.accept(JADE_EMPEROR_RELIC.get());
                output.accept(NEZHA_RELIC.get());
                output.accept(DRAGON_KING_RELIC.get());
                output.accept(SUN_WUKONG_RELIC.get());
                output.accept(SHIVA_RELIC.get());
                output.accept(VISHNU_RELIC.get());
                output.accept(DURGA_RELIC.get());
                output.accept(GANESHA_RELIC.get());
                output.accept(QUETZALCOATL_RELIC.get());
                output.accept(HUITZILOPOCHTLI_RELIC.get());
                output.accept(TEZCATLIPOCA_RELIC.get());
                output.accept(TLALOC_RELIC.get());
                output.accept(MARDUK_RELIC.get());
                output.accept(ISHTAR_RELIC.get());
                output.accept(ENKI_RELIC.get());
                output.accept(SHAMASH_RELIC.get());
                output.accept(MAUI_RELIC.get());
                output.accept(PELE_RELIC.get());
                output.accept(TANGAROA_RELIC.get());
                output.accept(TANE_RELIC.get());
            })
            .build()
    );

    /** Returns the unique non-equippable quest relic for a deity. */
    public static Item deityRelic(String deityId) {
        return switch (deityId) {
            case "zeus" -> ZEUS_RELIC.get();
            case "athena" -> ATHENA_RELIC.get();
            case "ares" -> ARES_RELIC.get();
            case "poseidon" -> POSEIDON_RELIC.get();
            case "apollo" -> APOLLO_RELIC.get();
            case "hephaestus" -> HEPHAESTUS_RELIC.get();
            case "hermes" -> HERMES_RELIC.get();
            case "hades" -> HADES_RELIC.get();
            case "hecate" -> HECATE_RELIC.get();
            case "odin" -> ODIN_RELIC.get();
            case "thor" -> THOR_RELIC.get();
            case "freya" -> FREYA_RELIC.get();
            case "tyr" -> TYR_RELIC.get();
            case "heimdall" -> HEIMDALL_RELIC.get();
            case "loki" -> LOKI_RELIC.get();
            case "baldr" -> BALDR_RELIC.get();
            case "hel" -> HEL_RELIC.get();
            case "ra" -> RA_RELIC.get();
            case "anubis" -> ANUBIS_RELIC.get();
            case "isis" -> ISIS_RELIC.get();
            case "set" -> SET_RELIC.get();
            case "horus" -> HORUS_RELIC.get();
            case "thoth" -> THOTH_RELIC.get();
            case "hathor" -> HATHOR_RELIC.get();
            case "sobek" -> SOBEK_RELIC.get();
            case "amaterasu" -> AMATERASU_RELIC.get();
            case "susanoo" -> SUSANOO_RELIC.get();
            case "tsukuyomi" -> TSUKUYOMI_RELIC.get();
            case "izanagi" -> IZANAGI_RELIC.get();
            case "izanami" -> IZANAMI_RELIC.get();
            case "inari" -> INARI_RELIC.get();
            case "raijin" -> RAIJIN_RELIC.get();
            case "fuujin" -> FUUJIN_RELIC.get();
            case "perun" -> PERUN_RELIC.get();
            case "veles" -> VELES_RELIC.get();
            case "mokosh" -> MOKOSH_RELIC.get();
            case "svarog" -> SVAROG_RELIC.get();
            case "dazhbog" -> DAZHBOG_RELIC.get();
            case "stribog" -> STRIBOG_RELIC.get();
            case "mara" -> MARA_RELIC.get();
            case "yarilo" -> YARILO_RELIC.get();
            case "dagda" -> DAGDA_RELIC.get();
            case "morrigan" -> MORRIGAN_RELIC.get();
            case "lugh" -> LUGH_RELIC.get();
            case "cernunnos" -> CERNUNNOS_RELIC.get();
            case "jade_emperor" -> JADE_EMPEROR_RELIC.get();
            case "nezha" -> NEZHA_RELIC.get();
            case "dragon_king" -> DRAGON_KING_RELIC.get();
            case "sun_wukong" -> SUN_WUKONG_RELIC.get();
            case "shiva" -> SHIVA_RELIC.get();
            case "vishnu" -> VISHNU_RELIC.get();
            case "durga" -> DURGA_RELIC.get();
            case "ganesha" -> GANESHA_RELIC.get();
            case "quetzalcoatl" -> QUETZALCOATL_RELIC.get();
            case "huitzilopochtli" -> HUITZILOPOCHTLI_RELIC.get();
            case "tezcatlipoca" -> TEZCATLIPOCA_RELIC.get();
            case "tlaloc" -> TLALOC_RELIC.get();
            case "marduk" -> MARDUK_RELIC.get();
            case "ishtar" -> ISHTAR_RELIC.get();
            case "enki" -> ENKI_RELIC.get();
            case "shamash" -> SHAMASH_RELIC.get();
            case "maui" -> MAUI_RELIC.get();
            case "pele" -> PELE_RELIC.get();
            case "tangaroa" -> TANGAROA_RELIC.get();
            case "tane" -> TANE_RELIC.get();
            default -> null;
        };
    }

    private WorldsBeyondItems() {}

    private static Map<String, RegistryObject<Item>> registerHeatedMetalIngots() {
        Map<String, RegistryObject<Item>> heated = new LinkedHashMap<>();
        for (String sourceId : HEATED_METAL_SOURCE_IDS) {
            String[] split = sourceId.split(":", 2);
            String prefix = switch (split[0]) {
                case "dungeons_and_combat" -> "dac";
                case "minecraft" -> "vanilla";
                case "tohiro_ores" -> "tohiro";
                default -> split[0];
            };
            String registryPath = "heated_" + prefix + "_" + split[1];
            heated.put(sourceId, ITEMS.register(registryPath,
                () -> new HeatedMetalIngotItem(new Item.Properties(), sourceId)));
        }
        return Collections.unmodifiableMap(heated);
    }

    private static Map<String, RegistryObject<Item>> registerDungeonsCombatWeaponHandles() {
        Map<String, RegistryObject<Item>> handles = new LinkedHashMap<>();
        for (WeaponDurabilitySystem.WeaponType weaponType : WeaponDurabilitySystem.WeaponType.values()) {
            String profileId = weaponType.id();
            handles.put(profileId, ITEMS.register("dungeons_combat_weapon_handle_" + profileId,
                () -> new DungeonsCombatPartItem(new Item.Properties().stacksTo(1),
                    DungeonsCombatPartItem.Part.WEAPON_HANDLE, profileId)));
        }
        return Collections.unmodifiableMap(handles);
    }

    private static Map<String, RegistryObject<Item>> registerWeaponSheaths() {
        Map<String, RegistryObject<Item>> sheaths = new LinkedHashMap<>();
        for (WeaponDurabilitySystem.WeaponType weaponType : WeaponDurabilitySystem.WeaponType.values()) {
            for (WeaponDurabilitySystem.SheathMaterial material : WeaponDurabilitySystem.SheathMaterial.values()) {
                String variantId = weaponType.id() + "_" + material.id();
                String itemId = "weapon_sheath_" + variantId;
                sheaths.put(variantId, ITEMS.register(itemId,
                    () -> new WeaponSheathItem(new Item.Properties(), material, weaponType)));
            }
        }
        return Collections.unmodifiableMap(sheaths);
    }

    private static RegistryObject<Item> careItem(String id, CloakCareItem.Mode mode, Item.Properties properties) {
        return ITEMS.register(id, () -> new CloakCareItem(properties, mode));
    }

    private static RegistryObject<Item> lining(String id, CloakLiningItem.Tier tier) {
        return ITEMS.register(id, () -> new CloakLiningItem(new Item.Properties().stacksTo(16), tier));
    }

    public static Item thermalLining(CloakThermalLiningItem.Mode mode) {
        if (mode == null) return net.minecraft.world.item.Items.AIR;
        return switch (mode) {
            case WARMING -> WARMING_CLOAK_LINING.get();
            case COOLING -> COOLING_CLOAK_LINING.get();
            case COMBINED -> COMBINED_CLOAK_LINING.get();
        };
    }

    private static RegistryObject<Item> forgeMetal(String id) {
        return ITEMS.register(id, () -> new LoreItem(id));
    }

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
