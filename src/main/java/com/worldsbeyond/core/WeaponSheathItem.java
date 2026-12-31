package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/** Texture-free Curios back-slot sheath; the complete original weapon stack is stored in NBT. */
public final class WeaponSheathItem extends Item implements ICurioItem {
    public static final String STORED_WEAPON_TAG = "StoredWeapon";
    public static final String FORCE_REMOVE_TAG = "WorldsBeyondForceSheathRemoval";
    public static final String FABRIC_DIRT_TAG = "FabricDirt";
    public static final String FABRIC_AGE_DAY_TAG = "FabricAgeDay";
    public static final String FABRIC_AGE_PROGRESS_TAG = "FabricAgeProgress";
    public static final String FABRIC_QUALITY_TAG = "FabricQuality";
    public static final String FABRIC_TYPE_TAG = "FabricType";
    public static final String SHEATH_WEAR_TAG = "SheathWear";
    public static final String SHEATH_WEAR_REMAINDER_TAG = "SheathWearRemainder";
    public static final String UPGRADE_LEVEL_TAG = "SheathUpgradeLevel";
    public static final String SPECIAL_TYPE_TAG = "SpecialSheathType";
    public static final String POTION_SLOTS_TAG = "PotionCompartments";
    public static final String SECONDARY_STORED_WEAPON_TAG = "SecondaryStoredWeapon";
    public static final String PAIRED_MOUNT_TAG = "PairedWeaponMount";
    // Kept for binary compatibility with the dormant renderer; no transition data is written.
    public static final String ANIMATING_WEAPON_TAG = "AnimatingWeapon";
    public static final String ANIMATION_TYPE_TAG = "AnimationType";
    public static final String ANIMATION_TICKS_TAG = "AnimationTicks";
    public static final int ANIMATION_DURATION_TICKS = 8;

    private final WeaponDurabilitySystem.SheathMaterial material;
    private final WeaponDurabilitySystem.WeaponType weaponType;
    private final boolean disposable;

    public WeaponSheathItem(Properties properties, WeaponDurabilitySystem.SheathMaterial material,
                            WeaponDurabilitySystem.WeaponType weaponType) {
        super(properties.stacksTo(1));
        this.material = material;
        this.weaponType = weaponType;
        this.disposable = false;
    }

    /** Single-use paper wrap: it can hold any weapon once and is consumed when that weapon is drawn. */
    public WeaponSheathItem(Properties properties) {
        super(properties.stacksTo(1));
        this.material = WeaponDurabilitySystem.SheathMaterial.RAW_HIDE;
        this.weaponType = null;
        this.disposable = true;
    }

    public boolean isDisposable() { return disposable; }
    public WeaponDurabilitySystem.WeaponType weaponType() { return weaponType; }

    public boolean acceptsWeapon(ItemStack weapon) {
        if (disposable) return WeaponSheathService.isWeapon(weapon);
        if (!WeaponSheathService.isWeapon(weapon) || weaponType == null) return false;
        var id = ForgeRegistries.ITEMS.getKey(weapon.getItem());
        return id != null && WeaponDurabilitySystem.typeFor(id.toString()) == weaponType;
    }

    public WeaponDurabilitySystem.SheathMaterial material() {
        return material;
    }

    public int potionStackCapacityPerSlot() {
        return disposable ? 0 : WeaponDurabilitySystem.royalPotionCapacity(
            material.potionStackCapacityPerSlot(), "");
    }

    public int potionStackCapacityPerSlot(ItemStack stack) {
        return disposable ? 0 : WeaponDurabilitySystem.royalPotionCapacity(
            material.potionStackCapacityPerSlot(), specialType(stack));
    }

    public static int sheathWear(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return 0;
        return Math.max(0, Math.min(100, stack.getTag().getInt(SHEATH_WEAR_TAG)));
    }

    public static void setSheathWear(ItemStack stack, int wear) {
        if (stack == null || stack.isEmpty()) return;
        stack.getOrCreateTag().putInt(SHEATH_WEAR_TAG, Math.max(0, Math.min(100, wear)));
    }

    /** True only for a structurally valid saved ItemStack, not an empty or malformed NBT marker. */
    public static boolean hasStoredWeaponData(CompoundTag root, String key) {
        if (root == null || key == null || !root.contains(key, Tag.TAG_COMPOUND)) return false;
        CompoundTag stored = root.getCompound(key);
        return stored.contains("id", Tag.TAG_STRING)
            && stored.contains("Count", Tag.TAG_ANY_NUMERIC)
            && stored.getInt("Count") > 0;
    }

    public static boolean hasStoredWeapon(ItemStack sheath, String key) {
        return sheath != null && !sheath.isEmpty() && sheath.hasTag()
            && hasStoredWeaponData(sheath.getTag(), key);
    }

    /** Shows a condition bar in the inventory once the sheath has started wearing out. */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !disposable && sheathWear(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(1, Mth.floor(13.0F * (100 - sheathWear(stack)) / 100.0F));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb((100 - sheathWear(stack)) / 300.0F, 1.0F, 1.0F);
    }

