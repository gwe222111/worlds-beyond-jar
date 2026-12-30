package com.worldsbeyond.core;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.Map;

/** Persists extra wear on Capes & Cloaks stacks without changing their item IDs or lining NBT. */
public final class CloakDurabilityService {
    public static final String NBT_KEY = "WorldsBeyondCloakDurability";

    private CloakDurabilityService() {}

    public static int remaining(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(stack)) return 0;
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(NBT_KEY, CompoundTag.TAG_INT)) {
            return CloakDurabilityRules.MAX_DURABILITY;
        }
        return Math.max(0, Math.min(CloakDurabilityRules.MAX_DURABILITY, tag.getInt(NBT_KEY)));
    }

    public static boolean isUsable(ItemStack stack) {
        return CloakDurabilityRules.isUsable(remaining(stack));
    }

    public static int damage(ItemStack stack, int amount) {
        if (stack == null || stack.isEmpty()
            || !CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(stack)) return 0;
        int next = CloakDurabilityRules.damage(remaining(stack), amount);
        stack.getOrCreateTag().putInt(NBT_KEY, next);
        return next;
    }

    public static int repair(ItemStack stack, int amount) {
        if (stack == null || stack.isEmpty()
            || !CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(stack)) return 0;
        int next = CloakDurabilityRules.repair(remaining(stack), amount);
        stack.getOrCreateTag().putInt(NBT_KEY, next);
        return next;
    }

    /** Damage the highest-priority functional cloak: chest, Worlds Beyond slot, body, then other Curios slots. */
    public static boolean damageEquipped(ServerPlayer player, int amount) {
        EquippedCloak equipped = findEquipped(player);
        if (equipped == null || !isUsable(equipped.stack())) return false;

        int left = damage(equipped.stack(), amount);
        equipped.writeBack(player);
        if (left == 0) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Твой плащ полностью износился и больше не даёт боевых и защитных бонусов. Почини его нитью."));
        }
        return true;
    }

    private static EquippedCloak findEquipped(ServerPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(chest)
            && !CloakWardrobeService.isAppearanceOnly(chest)) {
            return new EquippedCloak(chest, null, -1, true, 3);
        }

        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        if (curios == null) return null;

        EquippedCloak best = null;
        for (Map.Entry<String, ICurioStacksHandler> entry : curios.getCurios().entrySet()) {
            String slotId = entry.getKey();
            ICurioStacksHandler handler = entry.getValue();
            int priority = priority(slotId);
            for (int index = 0; index < handler.getSlots(); index++) {
                ItemStack stack = handler.getStacks().getStackInSlot(index);
                if (!CapesAndCloaksCuriosCompat.isCapesAndCloaksCloak(stack)
                    || CloakWardrobeService.isAppearanceOnly(stack)) continue;
                if (best == null || priority > best.priority()) {
                    best = new EquippedCloak(stack, slotId, index, false, priority);
                }
            }
        }
        return best;
    }

    private static int priority(String slotId) {
        if (CapesAndCloaksCuriosCompat.SLOT_ID.equals(slotId)) return 2;
        if ("body".equals(slotId)) return 1;
        return 0;
    }

    private record EquippedCloak(ItemStack stack, String slotId, int index,
                                 boolean chestSlot, int priority) {
        private void writeBack(ServerPlayer player) {
            if (chestSlot) {
                player.setItemSlot(EquipmentSlot.CHEST, stack);
                return;
            }
            CuriosApi.getCuriosInventory(player).ifPresent(handler ->
                handler.setEquippedCurio(slotId, index, stack));
        }
    }
}
