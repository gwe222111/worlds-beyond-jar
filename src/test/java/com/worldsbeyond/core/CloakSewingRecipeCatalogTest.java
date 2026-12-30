package com.worldsbeyond.core;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Static data-pack checks for the three-stage quality-preserving cloak sewing flow. */
class CloakSewingRecipeCatalogTest {
    private static final Map<String, String> CLOAK_OUTPUTS = new LinkedHashMap<>();

    static {
        CLOAK_OUTPUTS.put("shadow_cloak", "cloak");
        CLOAK_OUTPUTS.put("mirage_cloak", "mirage_cloak");
        CLOAK_OUTPUTS.put("wayward_cloak", "wayward_cloak");
        CLOAK_OUTPUTS.put("dread_cloak", "dark_cloak");
        CLOAK_OUTPUTS.put("inkblot_cloak", "inkblot_cloak");
        CLOAK_OUTPUTS.put("eclipse_cloak", "eclipse_cloak");
        CLOAK_OUTPUTS.put("raven_cloak", "raven_cloak");
        CLOAK_OUTPUTS.put("ronin_cloak", "ronin_cloak");
        CLOAK_OUTPUTS.put("spider_cloak", "spider_cloak");
        CLOAK_OUTPUTS.put("viper_cloak", "viper_cloak");
        CLOAK_OUTPUTS.put("runic_cloak", "runic_cloak");
        CLOAK_OUTPUTS.put("desert_wanderer_cloak", "desert_wanderer_cloak");
        CLOAK_OUTPUTS.put("horizon_cloak", "horizon_cloak");
        CLOAK_OUTPUTS.put("kings_cloak", "royal_cloak");
        CLOAK_OUTPUTS.put("crimson_kings_cloak", "crimson_cloak");
        CLOAK_OUTPUTS.put("commanders_cloak", "commander_cloak");
        CLOAK_OUTPUTS.put("burgundy_commanders_cloak", "burgundy_commander_cloak");
        CLOAK_OUTPUTS.put("knights_mantle", "knight_cloak");
        CLOAK_OUTPUTS.put("silver_knights_mantle", "silver_knight_cloak");
        CLOAK_OUTPUTS.put("cowboy_cloak", "cowboy_cloak");
        CLOAK_OUTPUTS.put("wizard_cloak", "wizard_cloak");
        CLOAK_OUTPUTS.put("elven_cloak", "elven_cloak");
        CLOAK_OUTPUTS.put("ascetics_cloak", "ascetic_cloak");
        CLOAK_OUTPUTS.put("shellguard_cloak", "shellguard_cloak");
        CLOAK_OUTPUTS.put("zenith_cloak", "zenith_cloak");
        CLOAK_OUTPUTS.put("mentors_cloak", "mentor_cloak");
        CLOAK_OUTPUTS.put("travelers_cloak", "traveler_cloak");
        CLOAK_OUTPUTS.put("umbral_coat", "umbral_coat");
    }

