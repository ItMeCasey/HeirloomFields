package com.itmecasey.heirloomfields.neoforge;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A crop of four stages: on farmland, up a trellis, or in a paddy's water. */
public class CropPlant extends Block implements EntityBlock, BonemealableBlock {
    public enum Kind { GROUND, TRELLIS, PADDY }

    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
    public final Species species;
    public final Kind kind;

    public CropPlant(Species species, Kind kind, Properties properties) {
        super(properties);
        this.species = species;
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(STAGE, 0));
    }

    public static boolean ripe(BlockState state) {
        return state.getValue(STAGE) == 3;
    }

    /** Ripe plants that are picked and grow again, rather than broken. */
    public boolean picked() {
        return kind == Kind.TRELLIS || species.regrows();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CropBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind == Kind.TRELLIS ? TrellisBlock.shape(state) : Block.column(14.0, 0.0, 4 + state.getValue(STAGE) * 4);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return kind == Kind.PADDY ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return switch (kind) {
            case GROUND -> below.is(BlockTags.SUPPORTS_CROPS);
            case TRELLIS -> below.is(BlockTags.SUPPORTS_CROPS) || below.is(this);
            case PADDY -> below.is(BlockTags.SUPPORTS_VEGETATION) || below.is(BlockTags.DIRT);
        };
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (side == Direction.DOWN && !canSurvive(state, level, pos)) {
            return kind == Kind.PADDY ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, side, neighbourPos, neighbour, random);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Traits traits = CropBlockEntity.traits(level, pos);
        if (level.getRawBrightness(pos, 0) < Settings.minLight.get()) {
            return;
        }
        if (random.nextDouble() >= Growth.chance(level, pos, kind, species, traits)) {
            if (ripe(state) && species.giant() && kind == Kind.GROUND) {
                Giants.tryForm(level, pos, this, random);
            }
            return;
        }
        if (!ripe(state)) {
            level.setBlock(pos, state.setValue(STAGE, state.getValue(STAGE) + 1), Block.UPDATE_CLIENTS);
        }
        if (kind == Kind.TRELLIS && state.getValue(STAGE) >= 2) {
            climb(level, pos, traits);
        }
    }

    /** Spreads into an empty trellis above, up to the configured height. */
    public void climb(ServerLevel level, BlockPos pos, Traits traits) {
        if (!(level.getBlockState(pos.above()).getBlock() instanceof TrellisBlock)) {
            return;
        }
        int height = 1;
        while (level.getBlockState(pos.below(height)).is(this)) {
            height++;
        }
        if (height < Settings.maxClimb.get()) {
            level.setBlockAndUpdate(pos.above(), TrellisBlock.planted(defaultBlockState(), level, pos.above()));
            if (level.getBlockEntity(pos.above()) instanceof CropBlockEntity entity) {
                entity.set(traits);
            }
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return !ripe(state);
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        level.setBlock(pos, state.setValue(STAGE, Math.min(3, state.getValue(STAGE) + 1)), Block.UPDATE_CLIENTS);
    }

    public Item seed() {
        return Content.item(species.id() + "_seeds");
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return CropBlockEntity.traits(level, pos).seed(new ItemStack(seed()));
    }

    /** The drop table gives the base amounts; the seed's traits, the climate and the soil change them. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
        Traits traits = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CropBlockEntity entity
                ? entity.traits() : Traits.PLAIN;
        Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
        if (origin == null) {
            return drops;
        }
        BlockPos pos = BlockPos.containing(origin);
        ServerLevel level = params.getLevel();
        Item produce = Content.item(species.id());
        Item seed = seed();
        int count = 0;
        for (var iterator = drops.iterator(); iterator.hasNext();) {
            ItemStack stack = iterator.next();
            if (stack.is(seed)) {
                traits.seed(stack);
            } else if (stack.is(produce)) {
                count += stack.getCount();
                iterator.remove();
            }
        }
        if (count > 0) {
            count += (int) Math.floor(Settings.yieldPerStar.get() * (traits.yield() - 1));
            if (kind == Kind.TRELLIS) {
                count += (int) Math.floor(Settings.trellisYield.get());
            }
            if (!Growth.likesClimate(species, level, pos)) {
                double share = 1 - (1 - Settings.wrongClimateYield.get()) * Growth.penalty(traits);
                count = Math.max(1, (int) Math.round(count * share));
            }
            int grade = traits.flavor();
            if (Soil.fertility(level, Soil.under(level, pos)) < Settings.verySlowBelow.get()) {
                grade = Math.min(grade, Settings.cappedGrade.get());
            }
            drops.add(Traits.graded(new ItemStack(produce, count), grade));
        }
        return drops;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!ripe(state) || !picked()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            pick(server, pos, state);
        }
        return InteractionResult.SUCCESS;
    }

    /** Takes the produce off a ripe plant and lets it ripen again. */
    public void pick(ServerLevel level, BlockPos pos, BlockState state) {
        Item produce = Content.item(species.id());
        List<ItemStack> picked = Block.getDrops(state, level, pos, level.getBlockEntity(pos)).stream().filter(s -> s.is(produce)).toList();
        picked.forEach(stack -> popResource(level, pos, stack.copy()));
        level.setBlock(pos, state.setValue(STAGE, 1), Block.UPDATE_CLIENTS);
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 1.0F);
        Soil.harvested(level, Soil.under(level, pos));
        picked.forEach(stack -> FieldsEvents.harvest(level, pos, species.id(), stack));
    }

    @Override
    public void playerDestroy(ServerLevel level, net.minecraft.server.level.ServerPlayer player, BlockPos pos, BlockState state,
            BlockEntity blockEntity, ItemStack tool) {
        BlockPos under = Soil.under(level, pos);
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (ripe(state)) {
            Soil.harvested(level, under);
            FieldsEvents.harvest(level, pos, species.id(), new ItemStack(Content.item(species.id())));
        }
    }
}
