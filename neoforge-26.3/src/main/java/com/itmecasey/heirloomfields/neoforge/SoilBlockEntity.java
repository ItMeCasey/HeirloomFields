package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** One farmland block's fertility. */
public final class SoilBlockEntity extends BlockEntity {
    private int fertility = -1;

    public SoilBlockEntity(BlockPos pos, BlockState state) {
        super(FieldsContent.SOIL.get(), pos, state);
    }

    int fertility() {
        return fertility < 0 ? Settings.newFertility.get() : fertility;
    }

    void set(int value) {
        fertility = value;
        setChanged();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fertility = input.getIntOr("fertility", -1);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("fertility", fertility);
    }
}