    @Test
    void everySupportedCloakHasAnIndividualQualityPreservingRecipe() throws Exception {
        assertEquals(28, CLOAK_OUTPUTS.size());

        for (Map.Entry<String, String> entry : CLOAK_OUTPUTS.entrySet()) {
            Path path = Path.of("src/main/resources/data/worldsbeyond/recipes/capes_cloaks",
                entry.getKey() + ".json");
            assertTrue(Files.isRegularFile(path), "Missing cloak recipe: " + entry.getKey());

            String json = Files.readString(path);
            JsonParser.parseString(json);
            assertTrue(json.contains("weaversparadise:quality_shapeless_crafting"),
                "Recipe must preserve the Weavers Paradise quality score: " + entry.getKey());
            assertTrue(json.contains("\\\"modid\\\": \\\"weaversparadise\\\""),
                "Recipe must require Weavers Paradise: " + entry.getKey());
            assertTrue(json.contains("\\\"modid\\\": \\\"capesandcloaks\\\"")
                && json.contains("\\\"modid\\\": \\\"golgepelerini\\\""),
                "Recipe must support both current and legacy Capes & Cloaks mod IDs: " + entry.getKey());

            var root = JsonParser.parseString(json).getAsJsonObject();
            var branches = root.getAsJsonArray("recipes");
            assertEquals(2, branches.size(),
                "Each cloak needs one recipe for the current and one for the legacy mod ID: " + entry.getKey());
            java.util.Set<String> outputNamespaces = new java.util.HashSet<>();
            for (var branchElement : branches) {
                var branch = branchElement.getAsJsonObject();
                var recipe = branch.getAsJsonObject("recipe");
                var result = recipe.getAsJsonObject("result");
                assertTrue(result.has("item"),
                    "Minecraft 1.20.1 recipes must use result.item: " + entry.getKey());
                assertTrue(!result.has("id"),
                    "The 1.20.5+ result.id field is invalid for Minecraft 1.20.1: " + entry.getKey());
                String output = result.get("item").getAsString();
                String namespace = output.substring(0, output.indexOf(':'));
                outputNamespaces.add(namespace);
                assertTrue(output.endsWith(":" + entry.getValue()),
                    "Recipe must output the expected Capes & Cloaks item: " + entry.getKey());
                assertTrue(branch.toString().contains("\\\"modid\\\":\\\"" + namespace + "\\\""),
                    "The output namespace must match the loaded Capes & Cloaks mod ID: " + entry.getKey());
                assertTrue(recipe.get("type").getAsString()
                    .equals("weaversparadise:quality_shapeless_crafting"),
                    "Recipe must preserve the Weavers Paradise fabric quality: " + entry.getKey());
            }
            assertEquals(java.util.Set.of("capesandcloaks", "golgepelerini"), outputNamespaces,
                "Both Capes & Cloaks registry namespaces must be supported: " + entry.getKey());
            boolean usesSupportedModMaterial = json.contains("dungeons_and_combat:")
                || json.contains("eternal_tales:")
                || json.contains("botania:")
                || json.contains("extrabotany:");
            assertTrue(usesSupportedModMaterial,
                "Every cloak recipe must use a material from Dungeons & Combat, Eternal Tales, Botania or ExtraBotany: "
                    + entry.getKey());
            for (String modId : new String[] {
                "dungeons_and_combat", "eternal_tales", "botania", "extrabotany"
            }) {
                if (json.contains(modId + ":")) {
                    assertTrue(json.contains("\\\"modid\\\": \\\"" + modId + "\\\""),
                        "Missing optional-mod condition for ingredient namespace " + modId + ": " + entry.getKey());
                }
            }
        }
    }

    @Test
    void capesAndCloaksNamespaceMigrationSupportsBothRegistryNamespaces() {
        assertTrue(CapesAndCloaksCuriosCompat.isSupportedNamespace("capesandcloaks"));
        assertTrue(CapesAndCloaksCuriosCompat.isSupportedNamespace("golgepelerini"));
        assertTrue(!CapesAndCloaksCuriosCompat.isSupportedNamespace("worldsbeyond"));
    }

    @Test
    void botaniaExtraBotanyAndIronSpellsLiningsHaveModelsAndConditionalRecipes() throws Exception {
        assertLiningIntegration("botania_cloak_lining", "botania", "botania:mana_pearl");
        assertLiningIntegration("extrabotany_cloak_lining", "extrabotany", "extrabotany:spirit_fragment");
        assertLiningIntegration("arcane_cloak_lining", "irons_spellbooks", "irons_spellbooks:magic_cloth");
        assertLiningIntegration("crimson_cloak_lining", "dungeons_and_combat", "dungeons_and_combat:crimson_ingot");
        assertLiningIntegration("ebony_cloak_lining", "dungeons_and_combat", "dungeons_and_combat:ebony_ingot");
        assertLiningIntegration("pyronzyte_cloak_lining", "eternal_tales", "eternal_tales:flame_sphere");
        assertLiningIntegration("gaia_cloak_lining", "botania", "botania:gaia_ingot");
        assertLiningIntegration("sanguine_cloak_lining", "irons_spellbooks", "irons_spellbooks:blood_rune");
        assertLiningIntegration("frostbound_cloak_lining", "irons_spellbooks", "irons_spellbooks:ice_rune");
        assertLiningIntegration("pyrebound_cloak_lining", "irons_spellbooks", "irons_spellbooks:fire_rune");
        assertLiningIntegration("eldritch_cloak_lining", "irons_spellbooks", "irons_spellbooks:eldritch_manuscript");
        assertLiningIntegration("elementium_cloak_lining", "botania", "botania:elementium_ingot");
        assertLiningIntegration("shadowium_cloak_lining", "extrabotany", "extrabotany:shadowium_ingot");

        String arcaneRecipe = Files.readString(Path.of(
            "src/main/resources/data/worldsbeyond/recipes/arcane_cloak_lining.json"));
        assertTrue(arcaneRecipe.contains("irons_spellbooks:arcane_essence"),
            "Arcane lining must use Arcane Essence as well as Arcane Cloth.");
        String sanguineRecipe = Files.readString(Path.of(
            "src/main/resources/data/worldsbeyond/recipes/sanguine_cloak_lining.json"));
        assertTrue(sanguineRecipe.contains("irons_spellbooks:arcane_ingot")
            && sanguineRecipe.contains("irons_spellbooks:arcane_essence"),
            "Sanguine lining must use the Arcane Ingot and Arcane Essence progression.");
    }

