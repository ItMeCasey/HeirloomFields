package com.itmecasey.heirloomfields.mixin;

import com.itmecasey.heirloomfields.SoilBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Some versions and loaders let vanilla crops and stems stand only on vanilla farmland, by name. */
@Mixin({CropBlock.class, StemBlock.class, AttachedStemBlock.class})
public abstract class CropPlacementMixin {
    @Inject(method = "mayPlaceOn", at = @At("HEAD"), cancellable = true)
    private void heirloomfields$soil(BlockState state, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> callback) {
        if (state.getBlock() instanceof SoilBlock) {
            callback.setReturnValue(true);
        }
    }
}
