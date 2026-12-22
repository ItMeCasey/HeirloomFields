package com.itmecasey.heirloomfields.neoforge;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An A-frame lattice that climbers grow on. Frames side by side join into runs, corners and crossings. */
public final class TrellisBlock extends Block {
    /** The way the ridge of a lone or straight frame runs. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    private static final Map<Direction, BooleanProperty> SIDES = Map.of(Direction.NORTH, BlockStateProperties.NORTH,
            Direction.EAST, BlockStateProperties.EAST, Direction.SOUTH, BlockStateProperties.SOUTH,
            Direction.WEST, BlockStateProperties.WEST);

    public TrellisBlock(Properties properties) {
        super(properties);
        registerDefaultState(unconnected(defaultBlockState()));
    }

    static void addProperties(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, UP);
        SIDES.values().forEach(builder::add);
    }

    static BlockState unconnected(BlockState state) {
        for (BooleanProperty side : SIDES.values()) {
            state = state.setValue(side, false);
        }
        return state.setValue(UP, false).setValue(AXIS, Direction.Axis.Z);
    }

    /** A bare trellis, or one with a climber on it. */
    public static boolean isFrame(BlockState state) {
        return state.getBlock() instanceof TrellisBlock || state.getBlock() instanceof ClimberPlant;
    }

    /** The frame as it should look among its neighbors. */
    public static BlockState connect(BlockState state, LevelReader level, BlockPos pos) {
        for (var side : SIDES.entrySet()) {
            state = state.setValue(side.getValue(), isFrame(level.getBlockState(pos.relative(side.getKey()))));
        }
        state = state.setValue(UP, isFrame(level.getBlockState(pos.above())));
        boolean alongZ = state.getValue(BlockStateProperties.NORTH) || state.getValue(BlockStateProperties.SOUTH);
        boolean alongX = state.getValue(BlockStateProperties.EAST) || state.getValue(BlockStateProperties.WEST);
        // a frame in a run keeps the run's direction after a neighbor is taken away
        return alongZ == alongX ? state : state.setValue(AXIS, alongZ ? Direction.Axis.Z : Direction.Axis.X);
    }

    /** A climber about to replace the frame or air at {@code pos}, keeping the frame's direction. */
    public static BlockState planted(BlockState climber, LevelReader level, BlockPos pos) {
        BlockState there = level.getBlockState(pos);
        return connect(isFrame(there) ? climber.setValue(AXIS, there.getValue(AXIS)) : climber, level, pos);
    }

    /** Connects a frame that was set into the world without being placed by hand. */
    static void join(BlockState state, Level level, BlockPos pos) {
        BlockState joined = connect(state, level, pos);
        if (joined != state && !level.isClientSide()) {
            level.setBlock(pos, joined, Block.UPDATE_ALL);
        }
    }

    /** The space a frame takes up: a full run, or an arm toward each joined side. */
    static VoxelShape shape(BlockState state) {
        boolean north = state.getValue(BlockStateProperties.NORTH), south = state.getValue(BlockStateProperties.SOUTH);
        boolean east = state.getValue(BlockStateProperties.EAST), west = state.getValue(BlockStateProperties.WEST);
        boolean alongZ = north || south, alongX = east || west;
        if (!alongZ && !alongX) {
            alongZ = state.getValue(AXIS) == Direction.Axis.Z;
            alongX = !alongZ;
        }
        if (alongZ != alongX) {
            return alongZ ? Block.box(1.5, 0.0, 0.0, 14.5, 16.0, 16.0) : Block.box(0.0, 0.0, 1.5, 16.0, 16.0, 14.5);
        }
        VoxelShape shape = Block.box(1.5, 0.0, 1.5, 14.5, 16.0, 14.5);
        if (north) {
            shape = Shapes.or(shape, Block.box(1.5, 0.0, 0.0, 14.5, 16.0, 8.0));
        }
        if (south) {
            shape = Shapes.or(shape, Block.box(1.5, 0.0, 8.0, 14.5, 16.0, 16.0));
        }
        if (west) {
            shape = Shapes.or(shape, Block.box(0.0, 0.0, 1.5, 8.0, 16.0, 14.5));
        }
        if (east) {
            shape = Shapes.or(shape, Block.box(8.0, 0.0, 1.5, 16.0, 16.0, 14.5));
        }
        return shape;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        addProperties(builder);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connect(defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis()),
                context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return connect(state, level, pos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean movedByPiston) {
        join(state, level, pos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape(state);
    }
}
