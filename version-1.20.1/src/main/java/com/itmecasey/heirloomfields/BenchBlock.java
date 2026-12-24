package com.itmecasey.heirloomfields;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The breeding bench: two blocks wide, placed like a bed. The clicked block is the left half; breaking either removes both. */
public final class BenchBlock extends Block implements EntityBlock {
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
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos,
            BlockPos neighbourPos) {
        if (side == otherSide(state) && !(neighbour.is(this) && neighbour.getValue(PART) != state.getValue(PART))) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // in creative, clear the left half without a drop when the right one is broken
        if (!level.isClientSide() && player.isCreative() && state.getValue(PART) == BedPart.HEAD
                && level.getBlockState(other(pos, state)).is(this)) {
            level.setBlock(other(pos, state), Blocks.AIR.defaultBlockState(), 35);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ModelShapes.of(state);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == BedPart.FOOT ? new BenchBlockEntity(pos, state) : new BenchSideBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || state.getValue(PART) != BedPart.FOOT ? null : (l, pos, s, entity) -> {
            if (entity instanceof BenchBlockEntity bench) {
                bench.tick((ServerLevel) l);
            }
        };
    }

    private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos foot = state.getValue(PART) == BedPart.FOOT ? pos : other(pos, state);
        if (player instanceof ServerPlayer server && level.getBlockEntity(foot) instanceof BenchBlockEntity bench) {
            FieldsContent.BENCH_MENU.open(server, Component.translatable("block.heirloomfields.breeding_bench"), foot,
                    (id, inventory, p) -> new BenchMenu(id, inventory, bench, bench.data));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof com.itmecasey.heirloomfields.version.SyncedBlockEntity entity) {
            entity.preRemoveSideEffects(pos, state);
        }
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
    }
}
