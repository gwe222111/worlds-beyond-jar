package com.worldsbeyond.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class WeaponDurabilitySystemTest {
    @Test
    void registersFortyFourSheathMaterialsIncludingTwentyModThemedVariants() {
        assertEquals(44, WeaponDurabilitySystem.materialCount());
        assertEquals("irons_spellbooks:fire_spell_power",
            WeaponDurabilitySystem.SheathMaterial.SPELL_FIRE.magicAttributeId());
        assertEquals("irons_spellbooks:eldritch_spell_power",
            WeaponDurabilitySystem.SheathMaterial.SPELL_ELDRITCH.magicAttributeId());
        assertEquals("irons_spellbooks:max_mana",
            WeaponDurabilitySystem.SheathMaterial.EXTRABOTANY_ORICHALCOS.magicAttributeId());
        assertEquals("irons_spellbooks:cast_time_reduction",
            WeaponDurabilitySystem.SheathMaterial.EXTRABOTANY_PHOTONIUM.magicAttributeId());
        assertTrue(WeaponDurabilitySystem.SheathMaterial.EXTRABOTANY_PHOTONIUM.additiveMagicBonus());
        for (WeaponDurabilitySystem.SheathMaterial material : WeaponDurabilitySystem.SheathMaterial.values()) {
            assertTrue(material.extraWearMultiplier() >= 0.0F
                && material.extraWearMultiplier() <= 1.0F);
            assertTrue(material.moduleCapacity() >= 1 && material.moduleCapacity() <= 3);
        }
    }


    @Test
    void exposesEveryWeaponMaterialSheathAndThePaperSheathToTheCuriosBackSlot() throws Exception {
        String tag = java.nio.file.Files.readString(
            java.nio.file.Path.of("src/main/resources/data/curios/tags/items/back.json"));
        assertFalse(tag.contains("\"worldsbeyond:weapon_sheath\""),
            "The generic non-material sheath must not be registered in Curios.");
        for (WeaponDurabilitySystem.WeaponType weapon : WeaponDurabilitySystem.WeaponType.values()) {
            for (WeaponDurabilitySystem.SheathMaterial material : WeaponDurabilitySystem.SheathMaterial.values()) {
                String itemId = "worldsbeyond:weapon_sheath_" + weapon.id() + "_" + material.id();
                assertTrue(tag.contains(itemId), itemId);
            }
        }
        assertTrue(tag.contains("worldsbeyond:paper_weapon_sheath"));
        assertEquals(1452, WeaponDurabilitySystem.permanentSheathVariantCount());
        assertEquals(1453, tag.split("worldsbeyond:").length - 1);
    }

    @Test
    void materialQualityControlsFourPotionCellCapacityFromSixteenToSixtyFour() {
        assertEquals(16, WeaponDurabilitySystem.SheathMaterial.RAW_HIDE.potionStackCapacityPerSlot());
        assertEquals(64, WeaponDurabilitySystem.SheathMaterial.EXTRABOTANY_ORICHALCOS.potionStackCapacityPerSlot());
        for (WeaponDurabilitySystem.SheathMaterial material : WeaponDurabilitySystem.SheathMaterial.values()) {
            assertTrue(material.potionStackCapacityPerSlot() >= 16
                && material.potionStackCapacityPerSlot() <= 64, material.id());
        }
    }

    @Test
    void everyCraftedSheathRequiresAClothInsertAndCanBeReplaced() throws Exception {
        String generator = java.nio.file.Files.readString(
            java.nio.file.Path.of("tools/generate_weapon_sheaths.py"));
        assertTrue(generator.contains("\"type\": \"worldsbeyond:weapon_sheath_crafting\""));
        assertTrue(generator.contains("weapon_sheath_crafting_{material_id}.json"));
        assertTrue(generator.contains("ingredient_ids = [ingredient for _, ingredient in MATERIALS]"));
        assertTrue(generator.contains("weaversparadise"));
        String craftingImplementation = java.nio.file.Files.readString(
            java.nio.file.Path.of("src/main/java/com/worldsbeyond/core/WeaponSheathCraftingRecipe.java"));
        assertTrue(craftingImplementation.contains("WeaponDurabilitySystem.typeFor(weaponId.toString())"));
        assertTrue(craftingImplementation.contains("remaining.set(inputs.weaponSlot(), inputs.weapon().copyWithCount(1))"));
        String recipe = java.nio.file.Files.readString(
            java.nio.file.Path.of("src/main/resources/data/worldsbeyond/recipes/sheath_fabric_replacement.json"));
        assertTrue(recipe.contains("worldsbeyond:sheath_fabric_replacement"));
        String implementation = java.nio.file.Files.readString(
            java.nio.file.Path.of("src/main/java/com/worldsbeyond/core/SheathFabricReplacementRecipe.java"));
        assertTrue(implementation.contains("WeaponSheathItem.setFabricDirt(result, 0)"));
        assertTrue(implementation.contains("result = sheath.copyWithCount(1)"));
    }

    @Test
    void everyWeaponCategoryReceivesASeparateSheathFamily() throws Exception {
        String generator = java.nio.file.Files.readString(
            java.nio.file.Path.of("tools/generate_weapon_sheaths.py"));
        assertTrue(generator.contains("for weapon_id, _ in WEAPON_TYPES:"));
        assertTrue(generator.contains("for material_id, ingredient in MATERIALS:"));
        assertTrue(generator.contains("weapon_sheath_{weapon_id}_{material_id}"));
        assertTrue(generator.contains("len(ingredient_ids) != len(set(ingredient_ids))"));
        assertTrue(generator.contains("paper_wrap_pixels()"));
        assertTrue(generator.contains("TEXTURE_SIZE = 64"));
        assertTrue(generator.contains("def _profile_for(weapon_id):"));
        assertTrue(generator.contains("def _pattern_stamps(pixels, weapon_id, base):"));
        assertTrue(generator.contains("def _draw_polearm_head_cover(pixels, weapon_id, rgb):"));
        assertTrue(generator.contains("struct.pack(\">2I5B\", width, height"));
        assertTrue(generator.contains("_soft_shadow(pixels, mask"));
        assertTrue(generator.contains("textures / f\"{item_id}.png\""));
        assertTrue(generator.contains("crafting_shapeless"));
        assertEquals(33, WeaponDurabilitySystem.weaponTypeCount());
        assertEquals(44, WeaponDurabilitySystem.materialCount());
        assertEquals(1452, WeaponDurabilitySystem.permanentSheathVariantCount());
    }

    @Test
    void generatedWeaponSheathTexturesAre64PixelsAndIncludeSoftTransparency() throws Exception {
        String[] textureIds = {
            "weapon_sheath_dagger_extrabotany_orichalcos",
            "weapon_sheath_crossbow_spell_ice",
            "weapon_sheath_chakram_dac_cursed_silk",
            "paper_weapon_sheath"
        };
        for (String id : textureIds) {
            java.nio.file.Path texturePath = java.nio.file.Path.of(
                "build/generated/weapon-sheaths/assets/worldsbeyond/textures/item/" + id + ".png");
            byte[] png = java.nio.file.Files.readAllBytes(texturePath);
            byte[] signature = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
            assertTrue(png.length > 64, id + " PNG is unexpectedly small");
            for (int i = 0; i < signature.length; i++) {
                assertEquals(signature[i], png[i], id + " PNG signature byte " + i);
            }
            java.nio.ByteBuffer header = java.nio.ByteBuffer.wrap(png);
            assertEquals(64, header.getInt(16), id + " width");
            assertEquals(64, header.getInt(20), id + " height");

            // Parse PNG chunks and inflate IDAT directly; this also checks the PNG data stream
            // without relying on optional desktop ImageIO plugins in a headless CI worker.
            java.io.ByteArrayOutputStream compressed = new java.io.ByteArrayOutputStream();
            int offset = 8;
            while (offset + 12 <= png.length) {
                int length = java.nio.ByteBuffer.wrap(png, offset, 4).getInt();
                assertTrue(length >= 0 && offset + 12L + length <= png.length,
                    id + " contains an invalid PNG chunk length");
                String chunkType = new String(png, offset + 4, 4,
                    java.nio.charset.StandardCharsets.US_ASCII);
                if ("IDAT".equals(chunkType)) {
                    compressed.write(png, offset + 8, length);
                }
                offset += length + 12;
                if ("IEND".equals(chunkType)) break;
            }
            byte[] scanlines;
            try (java.util.zip.InflaterInputStream inflater =
                     new java.util.zip.InflaterInputStream(
                         new java.io.ByteArrayInputStream(compressed.toByteArray()))) {
                scanlines = inflater.readAllBytes();
            }
            int bytesPerScanline = 1 + 64 * 4;
            assertEquals(64 * bytesPerScanline, scanlines.length, id + " decompressed data length");
            int partialAlpha = 0;
            int transparent = 0;
            for (int y = 0; y < 64; y++) {
                int row = y * bytesPerScanline;
                assertEquals(0, scanlines[row], id + " should use the PNG None row filter");
                for (int x = 0; x < 64; x++) {
                    int alpha = scanlines[row + 1 + x * 4 + 3] & 0xFF;
                    if (alpha > 0 && alpha < 255) partialAlpha++;
                    if (alpha == 0) transparent++;
                }
            }
            assertTrue(partialAlpha > 0, id + " has no soft shadow pixels");
            assertTrue(transparent > 0, id + " must keep a transparent background");
        }
    }

    @Test
    void weaversParadiseFabricQualitySlowsClothDirtAndAcceptsAllFourTextiles() {
        assertEquals(1, WeaponDurabilitySystem.fabricDaysPerDirtPoint(0));
        assertEquals(1, WeaponDurabilitySystem.fabricDaysPerDirtPoint(4));
        assertEquals(2, WeaponDurabilitySystem.fabricDaysPerDirtPoint(5));
        assertEquals(2, WeaponDurabilitySystem.fabricDaysPerDirtPoint(9));
        assertEquals(3, WeaponDurabilitySystem.fabricDaysPerDirtPoint(10));
        assertTrue(WeaponDurabilitySystem.validFabricType("cotton_cloth"));
        assertTrue(WeaponDurabilitySystem.validFabricType("silk_cloth"));
        assertTrue(WeaponDurabilitySystem.validFabricType("wool_cloth"));
        assertTrue(WeaponDurabilitySystem.validFabricType("jeans_cloth"));
        assertFalse(WeaponDurabilitySystem.validFabricType("white_wool"));
    }

    @Test
    void dirtIncreasesCombatWearAndACompletelyDirtyFabricCannotClean() {
        assertEquals(1.0F, WeaponDurabilitySystem.combatDirtWearMultiplier(0), 0.0001F);
        assertEquals(1.375F, WeaponDurabilitySystem.combatDirtWearMultiplier(50), 0.0001F);
        assertEquals(1.75F, WeaponDurabilitySystem.combatDirtWearMultiplier(100), 0.0001F);
        assertTrue(WeaponDurabilitySystem.canFabricClean(99));
        assertFalse(WeaponDurabilitySystem.canFabricClean(100));
        assertEquals(45, WeaponDurabilitySystem.fabricDirtAfterCleaning(20, 100));
        assertEquals(100, WeaponDurabilitySystem.fabricDirtAfterCleaning(90, 100));
        assertEquals(100, WeaponDurabilitySystem.fabricDirtAfterCleaning(100, 100));
    }

    @Test
    void exposedWeaponsAccumulateGrimeAndLoseDurabilityOverTime() {
        assertEquals(1200, WeaponDurabilitySystem.EXPOSURE_DIRT_INTERVAL_TICKS);
        assertEquals(12000, WeaponDurabilitySystem.EXPOSURE_WEAR_INTERVAL_TICKS);
    }

    @Test
    void assignsModuleCapacityBySheathQuality() {
        assertEquals(1, WeaponDurabilitySystem.SheathMaterial.RAW_HIDE.moduleCapacity());
        assertEquals(2, WeaponDurabilitySystem.SheathMaterial.DIAMOND.moduleCapacity());
        assertEquals(3, WeaponDurabilitySystem.SheathMaterial.DRAGON_SCALE.moduleCapacity());
        assertEquals(3, WeaponDurabilitySystem.SheathMaterial.EXTRABOTANY_ORICHALCOS.moduleCapacity());
    }

    @Test
    void specialSheathTypesHaveDistinctAndDocumentedBehaviors() {
        assertEquals(WeaponDurabilitySystem.SpecialSheath.RUNIC,
            WeaponDurabilitySystem.SpecialSheath.byId("runic"));
        assertEquals(WeaponDurabilitySystem.SpecialSheath.CURSED,
            WeaponDurabilitySystem.SpecialSheath.byId("cursed"));
        assertEquals(WeaponDurabilitySystem.SpecialSheath.ROYAL,
            WeaponDurabilitySystem.SpecialSheath.byId("royal"));
        assertTrue(WeaponDurabilitySystem.specialSheathPreventsDirt("runic"));
        assertFalse(WeaponDurabilitySystem.specialSheathPreventsDirt("cursed"));
        assertEquals(64, WeaponDurabilitySystem.royalPotionCapacity(64, "royal"));
        assertEquals(48, WeaponDurabilitySystem.royalPotionCapacity(32, "royal"));
        assertEquals(32, WeaponDurabilitySystem.royalPotionCapacity(32, ""));
        assertTrue(WeaponDurabilitySystem.SpecialSheath.byId("elemental_fire")
            != WeaponDurabilitySystem.SpecialSheath.byId("elemental_ice"));
        assertTrue(WeaponDurabilitySystem.SpecialSheath.byId("elemental_lightning")
            != WeaponDurabilitySystem.SpecialSheath.byId("elemental_nature"));
    }

    @Test
    void sheathReinforcementSlowsStructuralWearAndRepairsNeverExceedFullCondition() {
        float baseWear = WeaponDurabilitySystem.sheathWearPerCombatHit(1.0F, 0, "");
        float reinforcedWear = WeaponDurabilitySystem.sheathWearPerCombatHit(1.0F, 3, "");
        float royalWear = WeaponDurabilitySystem.sheathWearPerCombatHit(1.0F, 0, "royal");
        assertTrue(reinforcedWear < baseWear);
        assertTrue(royalWear < baseWear);
        assertTrue(WeaponDurabilitySystem.effectiveSheathWearMultiplier(0.2F, 3, 0, "royal")
            < WeaponDurabilitySystem.effectiveSheathWearMultiplier(0.2F, 0, 0, ""));
        assertEquals(1.0F,
            WeaponDurabilitySystem.effectiveSheathWearMultiplier(0.1F, 3, 100, "royal"), 0.0001F);
    }

    @Test
    void exposesAllRequestedOptionalModMaterialFamilies() {
        assertEquals("Eternal Tales", WeaponDurabilitySystem.SheathMaterial.ET_PYRONZYTE.sourceMod());
        assertEquals("Dungeons & Combat", WeaponDurabilitySystem.SheathMaterial.DAC_CURSED_SILK.sourceMod());
        assertEquals("Botania", WeaponDurabilitySystem.SheathMaterial.BOTANIA_MANASTEEL.sourceMod());
        assertEquals("ExtraBotany", WeaponDurabilitySystem.SheathMaterial.EXTRABOTANY_PHOTONIUM.sourceMod());
        assertEquals(20, java.util.Arrays.stream(WeaponDurabilitySystem.SheathMaterial.values())
            .filter(material -> !"Worlds Beyond".equals(material.sourceMod()))
            .count());
    }

    @Test
    void generatedExtraBotanySheathRecipesUseCurrentForge1201ItemIds() throws Exception {
        String generator = java.nio.file.Files.readString(
            java.nio.file.Path.of("tools/generate_weapon_sheaths.py"));
        assertTrue(generator.contains("(\"extrabotany_photonium\", \"extrabotany:photonium_ingot\")"));
        assertTrue(generator.contains("(\"extrabotany_orichalcos\", \"extrabotany:orichalcos_ingot\")"));
        assertTrue(!generator.contains("extrabotany:ingotorichalcos"));
    }

    @Test
    void definesAllNineIronSpellbooksSchoolBonuses() {
        WeaponDurabilitySystem.SheathMaterial[] schoolSheaths = {
            WeaponDurabilitySystem.SheathMaterial.SPELL_FIRE,
            WeaponDurabilitySystem.SheathMaterial.SPELL_ICE,
            WeaponDurabilitySystem.SheathMaterial.SPELL_LIGHTNING,
            WeaponDurabilitySystem.SheathMaterial.SPELL_HOLY,
            WeaponDurabilitySystem.SheathMaterial.SPELL_ENDER,
            WeaponDurabilitySystem.SheathMaterial.SPELL_BLOOD,
            WeaponDurabilitySystem.SheathMaterial.SPELL_EVOCATION,
            WeaponDurabilitySystem.SheathMaterial.SPELL_NATURE,
            WeaponDurabilitySystem.SheathMaterial.SPELL_ELDRITCH
        };
        assertEquals(9, schoolSheaths.length);
        for (WeaponDurabilitySystem.SheathMaterial sheath : schoolSheaths) {
            assertTrue(sheath.hasMagicBonus());
            assertTrue(sheath.magicAttributeId().startsWith("irons_spellbooks:"));
            assertEquals(0.07D, sheath.magicBonus(), 0.0001D);
        }
    }

    @Test
    void tracksThirtyThreeDistinctWeaponProfilesAndIndividualSharpeningLimits() {
        assertEquals(33, WeaponDurabilitySystem.weaponTypeCount());
        for (WeaponDurabilitySystem.WeaponType type : WeaponDurabilitySystem.WeaponType.values()) {
            assertTrue(type.sharpeningLimit() >= 4 && type.sharpeningLimit() <= 12);
        }
        assertEquals(10, WeaponDurabilitySystem.sharpeningLimit("simplyswords:rapier"));
        assertEquals(4, WeaponDurabilitySystem.sharpeningLimit("simplyswords:greathammer"));
        assertEquals(12, WeaponDurabilitySystem.sharpeningLimit("simplyswords:dagger"));
    }

    @Test
    void mapsEpicFightAndGenericWeapons() {
        assertEquals(WeaponDurabilitySystem.WeaponType.GREATSWORD,
            WeaponDurabilitySystem.typeFor("epicfight:greatsword"));
        assertEquals(WeaponDurabilitySystem.WeaponType.BATTLEAXE,
            WeaponDurabilitySystem.typeFor("example:battleaxe"));
        assertEquals(WeaponDurabilitySystem.WeaponType.BOW,
            WeaponDurabilitySystem.typeFor("minecraft:bow"));
        assertEquals(WeaponDurabilitySystem.WeaponType.SWORD,
            WeaponDurabilitySystem.typeFor("example:unknown_weapon"));
    }

    @Test
    void appliesEightyFivePercentEffectiveCombatLifetimeReductionBeforeSheathProtection() {
        assertEquals((1.0F / 0.15F) - 1.0F,
            WeaponDurabilitySystem.extraWearForMaterial(1.0F), 0.0001F);
        assertEquals(0.12F * ((1.0F / 0.15F) - 1.0F),
            WeaponDurabilitySystem.extraWearForMaterial(0.12F), 0.0001F);
    }
    @Test
    void materialAwareBackTexturesCoverAllEightRenderStylesAndPaperSheath() throws Exception {
        java.nio.file.Path directory = java.nio.file.Path.of(
            "build/generated/weapon-sheaths/assets/worldsbeyond/textures/entity");
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.list(directory)) {
            assertEquals(353L, files.filter(path -> path.getFileName().toString().endsWith(".png")).count());
        }

        for (String id : new String[] {
            "weapon_sheath_sword_leather",
            "weapon_sheath_greatsword_netherite",
            "weapon_sheath_katana_et_amber",
            "weapon_sheath_dagger_extrabotany_orichalcos",
            "weapon_sheath_polearm_spell_ice",
            "weapon_sheath_trident_prismarine",
            "weapon_sheath_axe_dac_bronze",
            "weapon_sheath_bow_dragon_scale",
            "paper_weapon_sheath"
        }) {
            byte[] png = java.nio.file.Files.readAllBytes(directory.resolve(id + ".png"));
            assertTrue(png.length > 64, id + " PNG is unexpectedly small");
            java.nio.ByteBuffer header = java.nio.ByteBuffer.wrap(png);
            assertEquals(64, header.getInt(16), id + " width");
            assertEquals(64, header.getInt(20), id + " height");
        }

        String rendererRegistration = java.nio.file.Files.readString(
            java.nio.file.Path.of("src/main/java/com/worldsbeyond/client/WeaponSheathClientEvents.java"));
        assertTrue(rendererRegistration.contains("CuriosRendererRegistry.register"));
        assertTrue(rendererRegistration.contains("WEAPON_SHEATHS.values()"));
        assertTrue(rendererRegistration.contains("PAPER_WEAPON_SHEATH"));
    }

    @Test
    void sheathStorageOnlyLocksForARealSerializedItemStack() {
        net.minecraft.nbt.CompoundTag root = new net.minecraft.nbt.CompoundTag();
        assertFalse(WeaponSheathItem.hasStoredWeaponData(root, WeaponSheathItem.STORED_WEAPON_TAG));

        root.put(WeaponSheathItem.STORED_WEAPON_TAG, new net.minecraft.nbt.CompoundTag());
        assertFalse(WeaponSheathItem.hasStoredWeaponData(root, WeaponSheathItem.STORED_WEAPON_TAG));

        net.minecraft.nbt.CompoundTag stored = new net.minecraft.nbt.CompoundTag();
        stored.putString("id", "minecraft:iron_sword");
        net.minecraft.nbt.CompoundTag missingCount = new net.minecraft.nbt.CompoundTag();
        missingCount.put(WeaponSheathItem.STORED_WEAPON_TAG, stored.copy());
        assertFalse(WeaponSheathItem.hasStoredWeaponData(
            missingCount, WeaponSheathItem.STORED_WEAPON_TAG));

        stored.putByte("Count", (byte) 0);
        root.put(WeaponSheathItem.STORED_WEAPON_TAG, stored.copy());
        assertFalse(WeaponSheathItem.hasStoredWeaponData(root, WeaponSheathItem.STORED_WEAPON_TAG));

        stored.putByte("Count", (byte) 1);
        root.put(WeaponSheathItem.STORED_WEAPON_TAG, stored);
        assertTrue(WeaponSheathItem.hasStoredWeaponData(root, WeaponSheathItem.STORED_WEAPON_TAG));
    }

}
