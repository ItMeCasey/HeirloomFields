package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** A climber on its trellis: it keeps the frame's shape and joins the frames beside it. */
public final class ClimberPlant extends CropPlant {
    public ClimberPlant(Species species, Properties properties) {
        super(species, Kind.TRELLIS, properties);
        registerDefaultState(TrellisBlock.unconnected(defaultBlockState()));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        TrellisBlock.addProperties(builder);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        BlockState result = super.updateShape(state, level, ticks, pos, side, neighbourPos, neighbour, random);
        return result.is(this) ? TrellisBlock.connect(result, level, pos) : result;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean movedByPiston) {
        TrellisBlock.join(state, level, pos);
    }
}