    @Test
    void dragonScaleLiningsUseMatchingIceAndFireScalesInsteadOfRegularCloth() throws Exception {
        String[] dragonTypes = {
            "red", "bronze", "gray", "green", "blue", "white",
            "sapphire", "silver", "electric", "amethyst", "copper", "black"
        };
        for (String type : dragonTypes) {
            String id = "dragon_" + type + "_cloak_lining";
            Path recipe = Path.of("src/main/resources/data/worldsbeyond/recipes", id + ".json");
            Path model = Path.of("src/main/resources/assets/worldsbeyond/models/item", id + ".json");
            assertTrue(Files.isRegularFile(recipe), "Missing dragon-scale recipe: " + id);
            assertTrue(Files.isRegularFile(model), "Missing dragon-scale model: " + id);
            String json = Files.readString(recipe);
            JsonParser.parseString(json);
            assertTrue(json.contains("iceandfire") && json.contains("forge:mod_loaded"), "Recipe must be conditional on Ice and Fire.");
            boolean hasMatchingScales = type.equals("amethyst")
                ? json.contains("iceandfire:dragonscales_amethyst")
                    || json.contains("iceandfire:dragonscales_amythest")
                : json.contains("iceandfire:dragonscales_" + type);
            assertTrue(hasMatchingScales,
                "The lining itself must use matching dragon scales: " + type);
            assertTrue(!json.contains("weaversparadise:") && !json.contains("silk_cloth"),
                "Dragon-scale linings must not require ordinary cloth: " + type);
            assertTrue(json.contains("minecraft:leather") && json.contains("minecraft:string"),
                "Scale plates need a flexible backing and stitching: " + type);
        }
    }

    @Test
    void allThirtyThreeLiningsHaveRegistryEntriesGeneratedTexturesAndBothLocales() throws Exception {
        String itemRegistry = Files.readString(Path.of(
            "src/main/java/com/worldsbeyond/core/WorldsBeyondItems.java"));
        String textureBuild = Files.readString(Path.of("build.gradle"));
        String ru = Files.readString(Path.of("src/main/resources/assets/worldsbeyond/lang/ru_ru.json"));
        String en = Files.readString(Path.of("src/main/resources/assets/worldsbeyond/lang/en_us.json"));

        String[] ids = {
            "cotton", "wool", "silk", "cursed", "tidal", "storm", "verdant", "ichor",
            "botania", "extrabotany", "arcane", "crimson", "ebony", "pyronzyte", "gaia",
            "sanguine", "frostbound", "pyrebound", "eldritch", "elementium", "shadowium",
            "dragon_red", "dragon_bronze", "dragon_gray", "dragon_green", "dragon_blue",
            "dragon_white", "dragon_sapphire", "dragon_silver", "dragon_electric",
            "dragon_amethyst", "dragon_copper", "dragon_black"
        };
        assertEquals(33, ids.length);
        for (String id : ids) {
            String itemId = id + "_cloak_lining";
            String registryId = id.toUpperCase(java.util.Locale.ROOT) + "_CLOAK_LINING";
            assertTrue(itemRegistry.contains(registryId), "Missing item registration: " + itemId);
            assertTrue(textureBuild.contains("'" + itemId + "'"),
                "Missing generated texture registration: " + itemId);
            assertTrue(ru.contains("\\\"item.worldsbeyond." + itemId + "\\\""),
                "Missing Russian item name: " + itemId);
            assertTrue(en.contains("\\\"item.worldsbeyond." + itemId + "\\\""),
                "Missing English item name: " + itemId);

            Path recipePath = Path.of("src/main/resources/data/worldsbeyond/recipes", itemId + ".json");
            Path modelPath = Path.of("src/main/resources/assets/worldsbeyond/models/item", itemId + ".json");
            assertTrue(Files.isRegularFile(recipePath), "Missing lining recipe: " + itemId);
            assertTrue(Files.isRegularFile(modelPath), "Missing lining item model: " + itemId);
            String recipeJson = Files.readString(recipePath);
            JsonParser.parseString(recipeJson);
            assertTrue(recipeJson.contains("worldsbeyond:" + itemId),
                "Lining recipe output mismatch: " + itemId);
        }
    }

