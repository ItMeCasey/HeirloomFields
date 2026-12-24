package com.itmecasey.heirloomfields.mixin;

import com.itmecasey.heirloomfields.SoilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Where the growth speed asks for vanilla farmland by name, ours counts too. */
@Mixin(CropBlock.class)
public abstract class CropGrowthMixin {
    @Redirect(method = "getGrowthSpeed", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private static boolean heirloomfields$soil(BlockState state, Block block) {
        return state.is(block) || block == Blocks.FARMLAND && state.getBlock() instanceof SoilBlock;
    }
}
