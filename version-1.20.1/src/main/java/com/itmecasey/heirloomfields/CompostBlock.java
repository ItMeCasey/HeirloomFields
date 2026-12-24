package com.itmecasey.heirloomfields;

import net.minecraft.world.InteractionResult;
import net.minecraft.core.BlockPos;
import com.itmecasey.heirloomfields.version.Game;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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

/** Takes plant waste; a full bin rots for a while and gives compost. */
public final class CompostBlock extends Block implements EntityBlock {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);
    /** How high the heap of a filling bin stands, in quarters. */
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 4);
    public static final TagKey<Item> COMPOSTABLE = TagKey.create(Registries.ITEM, com.itmecasey.heirloomfields.version.Ids.of("heirloomfields", "compostable"));

    public CompostBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STAGE, 0).setValue(FILL, 0));
    }

    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE, FILL);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CompostBlockEntity(pos, state);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ModelShapes.of(state);
    }

    public static boolean compostable(ItemStack stack) {
        return stack.is(COMPOSTABLE) || Game.compostable(stack);
    }

    /** Puts one item in; false when the bin is full or will not rot it. */
    public static boolean add(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (!(level.getBlockEntity(pos) instanceof CompostBlockEntity bin) || !bin.canPlaceItem(CompostBlockEntity.INTAKE, stack)) {
            return false;
        }
        bin.setItem(CompostBlockEntity.INTAKE, stack.split(1));
        bin.setChanged();
        return true;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) == 1 && level.getBlockEntity(pos) instanceof CompostBlockEntity bin
                && bin.count() >= Settings.compostItems.get()) {
            bin.finish(level, state);
            level.playSound(null, pos, SoundEvents.COMPOSTER_READY, SoundSource.BLOCKS, 1.0F, 1.0F);
            Effects.burst(level, pos.above(), 0x8BC34A);
        }
    }

    /** A bin that holds enough since the limit was lowered starts rotting. */
    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) == 1 && level.getBlockEntity(pos) instanceof CompostBlockEntity bin
                && bin.count() >= Settings.compostItems.get() && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, Settings.ticks(Settings.compostSeconds.get()));
        }
    }

    private InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(STAGE) == 2 || !compostable(stack)) {
            return null;
        }
        if (level instanceof ServerLevel server) {
            ItemStack one = stack.copyWithCount(1);
            if (add(server, pos, one)) {
                Clamp.consume(stack, 1, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(STAGE) != 2) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof CompostBlockEntity bin) {
            InventoryBlockEntity.spit(server, pos.above(), bin.empty());
            server.playSound(null, pos, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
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
        InteractionResult result = useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);
        if (result != null) {
            return result;
        }
        return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
    }
}
