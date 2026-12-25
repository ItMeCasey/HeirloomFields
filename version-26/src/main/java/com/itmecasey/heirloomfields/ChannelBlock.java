package com.itmecasey.heirloomfields;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Carries water away from a source, channel by channel, and keeps farmland near it wet. */
public final class ChannelBlock extends Block {
    public static final int DRY = 33;
    public static final IntegerProperty DISTANCE = IntegerProperty.create("distance", 0, DRY);

    public ChannelBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(DISTANCE, DRY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DISTANCE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ModelShapes.of(state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean movedByPiston) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, 2);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
        level.scheduleTick(pos, this, 2);
    }

    @SuppressWarnings({"deprecation", "removal"}) // 26.4 marks the tag, and older versions have no other
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int distance = DRY;
        for (Direction side : Direction.values()) {
            if (side == Direction.DOWN) {
                continue;
            }
            BlockPos next = pos.relative(side);
            if (level.getFluidState(next).is(FluidTags.WATER)) {
                distance = 0;
                break;
            }
            BlockState there = level.getBlockState(next);
            if (there.is(this)) {
                distance = Math.min(distance, there.getValue(DISTANCE) + 1);
            }
        }
        if (distance > Settings.channelRange.get()) {
            distance = DRY;
        }
        if (distance != state.getValue(DISTANCE)) {
            level.setBlock(pos, state.setValue(DISTANCE, distance), Block.UPDATE_ALL);
        }
    }

    public static boolean waters(LevelReader level, BlockPos soil) {
        int r = Settings.channelReach.get();
        for (BlockPos pos : BlockPos.betweenClosed(soil.offset(-r, 0, -r), soil.offset(r, 1, r))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof ChannelBlock && state.getValue(DISTANCE) < DRY) {
                return true;
            }
        }
        return false;
    }
}
