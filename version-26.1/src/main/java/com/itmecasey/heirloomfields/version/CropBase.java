package com.itmecasey.heirloomfields.version;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The break-by-a-player hook, whose signature differs between Minecraft versions. */
public abstract class CropBase extends Block implements LiquidBlockContainer {
    protected CropBase(Properties properties) {
        super(properties);
    }

    /** Before 26.3, water washes away any plant that does not answer for itself; ours stay standing. */
    @Override
    public boolean canPlaceLiquid(LivingEntity user, BlockGetter level, BlockPos pos, BlockState state, Fluid type) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }

    /** Runs before the block's drops; what it returns runs after them. */
    protected abstract Runnable broken(ServerLevel level, BlockPos pos, BlockState state);

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
            BlockEntity blockEntity, ItemStack tool) {
        Runnable after = level instanceof ServerLevel server ? broken(server, pos, state) : null;
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (after != null) {
            after.run();
        }
    }
}
