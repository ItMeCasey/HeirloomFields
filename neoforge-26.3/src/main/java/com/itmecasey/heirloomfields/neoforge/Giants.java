package com.itmecasey.heirloomfields.neoforge;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

/** A ripe 2 by 2 patch on good soil can swell into four giant blocks. */
public final class Giants {
    private Giants() {
    }

    static void tryForm(ServerLevel level, BlockPos pos, CropPlant crop, RandomSource random) {
        if (random.nextDouble() >= Settings.giantChance.get()) {
            return;
        }
        for (BlockPos corner : List.of(pos, pos.west(), pos.north(), pos.north().west())) {
            if (form(level, corner, crop)) {
                return;
            }
        }
    }

    /** Turns the patch whose north west corner this is into giants, when it is ripe and rich enough. */
    public static boolean form(ServerLevel level, BlockPos corner, CropPlant crop) {
        List<BlockPos> patch = List.of(corner, corner.east(), corner.south(), corner.south().east());
        for (BlockPos p : patch) {
            var state = level.getBlockState(p);
            if (!state.is(crop) || !CropPlant.ripe(state) || Soil.fertility(level, p.below()) < Settings.giantMinFertility.get()) {
                return false;
            }
        }
        Block giant = Content.block("giant_" + crop.species.id());
        for (BlockPos p : patch) {
            level.setBlock(p, giant.defaultBlockState(), Block.UPDATE_ALL);
            Soil.harvested(level, p.below());
        }
        Effects.burst(level, corner, 0x7BE04A);
        return true;
    }
}
