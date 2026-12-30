package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.Locale;
import java.util.Optional;

/**
 * Curios integration for compact vanilla and Eternal Tales ranged weapons.
 *
 * Uses Curios' shared preset `hands` slot and never registers/overwrites an
 * ICurioItem implementation on Eternal Tales items, preserving any ET-owned
 * Curios capabilities and render behavior.
 */
public final class CompactRangedCuriosCompat {
    public static final String HANDS_SLOT = "hands";
    public static final ResourceLocation SLOT_VALIDATOR =
        ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID, "compact_ranged");
    private static final String MINECRAFT_NAMESPACE = "minecraft";
    private static final String ETERNAL_TALES_NAMESPACE = "eternal_tales";

    private CompactRangedCuriosCompat() {}

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> CuriosApi.registerCurioPredicate(
            SLOT_VALIDATOR, CompactRangedCuriosCompat::isValidCompactSlotItem));
    }

    public static boolean isCompactRangedWeapon(ItemStack stack) {
        return CompactRangedWeaponProfile.isCompact(stack)
            && isSupportedRangedWeapon(stack.getItem());
    }

    /** Used by the client to suppress vanilla pick-block while the compact input is bound. */
    public static boolean hasCompactRangedWeapon(LivingEntity entity) {
        if (entity == null) return false;
        ICuriosItemHandler handler = CuriosApi.getCuriosInventory(entity).orElse(null);
        if (handler == null) return false;
        ICurioStacksHandler handsHandler =
            handler.getStacksHandler(HANDS_SLOT).orElse(null);
        if (handsHandler == null) return false;

        IDynamicStackHandler hands = handsHandler.getStacks();
        for (int slot = 0; slot < hands.getSlots(); slot++) {
            if (isCompactRangedWeapon(hands.getStackInSlot(slot))) return true;
        }
        return false;
    }

    private static boolean isValidCompactSlotItem(SlotResult result) {
        return result != null && result.slotContext() != null
            && HANDS_SLOT.equals(result.slotContext().identifier())
            && isCompactRangedWeapon(result.stack());
    }

    /**
     * Supports exactly the two vanilla ranged weapons plus Eternal Tales' bow and
     * crossbow families. Other modded bows are intentionally not opted in implicitly.
     */
    public static boolean isSupportedRangedWeapon(Item item) {
        if (item == null) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null) return false;

        if (MINECRAFT_NAMESPACE.equals(id.getNamespace())) {
            return isVanillaRangedRegistryPath(id.getNamespace(), id.getPath())
                && (item instanceof BowItem || item instanceof CrossbowItem);
        }
        if (!ETERNAL_TALES_NAMESPACE.equals(id.getNamespace())) return false;
        if (item instanceof BowItem || item instanceof CrossbowItem) return true;
        return isRangedRegistryPath(id.getNamespace(), id.getPath());
    }

    static boolean isVanillaRangedRegistryPath(String namespace, String path) {
        return MINECRAFT_NAMESPACE.equals(namespace)
            && ("bow".equals(path) || "crossbow".equals(path));
    }

    static boolean isRangedRegistryPath(String namespace, String path) {
        if (!ETERNAL_TALES_NAMESPACE.equals(namespace) || path == null) return false;
        String normalized = path.toLowerCase(Locale.ROOT);
        return normalized.endsWith("bow");
    }
}
