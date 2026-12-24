package com.itmecasey.heirloomfields;

import net.minecraft.world.level.LevelAccessor;
import com.itmecasey.heirloomfields.version.Game;
import com.itmecasey.heirloomfields.version.Bonemeal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Mushrooms on a mushroom bed: they grow in the dim, are picked, and grow again. Shiitake also grows on mycelium, in any light.
 */
public final class MushroomPlant extends Block implements Bonemeal {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);

    private final boolean onMycelium;

    public MushroomPlant(Properties properties, boolean onMycelium) {
        super(properties);
        this.onMycelium = onMycelium;
        registerDefaultState(defaultBlockState().setValue(STAGE, 0));
    }

    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ModelShapes.of(state);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Content.block("mushroom_bed")) || onMycelium && below.is(Blocks.MYCELIUM);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos,
            BlockPos neighbourPos) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean lightSuits = level.getBlockState(pos.below()).is(Blocks.MYCELIUM)
                || level.getMaxLocalRawBrightness(pos) <= Settings.mushroomMaxLight.get();
        if (state.getValue(STAGE) < 2 && lightSuits
                && random.nextDouble() < Growth.mushroomChance()) {
            level.setBlock(pos, state.setValue(STAGE, state.getValue(STAGE) + 1), Block.UPDATE_CLIENTS);
        }
    }

    private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(STAGE) < 2) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            Game.drops(state, server, pos, null).forEach(stack -> popResource(server, pos, stack));
            server.setBlock(pos, state.setValue(STAGE, 0), Block.UPDATE_CLIENTS);
            server.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean canBonemeal(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(STAGE) < 2;
    }

    @Override
    public void bonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(STAGE, state.getValue(STAGE) + 1), Block.UPDATE_CLIENTS);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
    }
}
