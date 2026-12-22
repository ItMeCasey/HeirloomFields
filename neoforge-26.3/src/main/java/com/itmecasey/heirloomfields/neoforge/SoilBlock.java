package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Farmland that remembers its fertility. */
public final class SoilBlock extends FarmlandBlock implements EntityBlock {
    public SoilBlock(Block base, Properties properties) {
        super(base, properties);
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
        super.randomTick(state, level, pos, random);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        if (ScarecrowBlock.guards(level, pos)) {
            entity.causeFallDamage(fallDistance, 1.0F, entity.damageSources().fall());
            return;
        }
        super.fallOn(level, state, pos, entity, fallDistance);
    }
}
