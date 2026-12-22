package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Keeps the farmland around it from being trampled. */
public final class ScarecrowBlock extends Block {
    public ScarecrowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.column(8.0, 0.0, 16.0);
    }

    public static boolean guards(Level level, BlockPos soil) {
        int r = Settings.scarecrowRadius.get();
        if (r == 0) {
            return false;
        }
        Block scarecrow = Content.block("scarecrow");
        for (BlockPos pos : BlockPos.betweenClosed(soil.offset(-r, 0, -r), soil.offset(r, 3, r))) {
            if (level.getBlockState(pos).is(scarecrow)) {
                return true;
            }
        }
        return false;
    }
}
