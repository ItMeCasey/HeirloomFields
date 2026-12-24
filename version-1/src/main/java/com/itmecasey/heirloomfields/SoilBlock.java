package com.itmecasey.heirloomfields;

import com.itmecasey.heirloomfields.version.FarmlandBase;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Farmland that remembers its fertility. */
public final class SoilBlock extends FarmlandBase implements EntityBlock {
    public SoilBlock(Block base, Properties properties) {
        super(base, properties);
    }

    /** Farmland turns back to dirt under a solid block here, so say which of ours may stand on it. */
    @Override
    protected boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        Block above = level.getBlockState(pos.above()).getBlock();
        return above instanceof GiantBlock || above instanceof TrellisBlock || above instanceof ScarecrowBlock
                || level.getBlockState(pos.above()).is(net.minecraft.tags.BlockTags.MAINTAINS_FARMLAND)
                || super.canSurvive(state, level, pos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SoilBlockEntity(pos, state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (ChannelBlock.waters(level, pos)) {
            if (state.getValue(MOISTURE) < MAX_MOISTURE) {
                level.setBlock(pos, state.setValue(MOISTURE, MAX_MOISTURE), Block.UPDATE_CLIENTS);
            }
            return;
        }
        // Forge only keeps dry farmland for its own kind of plant, and ours go by the tag
        if (state.getValue(MOISTURE) == 0 && level.getBlockState(pos.above()).is(net.minecraft.tags.BlockTags.MAINTAINS_FARMLAND)
                && !level.isRainingAt(pos.above()) && !nearWater(level, pos)) {
            return;
        }
        super.randomTick(state, level, pos, random);
    }

    private static boolean nearWater(ServerLevel level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-4, 0, -4), pos.offset(4, 1, 4))) {
            if (level.getFluidState(near).is(net.minecraft.tags.FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** Forge asks farmland this for how fast a vanilla crop grows on it. */
    public boolean isFertile(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return state.getValue(MOISTURE) > 0;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if (ScarecrowBlock.guards(level, pos)) {
            entity.causeFallDamage(fallDistance, 1.0F, entity.damageSources().fall());
            return;
        }
        super.fallOn(level, state, pos, entity, fallDistance);
    }
}
