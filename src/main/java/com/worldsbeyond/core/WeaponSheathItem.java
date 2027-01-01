package com.worldsbeyond.core;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/** Curios back-slot sheath that stores one weapon ItemStack without losing its NBT or durability. */
public final class WeaponSheathItem extends Item implements ICurioItem {
    public static final String STORED_WEAPON_TAG = "StoredWeapon";
    public static final String ANIMATING_WEAPON_TAG = "AnimatingWeapon";
    public static final String ANIMATION_TYPE_TAG = "AnimationType";
    public static final String ANIMATION_TICKS_TAG = "AnimationTicks";
    public static final int ANIMATION_DURATION_TICKS = 8;

    public WeaponSheathItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return "back".equals(slotContext.identifier())
            && slotContext.entity() instanceof Player;
    }

    @Override
    public boolean canSync(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (slotContext.entity().level().isClientSide()) return;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ANIMATION_TICKS_TAG)) return;

        int ticks = tag.getInt(ANIMATION_TICKS_TAG) - 1;
        if (ticks <= 0) {
            if ("DRAW".equals(tag.getString(ANIMATION_TYPE_TAG))
                && tag.contains(STORED_WEAPON_TAG)) {
                ItemStack pending = ItemStack.of(tag.getCompound(STORED_WEAPON_TAG).copy());
                if (!pending.isEmpty()) {
                    if (slotContext.entity() instanceof Player player) {
                        if (!player.getMainHandItem().isEmpty()
                            && !player.getInventory().add(pending)) {
                            player.drop(pending, false);
                        } else if (player.getMainHandItem().isEmpty()) {
                            player.setItemInHand(InteractionHand.MAIN_HAND, pending);
                        }
                    } else {
                        slotContext.entity().spawnAtLocation(pending);
                    }
                }
                tag.remove(STORED_WEAPON_TAG);
            }
            tag.remove(ANIMATING_WEAPON_TAG);
            tag.remove(ANIMATION_TYPE_TAG);
            tag.remove(ANIMATION_TICKS_TAG);
        } else {
            tag.putInt(ANIMATION_TICKS_TAG, ticks);
        }
    }

    @Override
    public CompoundTag writeSyncData(SlotContext slotContext, ItemStack stack) {
        return stack.getOrCreateTag().copy();
    }

    @Override
    public void readSyncData(SlotContext slotContext, CompoundTag compound, ItemStack stack) {
        stack.setTag(compound.copy());
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Ножны для оружия").withStyle(ChatFormatting.GOLD));
        if (stack.getTag() != null && stack.getTag().contains(STORED_WEAPON_TAG)) {
            ItemStack stored = ItemStack.of(stack.getTag().getCompound(STORED_WEAPON_TAG));
            if (!stored.isEmpty()) {
                tooltip.add(Component.literal("Внутри: " + stored.getHoverName().getString())
                    .withStyle(ChatFormatting.YELLOW));
                tooltip.add(Component.literal("Нажми H или используй /worldsbeyond weapon toggle, чтобы достать.")
                    .withStyle(ChatFormatting.GRAY));
                return;
            }
        }
        tooltip.add(Component.literal("Пустые. Возьми оружие в основную руку и нажми H.")
            .withStyle(ChatFormatting.GRAY));
    }
}
