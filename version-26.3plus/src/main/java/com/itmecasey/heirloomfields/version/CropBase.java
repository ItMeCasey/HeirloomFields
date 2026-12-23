package com.itmecasey.heirloomfields.version;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The break-by-a-player hook, whose signature differs between Minecraft versions. */
public abstract class CropBase extends Block {
    protected CropBase(Properties properties) {
        super(properties);
    }

    /** Runs before the block's drops; what it returns runs after them. */
    protected abstract Runnable broken(ServerLevel level, BlockPos pos, BlockState state);

    @Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state,
            BlockEntity blockEntity, ItemStack tool) {
        Runnable after = level instanceof ServerLevel server ? broken(server, pos, state) : null;
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (after != null) {
            after.run();
        }
    }
}
