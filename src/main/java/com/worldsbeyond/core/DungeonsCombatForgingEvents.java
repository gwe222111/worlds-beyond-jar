package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Forge the first equipment part at an anvil; handles and final assembly are a later stage. */
@Mod.EventBusSubscriber(modid = WorldsBeyond.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DungeonsCombatForgingEvents {
    private static final String HAMMER_ID = "dungeons_and_combat:blacksmith_hammer";

    private DungeonsCombatForgingEvents() {}

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        Player player = event.getPlayer();
        if (player == null || player.level().isClientSide()) return;
        if (!ModList.get().isLoaded("dungeons_and_combat")) return;

        ItemStack heatedStack = event.getLeft();
        ItemStack template = event.getRight();
        if (heatedStack.isEmpty() || !(heatedStack.getItem() instanceof HeatedMetalIngotItem heated)) {
            return;
        }

        Item resultItem;
        if (template.is(WorldsBeyondItems.DUNGEONS_COMBAT_BLADE_TEMPLATE.get())) {
            resultItem = WorldsBeyondItems.DUNGEONS_COMBAT_BLADE.get();
        } else if (template.is(WorldsBeyondItems.DUNGEONS_COMBAT_WORKING_PART_TEMPLATE.get())) {
            resultItem = WorldsBeyondItems.DUNGEONS_COMBAT_WORKING_PART.get();
        } else if (template.is(WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_TEMPLATE.get())) {
            resultItem = WorldsBeyondItems.DUNGEONS_COMBAT_PICKAXE_HEAD.get();
        } else {
            return;
        }

        if (!hasBlacksmithHammer(player)) {
            player.displayClientMessage(
                Component.translatable("message.worldsbeyond.forging.hammer_required"), true);
            return;
        }

        ItemStack output = new ItemStack(resultItem);
        DungeonsCombatPartItem.setMaterial(output, heated.sourceMaterialId());
        event.setOutput(output);
        event.setCost(1);
        // One single-use template and one heated ingot are consumed by the anvil operation.
        event.setMaterialCost(1);
    }

    private static boolean hasBlacksmithHammer(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (isBlacksmithHammer(player.getInventory().getItem(slot))) return true;
        }
        return isBlacksmithHammer(player.getOffhandItem());
    }

    private static boolean isBlacksmithHammer(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && HAMMER_ID.equals(id.toString());
    }
}
