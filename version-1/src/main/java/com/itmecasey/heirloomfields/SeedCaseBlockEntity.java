package com.itmecasey.heirloomfields;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.itmecasey.heirloomfields.version.ValueInput;
import com.itmecasey.heirloomfields.version.ValueOutput;
import net.minecraft.world.ContainerHelper;

/** Nine stacks of seeds. */
public final class SeedCaseBlockEntity extends InventoryBlockEntity {
    public static final int SLOTS = 9;
    private static final int[] ALL = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    public SeedCaseBlockEntity(BlockPos pos, BlockState state) {
        super(FieldsContent.SEED_CASE.get(), pos, state, SLOTS);
    }

    public ItemStack seed(int slot) {
        return items.get(slot);
    }

    /** Moves what fits of the stack into the case. */
    public void store(ItemStack stack) {
        for (int i = 0; i < SLOTS && !stack.isEmpty(); i++) {
            ItemStack held = items.get(i);
            if (held.isEmpty()) {
                items.set(i, stack.split(stack.getCount()));
            } else if (ItemStack.isSameItemSameComponents(held, stack)) {
                int moved = Math.min(stack.getCount(), held.getMaxStackSize() - held.getCount());
                held.grow(moved);
                stack.shrink(moved);
            }
        }
        setChanged();
    }

    public ItemStack takeLast() {
        for (int i = SLOTS - 1; i >= 0; i--) {
            if (!items.get(i).isEmpty()) {
                ItemStack back = items.set(i, ItemStack.EMPTY);
                setChanged();
                return back;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected void changed() {
        if (level != null && !level.isClientSide() && level.getBlockState(worldPosition).getBlock() instanceof SeedCaseBlock) {
            BlockState state = level.getBlockState(worldPosition);
            int stage = isEmpty() ? 0 : 1;
            if (state.getValue(SeedCaseBlock.STAGE) != stage) {
                level.setBlock(worldPosition, state.setValue(SeedCaseBlock.STAGE, stage), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof SeedItem;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.clear();
        ContainerHelper.loadAllItems(input.tag(), items, input.registries());
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output.tag(), items, output.registries());
    }
}
