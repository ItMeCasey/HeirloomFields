package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Nine stacks of seeds. */
public final class SeedCaseBlockEntity extends BlockEntity {
    public static final int SLOTS = 9;
    private final NonNullList<ItemStack> seeds = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    public SeedCaseBlockEntity(BlockPos pos, BlockState state) {
        super(FieldsContent.SEED_CASE.get(), pos, state);
    }

    public ItemStack seed(int slot) {
        return seeds.get(slot);
    }

    /** Moves what fits of the stack into the case. */
    public void store(ItemStack stack) {
        for (int i = 0; i < SLOTS && !stack.isEmpty(); i++) {
            ItemStack held = seeds.get(i);
            if (held.isEmpty()) {
                seeds.set(i, stack.split(stack.getCount()));
            } else if (ItemStack.isSameItemSameComponents(held, stack)) {
                int moved = Math.min(stack.getCount(), held.getMaxStackSize() - held.getCount());
                held.grow(moved);
                stack.shrink(moved);
            }
        }
        update();
    }

    public ItemStack takeLast() {
        for (int i = SLOTS - 1; i >= 0; i--) {
            if (!seeds.get(i).isEmpty()) {
                ItemStack back = seeds.set(i, ItemStack.EMPTY);
                update();
                return back;
            }
        }
        return ItemStack.EMPTY;
    }

    private void update() {
        setChanged();
        int stage = seeds.stream().allMatch(ItemStack::isEmpty) ? 0 : 1;
        if (level != null && getBlockState().getValue(SeedCaseBlock.STAGE) != stage) {
            level.setBlock(worldPosition, getBlockState().setValue(SeedCaseBlock.STAGE, stage), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            Containers.dropContents(level, pos, seeds);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        seeds.clear();
        ContainerHelper.loadAllItems(input, seeds);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, seeds);
    }
}