    public static int upgradeLevel(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return 0;
        return Math.max(0, Math.min(3, stack.getTag().getInt(UPGRADE_LEVEL_TAG)));
    }

    public static void setUpgradeLevel(ItemStack stack, int level) {
        if (stack == null || stack.isEmpty()) return;
        stack.getOrCreateTag().putInt(UPGRADE_LEVEL_TAG, Math.max(0, Math.min(3, level)));
    }

    public static boolean hasPairedWeaponMount(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.hasTag()
            && stack.getTag().getBoolean(PAIRED_MOUNT_TAG);
    }

    public static void setPairedWeaponMount(ItemStack stack, boolean enabled) {
        if (stack == null || stack.isEmpty()) return;
        if (enabled) stack.getOrCreateTag().putBoolean(PAIRED_MOUNT_TAG, true);
        else if (stack.hasTag()) stack.getTag().remove(PAIRED_MOUNT_TAG);
    }

    public static String specialType(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return "";
        return stack.getTag().getString(SPECIAL_TYPE_TAG);
    }

    public static void setSpecialType(ItemStack stack, String specialType) {
        if (stack == null || stack.isEmpty()) return;
        WeaponDurabilitySystem.SpecialSheath type =
            WeaponDurabilitySystem.SpecialSheath.byId(specialType);
        stack.getOrCreateTag().putString(SPECIAL_TYPE_TAG, type.id());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return upgradeLevel(stack) > 0
            || WeaponDurabilitySystem.SpecialSheath.byId(specialType(stack))
                != WeaponDurabilitySystem.SpecialSheath.NONE;
    }

    public static int fabricDirt(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return 0;
        return Math.max(0, Math.min(100, stack.getTag().getInt(FABRIC_DIRT_TAG)));
    }

    public static void setFabricDirt(ItemStack stack, int dirt) {
        if (stack == null || stack.isEmpty()) return;
        stack.getOrCreateTag().putInt(FABRIC_DIRT_TAG, Math.max(0, Math.min(100, dirt)));
    }

    public static int fabricQuality(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return 0;
        return Math.max(0, Math.min(10, stack.getTag().getInt(FABRIC_QUALITY_TAG)));
    }

