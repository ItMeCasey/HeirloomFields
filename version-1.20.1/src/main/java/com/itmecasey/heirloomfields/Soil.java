package com.itmecasey.heirloomfields;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Soil fertility, 0 to 100. Vanilla farmland becomes ours the first time it matters. */
public final class Soil {
    private Soil() {
    }

    public static boolean isFarmland(BlockState state) {
        return state.getBlock() instanceof SoilBlock || state.is(Blocks.FARMLAND);
    }

    /** Fertility of the block at {@code pos}; anything that is not our farmland counts as new. */
    public static int fertility(LevelReader level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SoilBlockEntity soil ? soil.fertility() : Settings.newFertility.get();
    }

    /** Sets fertility on farmland, swapping the block so its look matches. Returns false when there is no farmland. */
    public static boolean set(Level level, BlockPos pos, int fertility) {
        BlockState state = level.getBlockState(pos);
        if (!isFarmland(state)) {
            return false;
        }
        int value = com.itmecasey.heirloomfields.Clamp.of(fertility, 0, 100);
        String kind = value < Settings.poorBelow.get() ? "poor" : value >= Settings.richFrom.get() ? "rich" : "normal";
        Block block = Content.block(kind + "_farmland");
        if (!state.is(block)) {
            level.setBlock(pos, block.defaultBlockState().setValue(FarmBlock.MOISTURE, state.getValue(FarmBlock.MOISTURE)),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (level.getBlockEntity(pos) instanceof SoilBlockEntity soil) {
            soil.set(value);
        }
        return true;
    }

    public static void convert(Level level, BlockPos pos) {
        if (level.getBlockState(pos).is(Blocks.FARMLAND)) {
            set(level, pos, Settings.newFertility.get());
        }
    }

    public static boolean add(Level level, BlockPos pos, int amount) {
        return set(level, pos, fertility(level, pos) + amount);
    }

    /** A crop growing above this soil was harvested. */
    public static void harvested(Level level, BlockPos soil) {
        if (!level.isClientSide() && level.getBlockState(soil).getBlock() instanceof SoilBlock) {
            add(level, soil, -Settings.drainPerHarvest.get());
        }
    }

    /** The block a plant, or a stack of climbers, stands on. */
    public static BlockPos under(LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        while (level.getBlockState(below).getBlock() instanceof CropPlant) {
            below = below.below();
        }
        return below;
    }
}
