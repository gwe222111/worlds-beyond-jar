package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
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

        // Put the stored potion into a free hand and call the potion item's own use method.
        // Vanilla then runs the full drink duration/animation and returns the glass bottle itself.
        net.minecraft.world.InteractionHand hand;
        if (player.getMainHandItem().isEmpty()) {
            hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        } else if (player.getOffhandItem().isEmpty()) {
            hand = net.minecraft.world.InteractionHand.OFF_HAND;
        } else {
            player.sendSystemMessage(Component.translatable("message.worldsbeyond.potion_belt.hands_full"));
            return 0;
        }

        boolean creative = player.getAbilities().instabuild;
        ItemStack potionForUse = potion.copy();
        potionForUse.setCount(1);
        player.setItemInHand(hand, potionForUse);
        net.minecraft.world.InteractionResultHolder<ItemStack> useResult =
            potionForUse.getItem().use(player.level(), player, hand);
        if (!useResult.getResult().consumesAction()) {
            player.setItemInHand(hand, ItemStack.EMPTY);
            player.sendSystemMessage(Component.translatable("message.worldsbeyond.potion_belt.use_failed"));
            return 0;
        }

        // Creative keeps the pocket stocked; survival transfers its one potion into the hand.
        if (!creative) PotionBeltItem.setPocket(belt, pocket, ItemStack.EMPTY);
        CuriosApi.getCuriosInventory(player).ifPresent(handler ->
            handler.setEquippedCurio(context.identifier(), context.index(), belt));

        player.sendSystemMessage(Component.translatable(
            "message.worldsbeyond.potion_belt.drinking", pocket + 1, potion.getHoverName()));
        return 1;
    }

    private static Optional<SlotResult> findBelt(ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) return Optional.empty();
        return handler.findFirstCurio(stack -> stack.getItem() instanceof PotionBeltItem);
    }
}
