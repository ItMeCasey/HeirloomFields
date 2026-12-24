package com.itmecasey.heirloomfields;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Where a seed can go: a trellis, a paddy's water or open air above farmland. */
public final class Planting {
    private Planting() {
    }

    /** The block this seed would become at {@code pos}, or null. */
    private static Block block(Level level, BlockPos pos, Species species) {
        BlockState there = level.getBlockState(pos);
        BlockState below = level.getBlockState(pos.below());
        if (there.getBlock() instanceof TrellisBlock) {
            return species.climber() && below.getBlock() instanceof net.minecraft.world.level.block.FarmBlock ? Content.block(species.id() + "_trellis") : null;
        }
        if (there.is(Blocks.WATER)) {
            boolean paddy = species.paddy() && there.getFluidState().isSource() && level.getBlockState(pos.above()).isAir()
                    && (below.getBlock() instanceof net.minecraft.world.level.block.FarmBlock || below.is(BlockTags.DIRT));
            return paddy ? Content.block("paddy_rice") : null;
        }
        return there.isAir() && below.getBlock() instanceof net.minecraft.world.level.block.FarmBlock ? Content.block(species.id() + "_crop") : null;
    }

    /** Plants one seed; the caller takes it from the stack. */
    public static boolean plant(Level level, BlockPos pos, Species species, Traits traits) {
        Block block = block(level, pos, species);
        if (block == null) {
            return false;
        }
        if (!level.isClientSide()) {
            Soil.convert(level, pos.below());
            BlockState state = block.defaultBlockState();
            level.setBlockAndUpdate(pos, block instanceof ClimberPlant ? TrellisBlock.planted(state, level, pos) : state);
            if (level.getBlockEntity(pos) instanceof CropBlockEntity entity) {
                entity.set(traits);
            }
            level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return true;
    }
}
