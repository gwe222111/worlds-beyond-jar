package com.worldsbeyond.core;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Container type for the four potion compartments inside a material sheath. */
public final class WorldsBeyondMenus {
    private static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(ForgeRegistries.MENU_TYPES, WorldsBeyond.MOD_ID);

    public static final RegistryObject<MenuType<WeaponSheathMenu>> WEAPON_SHEATH =
        MENUS.register("weapon_sheath", () -> IForgeMenuType.create(WeaponSheathMenu::new));

    public static final RegistryObject<MenuType<PotionBeltMenu>> POTION_BELT =
        MENUS.register("potion_belt", () -> IForgeMenuType.create(PotionBeltMenu::new));

    private WorldsBeyondMenus() {}

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }
}
