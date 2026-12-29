package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Server-authoritative appearance wardrobe for Capes & Cloaks.
 *
 * The native Curios "body" slot is the appearance slot because Capes & Cloaks
 * renders its cloth simulation there. Worlds Beyond's own cloak slot remains
 * available for the player's functional cloak; its thermal profile keeps
 * priority over the body appearance.
 */
public final class CloakWardrobeService {
    private static final String BODY_SLOT = "body";
    public static final String APPEARANCE_ONLY_TAG = "WorldsBeyondWardrobeAppearance";

    private CloakWardrobeService() {}

    public static void open(ServerPlayer player) {
        if (!ModList.get().isLoaded("capesandcloaks")) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Гардероб требует установленный мод Capes & Cloaks."));
            return;
        }

        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        if (curios == null || curios.getStacksHandler(BODY_SLOT).isEmpty()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Мод Capes & Cloaks не зарегистрировал Curios-слот body. Проверь совместимость версий."));
            return;
        }

        TreeSet<String> available = new TreeSet<>();
        for (ItemStack stack : player.getInventory().items) addIfWearableCloak(available, stack);
        addIfWearableCloak(available, player.getItemBySlot(EquipmentSlot.CHEST));

        for (Map.Entry<String, ICurioStacksHandler> entry : curios.getCurios().entrySet()) {
            ICurioStacksHandler handler = entry.getValue();
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                addIfWearableCloak(available, handler.getStacks().getStackInSlot(slot));
            }
        }

        String current = currentAppearanceId(curios);
        if (!current.isEmpty()) available.add(current);

        WorldsBeyondNetwork.syncCloakWardrobe(player,
            new ArrayList<>(available), current);
    }

    public static void setAppearance(ServerPlayer player, String requestedId) {
        if (!ModList.get().isLoaded("capesandcloaks")) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Гардероб недоступен: Capes & Cloaks не установлен."));
            return;
        }

        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        ICurioStacksHandler body = curios == null
            ? null : curios.getStacksHandler(BODY_SLOT).orElse(null);
        if (body == null || body.getSlots() < 1) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Не найден совместимый слот отображения плаща."));
            return;
        }

        ItemStack oldAppearance = body.getStacks().getStackInSlot(0).copy();
        if (requestedId == null || requestedId.isBlank()) {
            if (oldAppearance.isEmpty()) {
                open(player);
                return;
            }
            if (!CapesAndCloaksCuriosCompat.isCloak(oldAppearance)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "Слот body занят другим предметом. Сначала освободи его вручную."));
                return;
            }

            curios.setEquippedCurio(BODY_SLOT, 0, ItemStack.EMPTY);
            returnToInventoryOrDrop(player, oldAppearance);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Внешний вид плаща снят."));
            open(player);
            return;
        }

        ResourceLocation id = ResourceLocation.tryParse(requestedId);
        if (id == null || !"capesandcloaks".equals(id.getNamespace())) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Недопустимый внешний вид плаща."));
            return;
        }

        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null || !CapesAndCloaksCuriosCompat.isCloak(item.getDefaultInstance())) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Этот предмет не является обычным плащом Capes & Cloaks. Планерные плащи остаются в нагрудном слоте."));
            return;
        }

        if (!oldAppearance.isEmpty()
            && id.equals(ForgeRegistries.ITEMS.getKey(oldAppearance.getItem()))) {
            open(player);
            return;
        }
        if (!oldAppearance.isEmpty()
            && !CapesAndCloaksCuriosCompat.isCloak(oldAppearance)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Слот body занят другим предметом. Сначала освободи его вручную."));
            return;
        }

        ItemStack probe = item.getDefaultInstance();
        if (!body.getStacks().isItemValid(0, probe)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Слот body не принимает этот вариант плаща."));
            return;
        }

        ItemStack newAppearance = takeOwnedCloak(player, curios, id);
        if (newAppearance.isEmpty()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "Этот внешний вид ещё не найден. Сначала добудь сам плащ."));
            open(player);
            return;
        }

        newAppearance.getOrCreateTag().putBoolean(APPEARANCE_ONLY_TAG, true);
        curios.setEquippedCurio(BODY_SLOT, 0, newAppearance);
        if (!oldAppearance.isEmpty()) returnToInventoryOrDrop(player, oldAppearance);

        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            "Внешний вид плаща изменён: ").append(newAppearance.getHoverName()).append("."));
        open(player);
    }

    public static boolean isAppearanceOnly(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.hasTag()
            && stack.getTag().getBoolean(APPEARANCE_ONLY_TAG);
    }

    private static ItemStack takeOwnedCloak(ServerPlayer player, ICuriosItemHandler curios,
                                            ResourceLocation wantedId) {
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            ItemStack stack = player.getInventory().items.get(slot);
            if (matches(stack, wantedId)) {
                ItemStack result = stack.copy();
                result.setCount(1);
                stack.shrink(1);
                return result;
            }
        }

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (matches(chest, wantedId)) {
            ItemStack result = chest.copy();
            result.setCount(1);
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            return result;
        }

        for (Map.Entry<String, ICurioStacksHandler> entry : curios.getCurios().entrySet()) {
            if (BODY_SLOT.equals(entry.getKey())) continue;
            ICurioStacksHandler handler = entry.getValue();
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStacks().getStackInSlot(slot);
                if (matches(stack, wantedId)) {
                    ItemStack result = stack.copy();
                    result.setCount(1);
                    curios.setEquippedCurio(entry.getKey(), slot, ItemStack.EMPTY);
                    return result;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean matches(ItemStack stack, ResourceLocation id) {
        if (stack == null || stack.isEmpty()
            || !CapesAndCloaksCuriosCompat.isCloak(stack)) return false;
        return id.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    private static void addIfWearableCloak(TreeSet<String> output, ItemStack stack) {
        if (stack == null || stack.isEmpty() || !CapesAndCloaksCuriosCompat.isCloak(stack)) return;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id != null) output.add(id.toString());
    }

    private static String currentAppearanceId(ICuriosItemHandler curios) {
        ICurioStacksHandler body = curios.getStacksHandler(BODY_SLOT).orElse(null);
        if (body == null || body.getSlots() < 1) return "";
        ItemStack stack = body.getStacks().getStackInSlot(0);
        if (stack.isEmpty() || !CapesAndCloaksCuriosCompat.isCloak(stack)) return "";
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id == null ? "" : id.toString();
    }

    private static void returnToInventoryOrDrop(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack copy = stack.copy();
        if (!player.getInventory().add(copy) && !copy.isEmpty()) {
            player.drop(copy, false);
        }
    }
}
