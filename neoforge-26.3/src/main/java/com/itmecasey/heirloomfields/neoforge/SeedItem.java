package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class SeedItem extends Item {
    public final Species species;

    public SeedItem(Species species, Properties properties) {
        super(properties);
        this.species = species;
    }

    /** Where a seed used here goes: into the clicked trellis, or on top of the clicked block. */
    public static BlockPos target(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        if (context.getLevel().getBlockState(pos).getBlock() instanceof TrellisBlock) {
            return pos;
        }
        return context.getClickedFace() == Direction.UP ? pos.above() : null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = target(context);
        if (pos == null || !Planting.plant(context.getLevel(), pos, species, Traits.of(context.getItemInHand()))) {
            return InteractionResult.PASS;
        }
        context.getItemInHand().consume(1, context.getPlayer());
        return InteractionResult.SUCCESS;
    }
}
