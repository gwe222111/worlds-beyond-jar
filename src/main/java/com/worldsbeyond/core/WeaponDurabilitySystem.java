package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.server.level.ServerPlayer;
import top.theillusive.c4.curios.api.CuriosApi;
import top.theillusive.c4.curios.api.SlotResult;
import top.theillusive.c4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** First-stage sheath material, combat wear and sharpening implementation. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WeaponDurabilitySystem {
    private static final String COMBAT_WEAR_REMAINDER = "WorldsBeyondCombatWearRemainder";
    private static final String SHARPEN_COUNT = "WorldsBeyondSharpenCount";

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
        DRAGON_SCALE("dragon_scale", "Драконья чешуя", "Dragon Scale", 0.12F);

        private final String id;
        private final String russianName;
        private final String englishName;
        private final float extraWearMultiplier;

        SheathMaterial(String id, String russianName, String englishName, float extraWearMultiplier) {
            this.id = id;
            this.russianName = russianName;
            this.englishName = englishName;
            this.extraWearMultiplier = extraWearMultiplier;
        }

        public String id() { return id; }
        public String displayName() { return russianName; }
        public String englishName() { return englishName; }
        public float extraWearMultiplier() { return extraWearMultiplier; }
        public int extraWearReductionPercent() {
            return Math.round((1.0F - extraWearMultiplier) * 100.0F);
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

        private boolean matches(String path) {
            return Arrays.stream(registryFragments).anyMatch(path::contains);
        }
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

    @SubscribeEvent
    public static void onWeaponHit(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()
            || !(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ItemStack weapon = player.getMainHandItem();
        if (!WeaponSheathService.isWeapon(weapon) || !weapon.isDamageableItem()) return;

        float sheathMultiplier = equippedSheathWearMultiplier(player);
        CompoundTag tag = weapon.getOrCreateTag();
        float accumulated = tag.getFloat(COMBAT_WEAR_REMAINDER)
            + extraWearForMaterial(sheathMultiplier);

        // Vanilla bows do not spend durability when fired; give them the normal base point here.
        if (weapon.getItem() instanceof BowItem) accumulated += 1.0F;

        int extraDamage = (int) Math.floor(accumulated);
        tag.putFloat(COMBAT_WEAR_REMAINDER, accumulated - extraDamage);
        if (extraDamage > 0) {
            weapon.hurtAndBreak(extraDamage, player,
                entity -> entity.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        }
    }

    private static float equippedSheathWearMultiplier(ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return 1.0F;
        Optional<SlotResult> found = handler.findFirstCurio(
            stack -> stack.getItem() instanceof WeaponSheathItem);
        if (found.isEmpty()) return 1.0F;
        WeaponSheathItem sheath = (WeaponSheathItem) found.get().stack().getItem();
        return sheath.material().extraWearMultiplier();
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
        if (!WeaponSheathService.isWeapon(stack) || !stack.isDamageableItem()) return;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        String path = key == null ? "" : key.getPath();
        WeaponType type = typeFor(path);
        int used = stack.getOrCreateTag().getInt(SHARPEN_COUNT);
        event.getToolTip().add(Component.literal(
            "Заточки: " + used + "/" + type.sharpeningLimit() + " (" + type.name() + ")")
            .withStyle(ChatFormatting.AQUA));
    }
}
