package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The breeding bench: two blocks wide, placed like a bed. The clicked block is the left half; breaking either removes both. */
public final class BenchBlock extends Block {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;

    public BenchBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(PART, BedPart.FOOT));
    }

    /** Where the other half of a bench is. */
    public static BlockPos other(BlockPos pos, BlockState state) {
        Direction right = state.getValue(FACING).getCounterClockWise();
        return pos.relative(state.getValue(PART) == BedPart.FOOT ? right : right.getOpposite());
    }

    private static Direction otherSide(BlockState state) {
        Direction right = state.getValue(FACING).getCounterClockWise();
        return state.getValue(PART) == BedPart.FOOT ? right : right.getOpposite();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        BlockPos beside = other(context.getClickedPos(), state);
        Level level = context.getLevel();
        return level.getBlockState(beside).canBeReplaced(context) && level.getWorldBorder().isWithinBounds(beside) ? state : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        level.setBlockAndUpdate(other(pos, state), state.setValue(PART, BedPart.HEAD));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (side == otherSide(state) && !(neighbour.is(this) && neighbour.getValue(PART) != state.getValue(PART))) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, side, neighbourPos, neighbour, random);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // in creative, clear the left half without a drop when the right one is broken
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(PART) == BedPart.HEAD
                && level.getBlockState(other(pos, state)).is(this)) {
            level.setBlock(other(pos, state), Blocks.AIR.defaultBlockState(), 35);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }
}