    @Test
    void stationHasASeparateSewingModeAndDynamicLiningApplicationRecipe() throws Exception {
        Path recipe = Path.of("src/main/resources/data/worldsbeyond/recipes/cloak_lining_application.json");
        Path stationEvents = Path.of("src/main/java/com/worldsbeyond/core/CloakSewingStationEvents.java");
        Path application = Path.of("src/main/java/com/worldsbeyond/core/CloakLiningApplicationRecipe.java");

        assertTrue(Files.isRegularFile(recipe), "Missing dynamic cloak-lining application recipe.");
        assertTrue(Files.readString(recipe).contains("worldsbeyond:cloak_lining_application"));
        Path removalRecipe = Path.of("src/main/resources/data/worldsbeyond/recipes/cloak_lining_removal.json");
        Path removalSource = Path.of("src/main/java/com/worldsbeyond/core/CloakLiningRemovalRecipe.java");
        assertTrue(Files.isRegularFile(removalRecipe), "Missing reversible lining removal recipe.");
        assertTrue(Files.readString(removalRecipe).contains("worldsbeyond:cloak_lining_removal"));
        String removalJava = Files.readString(removalSource);
        assertTrue(removalJava.contains("getRemainingItems"),
            "The removed lining must return to the player instead of being destroyed.");
        assertTrue(removalJava.contains("CloakLiningQuality.qualityFromData(data)"),
            "Recovered linings must keep their original quality, including migrated save data.");

        String stationSource = Files.readString(stationEvents);
        assertTrue(stationSource.contains("clothcrafting_station") && stationSource.contains("isShiftKeyDown"),
            "Sneak-right-click must target the original Weavers Paradise station.");
        assertTrue(Files.isRegularFile(Path.of("src/main/java/com/worldsbeyond/core/CloakSewingMenu.java")),
            "The sewing grid must stay open when bound to the Weavers Paradise station.");
        String applicationSource = Files.readString(application);
        assertTrue(applicationSource.contains("CloakSewingMenu.isSewingGrid(inventory)"),
            "Lining application must not be craftable in a vanilla crafting table.");
        assertTrue(removalJava.contains("CloakSewingMenu.isSewingGrid(inventory)"),
            "Lining removal must be restricted to the same sewing station.");
        assertTrue(applicationSource.contains("CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak"));
        assertTrue(applicationSource.contains("inputs.cloak().copyWithCount(1)"),
            "Applying a lining must preserve the exact cloak item and its existing NBT.");
        assertTrue(applicationSource.contains("CloakLiningQuality.readStoredQuality"));
        assertTrue(applicationSource.contains("getRemainingItems")
            && applicationSource.contains("CloakLiningQuality.qualityFromData(oldData)"),
            "Replacing a lining must return the old lining with its quality.");
        assertTrue(removalJava.contains("setDamageValue"),
            "Removing a lining must consume one shears durability.");
    }

    private static void assertLiningIntegration(String id, String modId, String material) throws Exception {
        Path recipe = Path.of("src/main/resources/data/worldsbeyond/recipes", id + ".json");
        Path model = Path.of("src/main/resources/assets/worldsbeyond/models/item", id + ".json");

        assertTrue(Files.isRegularFile(recipe), "Missing lining recipe: " + id);
        assertTrue(Files.isRegularFile(model), "Missing lining item model: " + id);

        String recipeJson = Files.readString(recipe);
        JsonParser.parseString(recipeJson);
        assertTrue(recipeJson.contains("\\\"modid\\\": \\\"" + modId + "\\\""));
        assertTrue(recipeJson.contains(material));
        assertTrue(recipeJson.contains("worldsbeyond:" + id));
    }
}
