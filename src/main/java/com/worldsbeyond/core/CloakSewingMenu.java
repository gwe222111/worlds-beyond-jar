package com.worldsbeyond.core;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.block.Block;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Crafting grid whose validity check is bound to the Weavers Paradise station, not a vanilla table. */
public final class CloakSewingMenu extends CraftingMenu {
    /*
     * CraftingContainer deliberately exposes grid contents, not its owning menu.
     * Track the grid as the menu reports its contents changing, so our dynamic
     * recipes remain exclusive to this station without relying on private MC fields.
     */
    private static final Set<CraftingContainer> SEWING_GRIDS =
        Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private final ContainerLevelAccess stationAccess;
    private CraftingContainer sewingGrid;
    private final Block stationBlock;

    public CloakSewingMenu(int containerId, Inventory inventory,
                           ContainerLevelAccess stationAccess, Block stationBlock) {
        super(containerId, inventory, stationAccess);
        this.stationAccess = stationAccess;
        this.stationBlock = stationBlock;
    }

    @Override
    public void slotsChanged(Container container) {
        if (container instanceof CraftingContainer craftingContainer) {
            sewingGrid = craftingContainer;
            SEWING_GRIDS.add(craftingContainer);
        }
        super.slotsChanged(container);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (sewingGrid != null) {
            SEWING_GRIDS.remove(sewingGrid);
            sewingGrid = null;
        }
    }

    static boolean isSewingGrid(CraftingContainer inventory) {
        return inventory != null && SEWING_GRIDS.contains(inventory);
    }

    @Override
    public boolean stillValid(Player player) {
        return stationBlock != null && stillValid(stationAccess, player, stationBlock);
    }
}
