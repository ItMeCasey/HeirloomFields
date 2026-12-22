package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;

/** Reads a soil's fertility and water, and the crop on it. */
public final class ProbeItem extends Item {
    public ProbeItem(Properties properties) {
        super(properties);
    }

    /** What the probe says about this spot, or null where there is no soil. */
    public static Component read(Level level, BlockPos clicked) {
        BlockPos pos = clicked;
        BlockPos crop = null;
        if (level.getBlockState(pos).getBlock() instanceof CropPlant) {
            crop = pos;
            pos = Soil.under(level, pos);
        }
        var state = level.getBlockState(pos);
        if (!Soil.isFarmland(state)) {
            return null;
        }
        MutableComponent text = Component.translatable("message.heirloomfields.fertility", Soil.fertility(level, pos))
                .append("  ").append(Component.translatable("message.heirloomfields.moisture", state.getValue(FarmlandBlock.MOISTURE)));
        if (crop == null && level.getBlockState(pos.above()).getBlock() instanceof CropPlant) {
            crop = pos.above();
        }
        if (crop != null) {
            CropPlant plant = (CropPlant) level.getBlockState(crop).getBlock();
            text.append("  ").append(Component.translatable("message.heirloomfields.crop",
                    Component.translatable("item.heirloomfields." + plant.species.id()),
                    level.getBlockState(crop).getValue(CropPlant.STAGE) * 100 / 3));
            text.append("  ").append(Component.translatable(Growth.likesClimate(plant.species, level, crop)
                    ? "message.heirloomfields.climate_good" : "message.heirloomfields.climate_bad"));
        }
        return text;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!Soil.isFarmland(level.getBlockState(context.getClickedPos()))
                && !(level.getBlockState(context.getClickedPos()).getBlock() instanceof CropPlant)) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            Soil.convert(level, context.getClickedPos());
            Component text = read(level, context.getClickedPos());
            if (text != null) {
                level.playSound(null, context.getClickedPos(), Sounds.SOIL_PROBE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                player.sendOverlayMessage(text);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
