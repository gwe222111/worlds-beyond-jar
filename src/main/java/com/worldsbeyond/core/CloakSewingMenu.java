package com.worldsbeyond.core;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.block.Block;

/** Crafting grid whose validity check is bound to the Weavers Paradise station, not a vanilla table. */
public final class CloakSewingMenu extends CraftingMenu {
    private final ContainerLevelAccess stationAccess;
    private final Block stationBlock;

    public CloakSewingMenu(int containerId, Inventory inventory,
                           ContainerLevelAccess stationAccess, Block stationBlock) {
        super(containerId, inventory, stationAccess);
        this.stationAccess = stationAccess;
        this.stationBlock = stationBlock;
    }

    @Override
    public boolean stillValid(Player player) {
        return stationBlock != null && stillValid(stationAccess, player, stationBlock);
    }
}
