package com.worldsbeyond.core;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Stores the original cloak stack, including its dye, lining and durability NBT. */
public final class CloakBedrollBlockEntity extends BlockEntity {
    private static final String CLOAK_TAG = "StoredCloak";
    private ItemStack cloak = ItemStack.EMPTY;
    private boolean occupied;

    public CloakBedrollBlockEntity(BlockPos pos, BlockState state) {
        super(WorldsBeyondBlocks.CLOAK_BEDROLL_ENTITY.get(), pos, state);
    }

    public ItemStack getCloak() {
        return cloak;
    }

    public boolean isOccupied() {
        return occupied;
    }

    public void setOccupied(boolean occupied) {
        this.occupied = occupied;
        setChanged();
    }

    public void setCloak(ItemStack stack) {
        cloak = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Removes the stored stack from this block entity and returns it exactly once. */
    public ItemStack takeCloak() {
        ItemStack result = cloak.isEmpty() ? ItemStack.EMPTY : cloak.copy();
        cloak = ItemStack.EMPTY;
        setChanged();
        return result;
    }

    public int damageStoredCloak(int amount) {
        if (cloak.isEmpty()) return 0;
        int remaining = CloakDurabilityService.damage(cloak, amount);
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return remaining;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!cloak.isEmpty()) tag.put(CLOAK_TAG, cloak.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        cloak = tag.contains(CLOAK_TAG, CompoundTag.TAG_COMPOUND)
            ? ItemStack.of(tag.getCompound(CLOAK_TAG)) : ItemStack.EMPTY;
    }
}
