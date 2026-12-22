package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** How many items are in the compost bin. */
public final class CompostBlockEntity extends BlockEntity {
    private int count;

    public CompostBlockEntity(BlockPos pos, BlockState state) {
        super(FieldsContent.COMPOST.get(), pos, state);
    }

    public int count() {
        return count;
    }

    void set(int value) {
        count = value;
        setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && state.getValue(CompostBlock.STAGE) == 2) {
            Block.popResource(level, pos, new ItemStack(Content.item("compost"), Settings.compostOutput.get()));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        count = input.getIntOr("count", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("count", count);
    }
}
