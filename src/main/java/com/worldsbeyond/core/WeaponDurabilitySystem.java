package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** First-stage sheath material, combat wear and sharpening implementation. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WeaponDurabilitySystem {
    private static final String COMBAT_WEAR_REMAINDER = "WorldsBeyondCombatWearRemainder";
    private static final String SHARPEN_COUNT = "WorldsBeyondSharpenCount";
    private static final String WEAPON_DIRT_TAG = "WorldsBeyondWeaponDirt";
    private static final String EXPOSURE_TICKS_TAG = "WorldsBeyondExposureTicks";
    private static final String EXPOSURE_WEAR_TICKS_TAG = "WorldsBeyondExposureWearTicks";
    public static final int EXPOSURE_DIRT_INTERVAL_TICKS = 1200;
    public static final int EXPOSURE_WEAR_INTERVAL_TICKS = 12000;

    private WeaponDurabilitySystem() {}

    /**
     * Values multiply only the additional wear. 1.00 is no protection, 0.12
     * is the highest protection in this first material set.
     */
    public enum SheathMaterial {
        RAW_HIDE("raw_hide", "Необработанная кожа", "Rawhide", 1.00F),
        LEATHER("leather", "Кожа", "Leather", 0.96F),
        TANNED_LEATHER("tanned_leather", "Выделанная кожа", "Tanned Leather", 0.93F),
        STUDDED_LEATHER("studded_leather", "Клёпаная кожа", "Studded Leather", 0.90F),
        WOOL("wool", "Шерстяная подкладка", "Wool Padding", 0.88F),
        CANVAS("canvas", "Парусина", "Canvas", 0.86F),
        REINFORCED_CANVAS("reinforced_canvas", "Усиленная парусина", "Reinforced Canvas", 0.83F),
        COPPER("copper", "Медные пластины", "Copper Plates", 0.80F),
        BRONZE("bronze", "Бронзовые пластины", "Bronze Plates", 0.77F),
        CHAINMAIL("chainmail", "Кольчужное плетение", "Chainmail", 0.74F),
        IRON("iron", "Железные пластины", "Iron Plates", 0.71F),
        GOLD("gold", "Золотое покрытие", "Gold Plating", 0.68F),
        SILVER("silver", "Серебряное покрытие", "Silver Plating", 0.65F),
        STEEL("steel", "Стальная обшивка", "Steel", 0.62F),
        OBSIDIAN("obsidian", "Обсидиановая обшивка", "Obsidian", 0.58F),
        AMETHYST("amethyst", "Аметистовые вставки", "Amethyst", 0.54F),
        PRISMARINE("prismarine", "Призмариновая обшивка", "Prismarine", 0.50F),
        SCUTE("scute", "Панцирные пластины", "Scute", 0.46F),
        PHANTOM("phantom", "Фантомная ткань", "Phantom Membrane", 0.42F),
        QUARTZ("quartz", "Кварцевое покрытие", "Quartz", 0.38F),
        DIAMOND("diamond", "Алмазное усиление", "Diamond", 0.32F),
        NETHERITE("netherite", "Незеритовая обшивка", "Netherite", 0.26F),
        ECHO_CRYSTAL("echo_crystal", "Эхо-кристалл", "Echo Crystal", 0.19F),
        DRAGON_SCALE("dragon_scale", "Драконья чешуя", "Dragon Scale", 0.12F),

        // Eternal Tales materials: higher-tier regional metals and crystals.
        ET_PYRONZYTE("et_pyronzyte", "Пиронзитовые ножны", "Pyronzyte", 0.18F, "Eternal Tales"),
        ET_AMBER("et_amber", "Янтарные ножны", "Amber", 0.24F, "Eternal Tales"),
        ET_ANCIENZYTE("et_ancienzyte", "Ножны из аньенцита", "Ancienzyte", 0.22F, "Eternal Tales"),
        ET_BASALT_FIBER("et_basalt_fiber", "Ножны из базальтового волокна", "Basalt Fiber", 0.16F, "Eternal Tales"),

        // Dungeons & Combat materials and faction craftwork.
        DAC_BRONZE("dac_bronze", "Бронзовые боевые ножны", "Dungeons & Combat Bronze", 0.40F, "Dungeons & Combat"),
        DAC_CURSED_SILK("dac_cursed_silk", "Ножны из проклятого шёлка", "Cursed Silk", 0.34F, "Dungeons & Combat"),
        DAC_CRIMSON("dac_crimson", "Багровые ножны", "Crimson", 0.25F, "Dungeons & Combat"),

        // Nine Iron's Spells 'n Spellbooks school focuses.
        SPELL_FIRE("spell_fire", "Пламенные ножны", "Fire Focus", 0.16F, "Iron's Spellbooks",
            "irons_spellbooks:fire_spell_power", 0.07D, false, "+7% силы заклинаний школы Огня"),
        SPELL_ICE("spell_ice", "Ледяные ножны", "Ice Focus", 0.16F, "Iron's Spellbooks",
            "irons_spellbooks:ice_spell_power", 0.07D, false, "+7% силы заклинаний школы Льда"),
        SPELL_LIGHTNING("spell_lightning", "Грозовые ножны", "Lightning Focus", 0.15F, "Iron's Spellbooks",
            "irons_spellbooks:lightning_spell_power", 0.07D, false, "+7% силы заклинаний школы Молнии"),
        SPELL_HOLY("spell_holy", "Священные ножны", "Holy Focus", 0.15F, "Iron's Spellbooks",
            "irons_spellbooks:holy_spell_power", 0.07D, false, "+7% силы заклинаний школы Святости"),
        SPELL_ENDER("spell_ender", "Эндерские ножны", "Ender Focus", 0.14F, "Iron's Spellbooks",
            "irons_spellbooks:ender_spell_power", 0.07D, false, "+7% силы заклинаний школы Эндера"),
        SPELL_BLOOD("spell_blood", "Кровавые ножны", "Blood Focus", 0.15F, "Iron's Spellbooks",
            "irons_spellbooks:blood_spell_power", 0.07D, false, "+7% силы заклинаний школы Крови"),
        SPELL_EVOCATION("spell_evocation", "Ножны призыва", "Evocation Focus", 0.14F, "Iron's Spellbooks",
            "irons_spellbooks:evocation_spell_power", 0.07D, false, "+7% силы заклинаний школы Призыва"),
        SPELL_NATURE("spell_nature", "Природные ножны", "Nature Focus", 0.13F, "Iron's Spellbooks",
            "irons_spellbooks:nature_spell_power", 0.07D, false, "+7% силы заклинаний школы Природы"),
        SPELL_ELDRITCH("spell_eldritch", "Эльдрические ножны", "Eldritch Focus", 0.11F, "Iron's Spellbooks",
            "irons_spellbooks:eldritch_spell_power", 0.07D, false, "+7% силы заклинаний школы Древней магии"),

        // Botania and ExtraBotany: mana and relic affinities, not fictional spell schools.
        BOTANIA_MANASTEEL("botania_manasteel", "Ножны из манастали", "Manasteel", 0.14F, "Botania",
            "irons_spellbooks:mana_regen", 0.10D, true, "+0.10 восстановления маны Iron's Spellbooks"),
        BOTANIA_TERRASTEEL("botania_terrasteel", "Ножны из террастали", "Terrasteel", 0.10F, "Botania",
            "irons_spellbooks:spell_power", 0.04D, false, "+4% общей силы заклинаний Iron's Spellbooks"),
        EXTRABOTANY_PHOTONIUM("extrabotany_photonium", "Фотониевые ножны", "Photonium", 0.09F, "ExtraBotany",
            "irons_spellbooks:cast_time_reduction", 0.05D, true, "+5% сокращения времени применения заклинаний"),
        EXTRABOTANY_ORICHALCOS("extrabotany_orichalcos", "Ножны из орихалкоса", "Orichalcos", 0.08F, "ExtraBotany",
            "irons_spellbooks:max_mana", 50.0D, true, "+50 к максимальному запасу маны Iron's Spellbooks");

        private final String id;
        private final String russianName;
        private final String englishName;
        private final float extraWearMultiplier;
        private final String sourceMod;
        private final String magicAttributeId;
        private final double magicBonus;
        private final boolean additiveMagicBonus;
        private final String magicBonusDescription;

        SheathMaterial(String id, String russianName, String englishName, float extraWearMultiplier) {
            this(id, russianName, englishName, extraWearMultiplier, "Worlds Beyond");
        }

        SheathMaterial(String id, String russianName, String englishName,
                      float extraWearMultiplier, String sourceMod) {
            this(id, russianName, englishName, extraWearMultiplier, sourceMod, null, 0.0D, false, null);
        }

        SheathMaterial(String id, String russianName, String englishName,
                      float extraWearMultiplier, String sourceMod, String magicAttributeId,
                      double magicBonus, boolean additiveMagicBonus, String magicBonusDescription) {
            this.id = id;
            this.russianName = russianName;
            this.englishName = englishName;
            this.extraWearMultiplier = extraWearMultiplier;
            this.sourceMod = sourceMod;
            this.magicAttributeId = magicAttributeId;
            this.magicBonus = magicBonus;
            this.additiveMagicBonus = additiveMagicBonus;
            this.magicBonusDescription = magicBonusDescription;
        }

        public String id() { return id; }
        public String displayName() { return russianName; }
        public String englishName() { return englishName; }
        public float extraWearMultiplier() { return extraWearMultiplier; }
        public String sourceMod() { return sourceMod; }
        public String magicAttributeId() { return magicAttributeId; }
        public double magicBonus() { return magicBonus; }
        public boolean additiveMagicBonus() { return additiveMagicBonus; }
        public String magicBonusDescription() { return magicBonusDescription; }
        public boolean hasMagicBonus() { return magicAttributeId != null && magicBonus != 0.0D; }
        public int moduleCapacity() {
            if (extraWearMultiplier <= 0.20F) return 3;
            if (extraWearMultiplier <= 0.55F) return 2;
            return 1;
        }
        public int extraWearReductionPercent() {
            return Math.round((1.0F - extraWearMultiplier) * 100.0F);
        }

        /** Four potion compartments; the best sheath materials hold up to 64 per cell. */
        public int potionStackCapacityPerSlot() {
            double progress = (1.0D - extraWearMultiplier) / 0.92D;
            return 16 + (int) Math.round(Math.max(0.0D, Math.min(1.0D, progress)) * 48.0D);
        }

        public static SheathMaterial byId(String id) {
            return Arrays.stream(values())
                .filter(material -> material.id.equalsIgnoreCase(id))
                .findFirst()
                .orElse(LEATHER);
        }
    }

    /** Profiles for the 15 Simply Swords archetypes, its Hammer/Dagger families and 16 Epic Fight families. */
    public enum WeaponType {
        LONGSWORD(7, "longsword", "long_sword"),
        KATANA(7, "katana", "uchigatana", "odachi", "tachi"),
        RAPIER(10, "rapier"),
        CUTLASS(9, "cutlass"),
        SAI(9, "sai"),
        TWINBLADE(6, "twinblade", "twin_blade"),
        WARGLAIVE(6, "warglaive", "war_glaive"),
        CHAKRAM(12, "chakram"),
        CLAYMORE(5, "claymore"),
        GREATHAMMER(4, "greathammer", "great_hammer"),
        GREATAXE(5, "greataxe", "great_axe"),
        HALBERD(4, "halberd"),
        SPEAR(9, "spear"),
        GLAIVE(6, "glaive"),
        SCYTHE(5, "scythe"),
        HAMMER(6, "hammer"),
        DAGGER(12, "dagger"),
        GREATSWORD(5, "greatsword", "great_sword", "zweihander"),
        BATTLEAXE(5, "battleaxe", "battle_axe"),
        MACE(7, "mace"),
        WARHAMMER(4, "warhammer", "war_hammer"),
        STAFF(10, "staff", "magic_stick"),
        CROSSBOW(8, "crossbow"),
        BOW(9, "bow"),
        TRIDENT(7, "trident"),
        FIST(12, "fist", "gauntlet", "knuckle"),
        LANCE(5, "lance"),
        PIKE(6, "pike"),
        FLAIL(6, "flail"),
        WHIP(10, "whip"),
        KNIFE(12, "knife", "kunai"),
        AXE(6, "axe", "hatchet"),
        SWORD(8, "sword", "blade");

        private final int sharpeningLimit;
        private final String[] registryFragments;

        WeaponType(int sharpeningLimit, String... registryFragments) {
            this.sharpeningLimit = sharpeningLimit;
            this.registryFragments = registryFragments;
        }

        public int sharpeningLimit() { return sharpeningLimit; }
        public String id() { return name().toLowerCase(Locale.ROOT); }

        private boolean matches(String path) {
            return Arrays.stream(registryFragments).anyMatch(path::contains);
        }
    }

    /** Specializations live in NBT on the original sheath variants, preserving the full 33×44 matrix. */
    public enum SpecialSheath {
        NONE("", "Обычные", "Без дополнительного эффекта"),
        RUNIC("runic", "Рунные", "Защищают оружие от накопления грязи"),
        CURSED("cursed", "Проклятые", "Сила I и Голод I, пока ножны надеты"),
        ROYAL("royal", "Королевские", "На 25% меньше дополнительного износа оружия и +16 к вместимости ячейки"),
        ELEMENTAL_FIRE("elemental_fire", "Стихийные: огонь", "Поджигают цель при попадании"),
        ELEMENTAL_ICE("elemental_ice", "Стихийные: лёд", "Замедляют цель при попадании"),
        ELEMENTAL_LIGHTNING("elemental_lightning", "Стихийные: молния", "Подсвечивают цель при попадании"),
        ELEMENTAL_NATURE("elemental_nature", "Стихийные: природа", "Отравляют цель при попадании");

        private final String id;
        private final String displayName;
        private final String description;

        SpecialSheath(String id, String displayName, String description) {
            this.id = id;
            this.displayName = displayName;
            this.description = description;
        }

        public String id() { return id; }
        public String displayName() { return displayName; }
        public String description() { return description; }

        public static SpecialSheath byId(String id) {
            return Arrays.stream(values())
                .filter(type -> type.id.equalsIgnoreCase(id == null ? "" : id))
                .findFirst().orElse(NONE);
        }
    }

    /** Structural sheath wear per successful weapon hit. Better materials and upgrades last longer. */
    public static float sheathWearPerCombatHit(float materialWearMultiplier, int upgradeLevel,
                                                String specialSheathId) {
        float material = Math.max(0.0F, Math.min(1.0F, materialWearMultiplier));
        int level = Math.max(0, Math.min(3, upgradeLevel));
        float wear = 0.40F + 0.60F * material;
        wear *= 1.0F - 0.12F * level;
        if (SpecialSheath.byId(specialSheathId) == SpecialSheath.ROYAL) wear *= 0.85F;
        return Math.max(0.10F, wear);
    }

    /** A sheath at 100 wear no longer protects weapon durability. */
    public static float effectiveSheathWearMultiplier(float materialWearMultiplier, int upgradeLevel,
                                                       int sheathWear, String specialSheathId) {
        int condition = Math.max(0, Math.min(100, sheathWear));
        if (condition >= 100) return 1.0F;
        int level = Math.max(0, Math.min(3, upgradeLevel));
        float multiplier = Math.max(0.0F, Math.min(1.0F, materialWearMultiplier));
        multiplier *= 1.0F + condition / 100.0F;
        multiplier *= 1.0F - 0.10F * level;
        if (SpecialSheath.byId(specialSheathId) == SpecialSheath.ROYAL) multiplier *= 0.75F;
        return Math.max(0.0F, Math.min(1.0F, multiplier));
    }

    public static int royalPotionCapacity(int baseCapacity, String specialSheathId) {
        int base = Math.max(0, Math.min(64, baseCapacity));
        return SpecialSheath.byId(specialSheathId) == SpecialSheath.ROYAL
            ? Math.min(64, base + 16) : base;
    }

    public static boolean specialSheathPreventsDirt(String specialSheathId) {
        return SpecialSheath.byId(specialSheathId) == SpecialSheath.RUNIC;
    }

    public static final float EFFECTIVE_DURABILITY_REMAINING = 0.15F;
    /** 6.67 total wear points per hit before sheath mitigation (1 native + 5.67 additional). */
    public static final float EXTRA_WEAR_PER_HIT = (1.0F / EFFECTIVE_DURABILITY_REMAINING) - 1.0F;

    public static WeaponType typeFor(String registryIdOrPath) {
        String path = registryIdOrPath == null ? "" : registryIdOrPath.toLowerCase(Locale.ROOT);
        int separator = path.lastIndexOf(':');
        if (separator >= 0) path = path.substring(separator + 1);
        for (WeaponType type : WeaponType.values()) {
            if (type != WeaponType.SWORD && type != WeaponType.AXE && type.matches(path)) return type;
        }
        if (WeaponType.AXE.matches(path)) return WeaponType.AXE;
        return WeaponType.SWORD;
    }

    public static float extraWearForMaterial(float materialWearMultiplier) {
        float multiplier = Math.max(0.0F, Math.min(1.0F, materialWearMultiplier));
        return EXTRA_WEAR_PER_HIT * multiplier;
    }

    public static int sharpeningLimit(String registryIdOrPath) {
        return typeFor(registryIdOrPath).sharpeningLimit();
    }

    /** Small internal test/accessor methods keep the balancing data independently verifiable. */
    public static int materialCount() { return SheathMaterial.values().length; }
    public static int weaponTypeCount() { return WeaponType.values().length; }
    public static int permanentSheathVariantCount() {
        return materialCount() * weaponTypeCount();
    }

    @SubscribeEvent
    public static void onWeaponHit(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()
            || !(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ItemStack weapon = player.getMainHandItem();
        if (!WeaponSheathService.isWeapon(weapon)) return;

        // A forged magical grip adds a separate magic-damage component on successful hits.
        DungeonsCombatHandleMagic.apply(player, event.getEntity(), weapon, event.getAmount());
        if (!weapon.isDamageableItem()) return;

        float sheathMultiplier = equippedSheathWearMultiplier(player);
        CompoundTag tag = weapon.getOrCreateTag();
        float dirtMultiplier = combatDirtWearMultiplier(getWeaponDirt(weapon));
        float forgedDurability = ForgingQualitySystem.extraWearMultiplier(weapon);
        float accumulated = tag.getFloat(COMBAT_WEAR_REMAINDER)
            + extraWearForMaterial(sheathMultiplier) * dirtMultiplier * forgedDurability;

        int extraDamage = (int) Math.floor(accumulated);
        tag.putFloat(COMBAT_WEAR_REMAINDER, accumulated - extraDamage);
        if (!hasEquippedSpecialSheath(player, SpecialSheath.RUNIC.id())) {
            setWeaponDirt(weapon, getWeaponDirt(weapon) + 1);
        }
        applyElementalSheathEffect(player, event.getEntity());
        wearEquippedSheath(player);
        if (extraDamage > 0) {
            weapon.hurtAndBreak(extraDamage, player,
                entity -> entity.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        }
    }

    /** Dirt worsens the extra combat wear, while a clean weapon receives no penalty. */
    public static int getWeaponDirt(ItemStack weapon) {
        if (weapon == null || weapon.isEmpty() || !weapon.hasTag()) return 0;
        return Math.max(0, Math.min(100, weapon.getTag().getInt(WEAPON_DIRT_TAG)));
    }

    public static void setWeaponDirt(ItemStack weapon, int dirt) {
        if (weapon == null || weapon.isEmpty()) return;
        weapon.getOrCreateTag().putInt(WEAPON_DIRT_TAG, Math.max(0, Math.min(100, dirt)));
    }

    /**
     * The sheath can clean a weapon only while its fabric is not completely dirty.
     * Grime is transferred to the fabric; a saturated Weavers Paradise textile must be replaced.
     */
    public static float combatDirtWearMultiplier(int dirt) {
        int bounded = Math.max(0, Math.min(100, dirt));
        return 1.0F + bounded * 0.0075F;
    }

    /** Weavers Paradise cloth quality 0–10 controls how many in-game days resist one dirt point. */
    public static int fabricDaysPerDirtPoint(int quality) {
        return 1 + Math.max(0, Math.min(10, quality)) / 5;
    }

    /** Pure textile-ID validation kept outside Item subclasses so unit tests need no Minecraft bootstrap. */
    public static boolean validFabricType(String fabricType) {
        return "cotton_cloth".equals(fabricType) || "silk_cloth".equals(fabricType)
            || "wool_cloth".equals(fabricType) || "jeans_cloth".equals(fabricType);
    }

    public static boolean canFabricClean(int fabricDirt) {
        return Math.max(0, Math.min(100, fabricDirt)) < 100;
    }

    public static int fabricDirtAfterCleaning(int fabricDirt, int weaponDirt) {
        int current = Math.max(0, Math.min(100, fabricDirt));
        int dirt = Math.max(0, Math.min(100, weaponDirt));
        if (dirt == 0 || current >= 100) return current;
        return Math.min(100, current + Math.max(5, (dirt + 3) / 4));
    }

    public static boolean cleanWeaponWithFabric(ItemStack weapon, ItemStack sheath) {
        int weaponDirt = getWeaponDirt(weapon);
        int fabricDirt = WeaponSheathItem.fabricDirt(sheath);
        if (weaponDirt <= 0) return false;
        if (specialSheathPreventsDirt(WeaponSheathItem.specialType(sheath))) {
            setWeaponDirt(weapon, 0);
            return true;
        }
        if (!canFabricClean(fabricDirt)) return false;
        setWeaponDirt(weapon, 0);
        WeaponSheathItem.setFabricDirt(sheath, fabricDirtAfterCleaning(fabricDirt, weaponDirt));
        return true;
    }

    /** Copy the actual Weavers Paradise cloth type and quality into a newly crafted sheath. */
    @SubscribeEvent
    public static void captureWeaversFabricOnCraft(PlayerEvent.ItemCraftedEvent event) {
        ItemStack crafted = event.getCrafting();
        if (crafted.isEmpty() || !(crafted.getItem() instanceof WeaponSheathItem)) return;

        net.minecraft.world.Container grid = event.getInventory();
        for (int slot = 0; slot < grid.getContainerSize(); slot++) {
            ItemStack ingredient = grid.getItem(slot);
            if (ingredient.isEmpty()) continue;
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(ingredient.getItem());
            if (id == null || !"weaversparadise".equals(id.getNamespace())
                || !validFabricType(id.getPath())) {
                continue;
            }

            int quality = ingredient.hasTag()
                ? Math.max(0, Math.min(10, ingredient.getTag().getInt("quality"))) : 0;
            WeaponSheathItem.setFabricData(crafted, id.getPath(), quality);
            WeaponSheathItem.setFabricDirt(crafted, 0);
            if (event.getEntity() instanceof ServerPlayer player) {
                crafted.getOrCreateTag().putLong(WeaponSheathItem.FABRIC_AGE_DAY_TAG,
                    Math.max(0L, player.level().getDayTime() / 24000L));
            }
            return;
        }
    }

    /** Exposed weapons slowly collect grime and lose durability even outside combat. */
    @SubscribeEvent
    public static void updateUncoveredWeaponExposure(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
            || !(event.player instanceof ServerPlayer player) || player.isCreative()
            || player.tickCount % 20 != 0) {
            return;
        }

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack weapon = player.getInventory().getItem(slot);
            if (!WeaponSheathService.isWeapon(weapon)) continue;

            CompoundTag tag = weapon.getOrCreateTag();
            int exposureTicks = Math.max(0, tag.getInt(EXPOSURE_TICKS_TAG)) + 20;
            while (exposureTicks >= EXPOSURE_DIRT_INTERVAL_TICKS) {
                exposureTicks -= EXPOSURE_DIRT_INTERVAL_TICKS;
                if (!hasEquippedSpecialSheath(player, SpecialSheath.RUNIC.id())) {
                    setWeaponDirt(weapon, getWeaponDirt(weapon) + 1);
                }
            }
            tag.putInt(EXPOSURE_TICKS_TAG, exposureTicks);

            int wearTicks = Math.max(0, tag.getInt(EXPOSURE_WEAR_TICKS_TAG)) + 20;
            int wearInterval = ForgeQualityRules.exposureWearIntervalTicks(
                EXPOSURE_WEAR_INTERVAL_TICKS, ForgingQualitySystem.durabilityRating(weapon));
            while (wearTicks >= wearInterval) {
                wearTicks -= wearInterval;
                if (weapon.isDamageableItem()) {
                    weapon.hurtAndBreak(1, player, entity -> {});
                }
            }
            tag.putInt(EXPOSURE_WEAR_TICKS_TAG, wearTicks);
        }

        ageEquippedSheathFabric(player);
        applyCursedSheathEffects(player);
    }

    /** The cloth insert slowly soils with each in-game day while the sheath is worn. */
    private static void ageEquippedSheathFabric(ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return;
        Optional<SlotResult> found = handler.findFirstCurio(
            stack -> stack.getItem() instanceof WeaponSheathItem sheath && !sheath.isDisposable());
        if (found.isEmpty()) return;

        SlotResult result = found.get();
        ItemStack replacement = result.stack().copy();
        CompoundTag tag = replacement.getOrCreateTag();
        long currentDay = Math.max(0L, player.level().getDayTime() / 24000L);
        if (!tag.contains(WeaponSheathItem.FABRIC_AGE_DAY_TAG)) {
            tag.putLong(WeaponSheathItem.FABRIC_AGE_DAY_TAG, currentDay);
            return;
        }

        long previousDay = tag.getLong(WeaponSheathItem.FABRIC_AGE_DAY_TAG);
        long elapsedDays = Math.max(0L, currentDay - previousDay);
        if (elapsedDays <= 0L) return;
        tag.putLong(WeaponSheathItem.FABRIC_AGE_DAY_TAG, currentDay);

        int interval = fabricDaysPerDirtPoint(WeaponSheathItem.fabricQuality(replacement));
        long accumulatedDays = Math.max(0, tag.getInt(WeaponSheathItem.FABRIC_AGE_PROGRESS_TAG))
            + elapsedDays;
        int dirtGain = (int) Math.min(100L, accumulatedDays / interval);
        tag.putInt(WeaponSheathItem.FABRIC_AGE_PROGRESS_TAG, (int) (accumulatedDays % interval));
        if (dirtGain <= 0) return;

        WeaponSheathItem.setFabricDirt(replacement,
            WeaponSheathItem.fabricDirt(replacement) + dirtGain);
        handler.setEquippedCurio(result.slotContext().identifier(),
            result.slotContext().index(), replacement);
    }

    private static float equippedSheathWearMultiplier(ServerPlayer player) {
        SlotResult found = equippedPermanentSheath(player);
        if (found == null) return 1.0F;
        ItemStack stack = found.stack();
        WeaponSheathItem sheath = (WeaponSheathItem) stack.getItem();
        return effectiveSheathWearMultiplier(sheath.material().extraWearMultiplier(),
            WeaponSheathItem.upgradeLevel(stack), WeaponSheathItem.sheathWear(stack),
            WeaponSheathItem.specialType(stack));
    }

    private static SlotResult equippedPermanentSheath(ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return null;
        return handler.findFirstCurio(
            stack -> stack.getItem() instanceof WeaponSheathItem sheath && !sheath.isDisposable())
            .orElse(null);
    }

    private static boolean hasEquippedSpecialSheath(ServerPlayer player, String specialId) {
        SlotResult found = equippedPermanentSheath(player);
        return found != null && specialId.equals(WeaponSheathItem.specialType(found.stack()));
    }

    /** One strike slowly wears the sheath; fractional wear is preserved on the Curios stack. */
    private static void wearEquippedSheath(ServerPlayer player) {
        SlotResult found = equippedPermanentSheath(player);
        if (found == null) return;
        ItemStack replacement = found.stack().copy();
        int currentWear = WeaponSheathItem.sheathWear(replacement);
        if (currentWear >= 100) return;
        WeaponSheathItem sheath = (WeaponSheathItem) replacement.getItem();
        CompoundTag tag = replacement.getOrCreateTag();
        float accumulated = tag.getFloat(WeaponSheathItem.SHEATH_WEAR_REMAINDER_TAG)
            + sheathWearPerCombatHit(sheath.material().extraWearMultiplier(),
                WeaponSheathItem.upgradeLevel(replacement), WeaponSheathItem.specialType(replacement));
        int wholeWear = (int) Math.floor(accumulated);
        tag.putFloat(WeaponSheathItem.SHEATH_WEAR_REMAINDER_TAG, accumulated - wholeWear);
        if (wholeWear > 0) WeaponSheathItem.setSheathWear(replacement, currentWear + wholeWear);
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler != null) {
            handler.setEquippedCurio(found.slotContext().identifier(),
                found.slotContext().index(), replacement);
        }
    }

    /** Strength I is balanced by Hunger I while a cursed sheath remains equipped. */
    private static void applyCursedSheathEffects(ServerPlayer player) {
        if (!hasEquippedSpecialSheath(player, SpecialSheath.CURSED.id())) return;
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0, true, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 40, 0, true, false, true));
    }

    /** Elemental sheaths add a short effect to a target after a successful hit. */
    private static void applyElementalSheathEffect(ServerPlayer player,
                                                    net.minecraft.world.entity.LivingEntity target) {
        SlotResult found = equippedPermanentSheath(player);
        if (found == null) return;
        switch (SpecialSheath.byId(WeaponSheathItem.specialType(found.stack()))) {
            case ELEMENTAL_FIRE -> target.setSecondsOnFire(3);
            case ELEMENTAL_ICE -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 0));
            case ELEMENTAL_LIGHTNING -> target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0));
            case ELEMENTAL_NATURE -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 50, 0));
            default -> { }
        }
    }

    /**
     * Use the ordinary vanilla grindstone block as the sharpening station.
     * With a damaged weapon in the main hand, right-clicking a grindstone
     * restores it without opening the vanilla disenchanting menu. All other
     * interactions keep the normal Minecraft grindstone behavior.
     */
    @SubscribeEvent
    public static void sharpenAtVanillaGrindstone(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND
            || !event.getLevel().getBlockState(event.getPos()).is(Blocks.GRINDSTONE)) {
            return;
        }

        ItemStack weapon = event.getEntity().getMainHandItem();
        if (!WeaponSheathService.isWeapon(weapon) || !weapon.isDamageableItem()) {
            return;
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getLevel().isClientSide()
            || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        if (weapon.getDamageValue() <= 0) {
            player.sendSystemMessage(Component.literal("Это оружие уже полностью заточено."));
            return;
        }

        ResourceLocation key = ForgeRegistries.ITEMS.getKey(weapon.getItem());
        String path = key == null ? "" : key.getPath();
        WeaponType type = typeFor(path);
        int limit = type.sharpeningLimit();
        CompoundTag tag = weapon.getOrCreateTag();
        int used = tag.getInt(SHARPEN_COUNT);
        if (used >= limit) {
            player.sendSystemMessage(Component.literal(
                "Лимит заточек исчерпан: " + used + "/" + limit + " для типа " + type.name() + "."));
            return;
        }

        weapon.setDamageValue(0);
        tag.putInt(SHARPEN_COUNT, used + 1);
        player.swing(InteractionHand.MAIN_HAND, true);
        player.sendSystemMessage(Component.literal(
            "Оружие заточено на обычном точиле. Использовано заточек: "
                + (used + 1) + "/" + limit + ".")
            .withStyle(ChatFormatting.GREEN));
    }

    @SubscribeEvent
    public static void showWeaponSharpeningTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!WeaponSheathService.isWeapon(stack)) return;
        int dirt = getWeaponDirt(stack);
        event.getToolTip().add(Component.literal("Загрязнение оружия: " + dirt + "/100")
            .withStyle(dirt >= 70 ? ChatFormatting.RED
                : dirt >= 30 ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
        if (!stack.isDamageableItem()) return;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        String path = key == null ? "" : key.getPath();
        WeaponType type = typeFor(path);
        int used = stack.getOrCreateTag().getInt(SHARPEN_COUNT);
        event.getToolTip().add(Component.literal(
            "Заточки: " + used + "/" + type.sharpeningLimit() + " (" + type.name() + ")")
            .withStyle(ChatFormatting.AQUA));
    }
}
