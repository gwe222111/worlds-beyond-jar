package com.worldsbeyond.core;

import net.minecraft.world.item.Item;

/** Creates the right vanilla behavior class for each divine weapon archetype. */
public final class DivineWeaponFactory {
    private DivineWeaponFactory() {}

    public static Item create(DivineWeaponCatalog.Definition definition) {
        return switch (definition.archetype()) {
            case BOW -> new DivineBowItem(definition);
            case TRIDENT -> new DivineTridentItem(definition);
            default -> new DivineWeaponItem(definition);
        };
    }
}