    public static String fabricType(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()) return "cotton_cloth";
        return normalizeFabricType(stack.getTag().getString(FABRIC_TYPE_TAG));
    }

    public static void setFabricData(ItemStack sheath, String fabricType, int quality) {
        if (sheath == null || sheath.isEmpty()) return;
        CompoundTag tag = sheath.getOrCreateTag();
        tag.putString(FABRIC_TYPE_TAG, normalizeFabricType(fabricType));
        tag.putInt(FABRIC_QUALITY_TAG, Math.max(0, Math.min(10, quality)));
    }

    static String normalizeFabricType(String fabricType) {
        return WeaponDurabilitySystem.validFabricType(fabricType) ? fabricType : "cotton_cloth";
    }

    public static boolean validFabricType(String fabricType) {
        return WeaponDurabilitySystem.validFabricType(fabricType);
    }

    public static boolean fabricCanClean(ItemStack stack) {
        return fabricDirt(stack) < 100;
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return "back".equals(slotContext.identifier())
            && slotContext.entity() instanceof Player;
    }

    /** A stored weapon must be drawn before the containing sheath can be removed. */
    @Override
    public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
        return stack == null || !stack.hasTag()
            || (!hasStoredWeaponData(stack.getTag(), STORED_WEAPON_TAG)
                && !hasStoredWeaponData(stack.getTag(), SECONDARY_STORED_WEAPON_TAG))
            || stack.getTag().getBoolean(FORCE_REMOVE_TAG);
    }

    @Override
    public boolean canSync(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    /** Intentionally empty: the first implementation ships without animations or custom rendering. */
    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
    }

    @Override
    public CompoundTag writeSyncData(SlotContext slotContext, ItemStack stack) {
        return stack.getOrCreateTag().copy();
    }

    @Override
    public void readSyncData(SlotContext slotContext, CompoundTag compound, ItemStack stack) {
        stack.setTag(compound.copy());
    }

    private static String nextUpgradeHint(int level) {
        return switch (Math.max(0, Math.min(3, level))) {
            case 0 -> "Следующее укрепление: железный слиток • I/III.";
            case 1 -> "Следующее укрепление: алмаз • II/III.";
            case 2 -> "Следующее укрепление: незеритовый слиток • III/III.";
            default -> "Максимальное укрепление достигнуто • III/III.";
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (disposable) {
            tooltip.add(Component.literal("Одноразовые бумажные ножны")
                .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("Подходят для любой категории оружия.")
                .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("При извлечении оружия бумажная обёртка исчезает.")
                .withStyle(ChatFormatting.RED));
            tooltip.add(Component.literal("Не очищают оружие и не дают защиты от износа.")
                .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("Категория оружия: " + weaponType.name())
                .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("Материал ножен: " + material.displayName())
                .withStyle(ChatFormatting.DARK_AQUA));
            if (!"Worlds Beyond".equals(material.sourceMod())) {
                tooltip.add(Component.literal("Материал интеграции: " + material.sourceMod())
                    .withStyle(ChatFormatting.DARK_AQUA));
            }
            tooltip.add(Component.literal("Снижение дополнительного износа: "
                + material.extraWearReductionPercent() + "%")
                .withStyle(ChatFormatting.GREEN));
            int wear = sheathWear(stack);
            int upgrade = upgradeLevel(stack);
            tooltip.add(Component.literal("Состояние ножен: " + (100 - wear) + "% (износ " + wear + "/100)")
                .withStyle(wear >= 100 ? ChatFormatting.RED
                    : wear >= 70 ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
            tooltip.add(Component.literal("Укрепление: " + upgrade + "/3")
                .withStyle(upgrade >= 3 ? ChatFormatting.GOLD : ChatFormatting.AQUA));
            if (hasPairedWeaponMount(stack)) {
                tooltip.add(Component.translatable("tooltip.worldsbeyond.sheath.paired_mount")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
                CompoundTag storage = stack.getTag();
                boolean primaryOccupied = hasStoredWeaponData(storage, STORED_WEAPON_TAG);
                boolean secondaryOccupied = hasStoredWeaponData(storage, SECONDARY_STORED_WEAPON_TAG);
                String pairStatus = primaryOccupied
                    ? (secondaryOccupied ? "Обе петли заняты." : "Первая петля занята • вторая свободна.")
                    : (secondaryOccupied ? "Первая петля свободна • во второй хранится клинок."
                        : "Обе петли свободны.");
                tooltip.add(Component.literal(pairStatus)
                    .withStyle(secondaryOccupied ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            }
            WeaponDurabilitySystem.SpecialSheath special =
                WeaponDurabilitySystem.SpecialSheath.byId(specialType(stack));
            if (special != WeaponDurabilitySystem.SpecialSheath.NONE) {
                tooltip.add(Component.literal(special.displayName())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
                tooltip.add(Component.literal(special.description())
                    .withStyle(ChatFormatting.GRAY));
            }
            if (wear >= 100) {
                tooltip.add(Component.literal("Ножны сильно повреждены: защита от износа отключена.")
                    .withStyle(ChatFormatting.RED));
            }
            tooltip.add(Component.literal("Ремонт на наковальне: нить +20, кожа +35, ткань +35–45 по качеству.")
                .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal(nextUpgradeHint(upgrade))
                .withStyle(upgrade >= 3 ? ChatFormatting.GOLD : ChatFormatting.AQUA));
            tooltip.add(Component.literal("Особая специализация: осколок эха, роза иссушения, золотой блок или стихия.")
                .withStyle(ChatFormatting.GRAY));
            if (material.hasMagicBonus()) {
                tooltip.add(Component.literal("Магический бонус: " + material.magicBonusDescription())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
                tooltip.add(Component.literal("Бонус действует при установленном Iron's Spellbooks.")
                    .withStyle(ChatFormatting.GRAY));
            }
            int fabricDirt = fabricDirt(stack);
            tooltip.add(Component.literal("Загрязнение ткани: " + fabricDirt + "/100")
                .withStyle(fabricDirt >= 100 ? ChatFormatting.RED
                    : fabricDirt >= 70 ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
            tooltip.add(Component.literal("Ткань Weavers Paradise: " + fabricType(stack)
                + " • качество " + fabricQuality(stack) + "/10")
                .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("4 ячейки зелий • " + potionStackCapacityPerSlot(stack)
                + " в каждой").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.literal("Замена ткани: ножны + ткань Weavers Paradise в верстаке.")
                .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("Открой управление: /worldsbeyond weapon menu.")
                .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("Надень в слот спины Curios.")
                .withStyle(ChatFormatting.GRAY));
        }
        CompoundTag tag = stack.getTag();
        if (hasStoredWeaponData(tag, SECONDARY_STORED_WEAPON_TAG)) {
            ItemStack secondary = ItemStack.of(tag.getCompound(SECONDARY_STORED_WEAPON_TAG).copy());
            if (!secondary.isEmpty()) {
                tooltip.add(Component.translatable("tooltip.worldsbeyond.sheath.secondary_weapon",
                    secondary.getHoverName()).withStyle(ChatFormatting.GOLD));
                tooltip.add(Component.translatable("tooltip.worldsbeyond.sheath.draw_pair_hint")
                    .withStyle(ChatFormatting.GRAY));
            }
        }
        if (hasStoredWeaponData(tag, STORED_WEAPON_TAG)) {
            ItemStack stored = ItemStack.of(tag.getCompound(STORED_WEAPON_TAG).copy());
            if (!stored.isEmpty()) {
                tooltip.add(Component.literal("Внутри: " + stored.getHoverName().getString())
                    .withStyle(ChatFormatting.YELLOW));
                int weaponDirt = WeaponDurabilitySystem.getWeaponDirt(stored);
                tooltip.add(Component.literal("Загрязнение оружия: " + weaponDirt + "/100")
                    .withStyle(weaponDirt >= 70 ? ChatFormatting.RED
                        : weaponDirt >= 30 ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
                tooltip.add(Component.literal("Нажми H или используй /worldsbeyond weapon toggle.")
                    .withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
