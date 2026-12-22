package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The traits of the seed a crop grew from. */
public final class CropBlockEntity extends BlockEntity {
    private Traits traits = Traits.PLAIN;

    public CropBlockEntity(BlockPos pos, BlockState state) {
        super(FieldsContent.CROP.get(), pos, state);
    }

    public Traits traits() {
        return traits;
    }

    public void set(Traits traits) {
        this.traits = traits;
        setChanged();
    }

    public static Traits traits(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CropBlockEntity entity ? entity.traits : Traits.PLAIN;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        traits = input.read("traits", Traits.CODEC).orElse(Traits.PLAIN);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("traits", Traits.CODEC, traits);
    }
}
