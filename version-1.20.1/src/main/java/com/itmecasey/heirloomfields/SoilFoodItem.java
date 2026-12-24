package com.itmecasey.heirloomfields;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Compost and fertilizer: used on farmland, or on the plant growing on it, they give fertility back. */
public final class SoilFoodItem extends Item {
    private final boolean strong;

    public SoilFoodItem(boolean strong, Properties properties) {
        super(properties);
        this.strong = strong;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (level.getBlockState(pos).getBlock() instanceof CropPlant) {
            pos = Soil.under(level, pos);
        }
        if (!Soil.isFarmland(level.getBlockState(pos)) || Soil.fertility(level, pos) >= 100) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            Soil.add(server, pos, strong ? com.itmecasey.heirloomfields.Settings.fertilizerRestore.get() : com.itmecasey.heirloomfields.Settings.compostRestore.get());
            server.playSound(null, pos, Sounds.SPREAD_COMPOST.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            Effects.burst(server, pos.above(), 0x8BC34A);
            Clamp.consume(context.getItemInHand(), 1, context.getPlayer());
        }
        return InteractionResult.SUCCESS;
    }
}
