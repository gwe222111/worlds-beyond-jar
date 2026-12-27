package com.worldsbeyond.core;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;

/** Server-authoritative storage and draw/sheathe operations for the Curios back-slot sheath. */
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
        ItemStack animatedWeapon;
        String animationType;

        if (tag.contains(WeaponSheathItem.STORED_WEAPON_TAG)) {
            ItemStack stored = ItemStack.of(tag.getCompound(WeaponSheathItem.STORED_WEAPON_TAG).copy());
            if (stored.isEmpty()) {
                tag.remove(WeaponSheathItem.STORED_WEAPON_TAG);
                tag.put(WeaponSheathItem.ANIMATING_WEAPON_TAG, animatedWeapon.save(new CompoundTag()));
        tag.putString(WeaponSheathItem.ANIMATION_TYPE_TAG, animationType);
        tag.putInt(WeaponSheathItem.ANIMATION_TICKS_TAG,
            WeaponSheathItem.ANIMATION_DURATION_TICKS);
        handler.setEquippedCurio(context.identifier(), context.index(), replacement);
                player.sendSystemMessage(Component.literal("Повреждённая запись оружия удалена из ножен."));
                return 0;
            }
            if (!held.isEmpty() && !isWeapon(held)) {
                player.sendSystemMessage(Component.literal(
                    "Освободи основную руку или возьми другое оружие, чтобы поменять его с оружием в ножнах."));
                return 0;
            }
            animatedWeapon = stored.copy();
            animationType = "DRAW";

            if (held.isEmpty()) {
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stored);
                tag.remove(WeaponSheathItem.STORED_WEAPON_TAG);
                player.sendSystemMessage(Component.literal(
                    "Ты достал из ножен: " + stored.getHoverName().getString() + "."));
            } else {
                tag.put(WeaponSheathItem.STORED_WEAPON_TAG, held.save(new CompoundTag()));
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stored);
                player.sendSystemMessage(Component.literal(
                    "Ты поменял оружие: " + stored.getHoverName().getString() + " извлечено, "
                        + held.getHoverName().getString() + " убрано в ножны."));
            }
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON,
                SoundSource.PLAYERS, 0.85F, 1.15F);
        } else {
            if (!isWeapon(held)) {
                player.sendSystemMessage(Component.literal(
                    "Возьми меч, топор, лук, арбалет, трезубец или другое оружие в основную руку."));
                return 0;
            }
            animatedWeapon = held.copy();
            animationType = "SHEATHE";
            tag.put(WeaponSheathItem.STORED_WEAPON_TAG, held.save(new CompoundTag()));
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON,
                SoundSource.PLAYERS, 0.85F, 0.9F);
            player.sendSystemMessage(Component.literal(
                "Ты убрал в ножны: " + held.getHoverName().getString() + "."));
        }

        handler.setEquippedCurio(context.identifier(), context.index(), replacement);
        return 1;
    }

    /** Accept vanilla, divine and modded weapons based on their actual main-hand attributes. */
    public static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof SwordItem
            || stack.getItem() instanceof AxeItem
            || stack.getItem() instanceof BowItem
            || stack.getItem() instanceof CrossbowItem
            || stack.getItem() instanceof TridentItem) {
            return true;
        }
        return !stack.getItem().getDefaultAttributeModifiers(EquipmentSlot.MAINHAND)
            .get(Attributes.ATTACK_DAMAGE).isEmpty();
    }
}
