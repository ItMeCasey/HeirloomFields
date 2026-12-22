package com.itmecasey.heirloomfields.neoforge;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The hand mill, threshing block and mortar. Right click with something they work on to load it, then turn the mill or grind
 * with an empty hand, or strike the threshing block with a flail. Sneaking takes the load back.
 */
public final class StationBlock extends Block implements EntityBlock {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 1);
    public final ProcessingRecipe.Kind kind;

    public StationBlock(ProcessingRecipe.Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StationBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.column(14.0, 0.0, kind == FieldsContent.GRINDING ? 9.0 : 12.0);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean flail = kind == FieldsContent.THRESHING && stack.is(Content.item("threshing_flail"));
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof StationBlockEntity station)) {
            return InteractionResult.PASS;
        }
        if (flail) {
            station.stroke(server);
            return InteractionResult.SUCCESS;
        }
        return station.load(server, stack) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof StationBlockEntity station) {
            if (player.isShiftKeyDown() || kind == FieldsContent.THRESHING) {
                // finished goods first, then on the next use the load
                List<ItemStack> back = station.takeResults();
                for (ItemStack stack : back.isEmpty() ? List.of(station.take()) : back) {
                    if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                        popResource(server, pos.above(), stack);
                    }
                }
            } else if (station.stroke(server)) {
                server.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 1.3F);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
