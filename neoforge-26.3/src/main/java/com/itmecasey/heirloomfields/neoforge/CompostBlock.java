package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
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
    public static final TagKey<Item> COMPOSTABLE = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("heirloomfields", "compostable"));

    public CompostBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CompostBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.column(16.0, 0.0, 14.0);
    }

    public static boolean compostable(ItemStack stack) {
        return stack.is(COMPOSTABLE) || stack.has(DataComponents.COMPOSTABLE);
    }

    /** Puts one item in; false when the bin is full or will not rot it. */
    public static boolean add(ServerLevel level, BlockPos pos, ItemStack stack) {
        BlockState state = level.getBlockState(pos);
        if (!(level.getBlockEntity(pos) instanceof CompostBlockEntity bin) || state.getValue(STAGE) == 2
                || bin.count() >= Settings.compostItems.get() || !compostable(stack)) {
            return false;
        }
        stack.shrink(1);
        bin.set(bin.count() + 1);
        level.setBlock(pos, state.setValue(STAGE, 1), Block.UPDATE_CLIENTS);
        level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (bin.count() >= Settings.compostItems.get()) {
            level.scheduleTick(pos, state.getBlock(), Settings.ticks(Settings.compostSeconds.get()));
        }
        return true;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) == 1 && level.getBlockEntity(pos) instanceof CompostBlockEntity bin
                && bin.count() >= Settings.compostItems.get()) {
            level.setBlock(pos, state.setValue(STAGE, 2), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.COMPOSTER_READY, SoundSource.BLOCKS, 1.0F, 1.0F);
            Effects.burst(level, pos.above(), 0x8BC34A);
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(STAGE) == 2 || !compostable(stack)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level instanceof ServerLevel server) {
            ItemStack one = stack.copyWithCount(1);
            if (add(server, pos, one)) {
                stack.consume(1, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(STAGE) != 2) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof CompostBlockEntity bin) {
            popResource(server, pos.above(), new ItemStack(Content.item("compost"), Settings.compostOutput.get()));
            bin.set(0);
            server.setBlock(pos, state.setValue(STAGE, 0), Block.UPDATE_CLIENTS);
            server.playSound(null, pos, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }
}
