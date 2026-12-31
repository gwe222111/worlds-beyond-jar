package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkHooks;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;

/** Server-authoritative opening and quick-use operations for the equipped potion belt. */
public final class PotionBeltService {
    private PotionBeltService() {}

    public static int openMenu(ServerPlayer player) {
        Optional<SlotResult> found = findBelt(player);
        if (found.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.worldsbeyond.potion_belt.equip_first"));
            return 0;
        }
        SlotContext context = found.get().slotContext();
        NetworkHooks.openScreen(player,
            new SimpleMenuProvider((containerId, inventory, user) ->
                new PotionBeltMenu(containerId, inventory, context.identifier(), context.index()),
                Component.translatable("screen.worldsbeyond.potion_belt")),
            buffer -> {
                buffer.writeUtf(context.identifier(), 64);
                buffer.writeVarInt(context.index());
            });
        return 1;
    }

    /** Use one drinkable potion from pocket 1–4; no client-supplied ItemStack is trusted. */
    public static int usePotion(ServerPlayer player, int pocket) {
        if (!PotionBeltItem.isValidPocket(pocket)) {
            player.sendSystemMessage(Component.translatable("message.worldsbeyond.potion_belt.invalid_pocket"));
            return 0;
        }
        Optional<SlotResult> found = findBelt(player);
        if (found.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.worldsbeyond.potion_belt.equip_first"));
            return 0;
        }

        SlotResult result = found.get();
        SlotContext context = result.slotContext();
        ItemStack belt = result.stack().copy();
        ItemStack potion = PotionBeltItem.getPocket(belt, pocket);
        if (!PotionBeltItem.isDrinkablePotion(potion)) {
            player.sendSystemMessage(Component.translatable("message.worldsbeyond.potion_belt.empty", pocket + 1));
            return 0;
        }

        // Delegate effects, instant effects, advancements and item-specific rules to the vanilla item.
        ItemStack potionForUse = potion.copyWithCount(1);
        ItemStack containerResult = potionForUse.getItem().finishUsingItem(
            potionForUse, player.level(), player);

        boolean creative = player.getAbilities().instabuild;
        if (!creative) PotionBeltItem.setPocket(belt, pocket, ItemStack.EMPTY);
        CuriosApi.getCuriosInventory(player).ifPresent(handler ->
            handler.setEquippedCurio(context.identifier(), context.index(), belt));

        // Vanilla drinkable potions return their empty bottle here.
        if (!creative && !containerResult.isEmpty()) {
            ItemStack remainder = containerResult.copy();
            if (!player.getInventory().add(remainder) && !remainder.isEmpty()) {
                player.drop(remainder, false);
            }
        }

        player.sendSystemMessage(Component.translatable(
            "message.worldsbeyond.potion_belt.used", pocket + 1, potion.getHoverName()));
        return 1;
    }

    private static Optional<SlotResult> findBelt(ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return Optional.empty();
        return handler.findFirstCurio(stack -> stack.getItem() instanceof PotionBeltItem);
    }
}
