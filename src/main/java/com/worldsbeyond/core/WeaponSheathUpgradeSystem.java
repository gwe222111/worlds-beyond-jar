package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Anvil maintenance, three reinforcement tiers and one exclusive special sheath specialization. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WeaponSheathUpgradeSystem {
    private WeaponSheathUpgradeSystem() {}

    @SubscribeEvent
    public static void updateSheathAtAnvil(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (left.isEmpty() || !(left.getItem() instanceof WeaponSheathItem sheath)
            || sheath.isDisposable() || right.isEmpty()) return;

        int wear = WeaponSheathItem.sheathWear(left);
        if (isRepairMaterial(right) && wear > 0) {
            ItemStack output = left.copy();
            WeaponSheathItem.setSheathWear(output, Math.max(0, wear - 35));
            output.getOrCreateTag().putFloat(WeaponSheathItem.SHEATH_WEAR_REMAINDER_TAG, 0.0F);
            event.setOutput(output);
            event.setCost(2);
            event.setMaterialCost(1);
            return;
        }

        if (!WeaponSheathItem.hasPairedWeaponMount(left) && right.is(Items.CHAIN)) {
            ItemStack output = left.copy();
            WeaponSheathItem.setPairedWeaponMount(output, true);
            event.setOutput(output);
            event.setCost(4);
            event.setMaterialCost(1);
            return;
        }

        int level = WeaponSheathItem.upgradeLevel(left);
        int nextLevel = level + 1;
        if (nextLevel <= 3 && isReinforcementMaterial(right, nextLevel)) {
            ItemStack output = left.copy();
            WeaponSheathItem.setUpgradeLevel(output, nextLevel);
            event.setOutput(output);
            event.setCost(nextLevel * 4);
            event.setMaterialCost(1);
            return;
        }

        if (WeaponSheathItem.specialType(left).isBlank()) {
            String special = specialTypeFor(right);
            if (!special.isBlank()) {
                ItemStack output = left.copy();
                WeaponSheathItem.setSpecialType(output, special);
                event.setOutput(output);
                event.setCost(8);
                event.setMaterialCost(1);
            }
        }
    }

    private static boolean isRepairMaterial(ItemStack stack) {
        if (stack.is(Items.LEATHER) || stack.is(Items.STRING)) return true;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !"weaversparadise".equals(id.getNamespace())) return false;
        return WeaponDurabilitySystem.validFabricType(id.getPath());
    }

    private static boolean isReinforcementMaterial(ItemStack stack, int nextLevel) {
        return switch (nextLevel) {
            case 1 -> stack.is(Items.IRON_INGOT);
            case 2 -> stack.is(Items.DIAMOND);
            case 3 -> stack.is(Items.NETHERITE_INGOT);
            default -> false;
        };
    }

    private static String specialTypeFor(ItemStack stack) {
        if (stack.is(Items.ECHO_SHARD)) return "runic";
        if (stack.is(Items.WITHER_ROSE)) return "cursed";
        if (stack.is(Items.GOLD_BLOCK)) return "royal";
        if (stack.is(Items.BLAZE_POWDER)) return "elemental_fire";
        if (stack.is(Items.PACKED_ICE)) return "elemental_ice";
        if (stack.is(Items.LIGHTNING_ROD)) return "elemental_lightning";
        if (stack.is(Items.MOSS_BLOCK)) return "elemental_nature";
        return "";
    }
}
