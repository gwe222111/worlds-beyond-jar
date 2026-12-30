package com.worldsbeyond.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.Locale;

/**
 * Adds compact Eternal Tales ranged weapons to Curios' shared preset hands slot.
 * The original mod item is kept, so its own model, NBT and use implementation survive.
 */
public final class CompactRangedCuriosCompat {
    public static final String HANDS_SLOT = "hands";
    public static final ResourceLocation SLOT_VALIDATOR =
        ResourceLocation.fromNamespaceAndPath(WorldsBeyond.MOD_ID, "compact_ranged");
    private static final String ETERNAL_TALES_NAMESPACE = "eternal_tales";

    private CompactRangedCuriosCompat() {}

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            CuriosApi.registerCurioPredicate(SLOT_VALIDATOR,
                CompactRangedCuriosCompat::isValidCompactSlotItem);

            // Registry contents are complete by common setup, including optional ET items.
            for (Item item : ForgeRegistries.ITEMS.getValues()) {
                if (!isEternalTalesRangedWeapon(item)) continue;
                CuriosApi.registerCurio(item, new ICurioItem() {
                    @Override
                    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
                        return HANDS_SLOT.equals(slotContext.identifier())
                            && isCompactRangedWeapon(stack);
                    }
                });
            }
        });
    }

    public static boolean isCompactRangedWeapon(ItemStack stack) {
        if (!CompactRangedWeaponProfile.isCompact(stack)) return false;
        Item item = stack.getItem();
        return isEternalTalesRangedWeapon(item);
    }

    private static boolean isValidCompactSlotItem(SlotResult result) {
        return result != null
            && HANDS_SLOT.equals(result.slotContext().identifier())
            && isCompactRangedWeapon(result.stack());
    }

    public static boolean isEternalTalesRangedWeapon(Item item) {
        if (item == null) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null || !ETERNAL_TALES_NAMESPACE.equals(id.getNamespace())) return false;
        if (item instanceof BowItem || item instanceof CrossbowItem) return true;
        return isRangedRegistryPath(id.getNamespace(), id.getPath());
    }

    static boolean isRangedRegistryPath(String namespace, String path) {
        if (!ETERNAL_TALES_NAMESPACE.equals(namespace) || path == null) return false;
        String normalized = path.toLowerCase(Locale.ROOT);
        return normalized.contains("bow") || normalized.contains("crossbow");
    }
}
