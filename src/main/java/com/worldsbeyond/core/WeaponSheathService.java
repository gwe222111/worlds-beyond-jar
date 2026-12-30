package com.worldsbeyond.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.server.level.ServerPlayer;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;

/** Server-authoritative, instant storage/draw operations for the Curios back-slot sheath. */
public final class WeaponSheathService {
    private WeaponSheathService() {}

    public static int toggle(ServerPlayer player) {
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(player).orElse(null);
        if (handler == null) {
            player.sendSystemMessage(Component.literal("Не удалось получить инвентарь Curios."));
            return 0;
        }

        Optional<SlotResult> found = handler.findFirstCurio(
            stack -> stack.getItem() instanceof WeaponSheathItem);
        if (found.isEmpty()) {
            player.sendSystemMessage(Component.literal(
                "Сначала надень ножны в слот спины Curios."));
            return 0;
        }

        SlotResult result = found.get();
        SlotContext context = result.slotContext();
        ItemStack replacement = result.stack().copy();
        CompoundTag tag = replacement.getOrCreateTag();
        ItemStack held = player.getMainHandItem();

        if (tag.contains(WeaponSheathItem.STORED_WEAPON_TAG)) {
            ItemStack stored = ItemStack.of(tag.getCompound(WeaponSheathItem.STORED_WEAPON_TAG).copy());
            if (stored.isEmpty()) {
                tag.remove(WeaponSheathItem.STORED_WEAPON_TAG);
                handler.setEquippedCurio(context.identifier(), context.index(), replacement);
                player.sendSystemMessage(Component.literal("Повреждённая запись оружия удалена из ножен."));
                return 0;
            }
            if (!held.isEmpty()) {
                player.sendSystemMessage(Component.literal(
                    "Освободи основную руку перед тем, как доставать оружие из ножен."));
                return 0;
            }
            tag.remove(WeaponSheathItem.STORED_WEAPON_TAG);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stored);
            handler.setEquippedCurio(context.identifier(), context.index(), replacement);
            player.sendSystemMessage(Component.literal(
                "Ты достал из ножен: " + stored.getHoverName().getString() + "."));
            return 1;
        }

        if (!isWeapon(held)) {
            player.sendSystemMessage(Component.literal(
                "Возьми оружие в основную руку, чтобы убрать его в ножны."));
            return 0;
        }

        ItemStack storedWeapon = held.copy();
        boolean cleaned = WeaponDurabilitySystem.cleanWeaponWithFabric(storedWeapon, replacement);
        tag.put(WeaponSheathItem.STORED_WEAPON_TAG, storedWeapon.save(new CompoundTag()));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        handler.setEquippedCurio(context.identifier(), context.index(), replacement);
        player.sendSystemMessage(Component.literal(
            "Ты убрал в ножны: " + held.getHoverName().getString() + "."));
        if (cleaned) {
            player.sendSystemMessage(Component.literal(
                "Ткань ножен очистила оружие. Загрязнение ткани: "
                    + WeaponSheathItem.fabricDirt(replacement) + "/100."));
        } else if (WeaponDurabilitySystem.getWeaponDirt(storedWeapon) > 0) {
            player.sendSystemMessage(Component.literal(
                "Оружие осталось грязным: ткань ножен полностью загрязнена. Замени её белой шерстью."));
        }
        return 1;
    }

    /** Accept vanilla and modded weapons using their item class or actual main-hand attack attributes. */
    public static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof SwordItem
            || stack.getItem() instanceof AxeItem
            || stack.getItem() instanceof BowItem
            || stack.getItem() instanceof CrossbowItem
            || stack.getItem() instanceof TridentItem) {
            return true;
        }
        return !stack.getAttributeModifiers(EquipmentSlot.MAINHAND)
            .get(Attributes.ATTACK_DAMAGE).isEmpty();
    }
}
