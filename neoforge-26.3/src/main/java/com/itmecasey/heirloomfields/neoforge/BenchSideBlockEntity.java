package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The bench's right half: holds nothing, and lets hoppers and pipes reach the slots of the left half. */
public final class BenchSideBlockEntity extends BlockEntity implements WorldlyContainer {
    public BenchSideBlockEntity(BlockPos pos, BlockState state) {
        super(FieldsContent.BENCH_SIDE.get(), pos, state);
    }

    /** The half with the slots, or null while there is none. */
    public BenchBlockEntity foot() {
        if (level == null) {
            return null;
        }
        BlockState state = level.getBlockState(worldPosition);
        return state.getBlock() instanceof BenchBlock
                && level.getBlockEntity(BenchBlock.other(worldPosition, state)) instanceof BenchBlockEntity bench ? bench : null;
    }

    @Override
    public int getContainerSize() {
        return 3;
    }

    @Override
    public boolean isEmpty() {
        return foot() == null || foot().isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return foot() == null ? ItemStack.EMPTY : foot().getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return foot() == null ? ItemStack.EMPTY : foot().removeItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return foot() == null ? ItemStack.EMPTY : foot().removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (foot() != null) {
            foot().setItem(slot, stack);
        }
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (foot() != null) {
            foot().setChanged();
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return foot() != null && foot().canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return foot() != null && foot().canTakeItem(into, slot, stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return foot() == null ? new int[0] : foot().getSlotsForFace(side);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return foot() != null && foot().canTakeItemThroughFace(slot, stack, side);
    }

    @Override
    public boolean stillValid(Player player) {
        return foot() != null && foot().stillValid(player);
    }

    @Override
    public void clearContent() {
    }

    /** The left half drops the items; a container's default would drop them a second time from here. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    }
}
