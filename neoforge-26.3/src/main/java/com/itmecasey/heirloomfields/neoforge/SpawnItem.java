package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** A mushroom, or spawn of a random one: used on top of a mushroom bed it starts a new growth. */
public final class SpawnItem extends Item {
    private final String kind;

    public SpawnItem(String kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos bed = context.getClickedPos();
        if (context.getClickedFace() != Direction.UP || !level.getBlockState(bed).is(Content.block("mushroom_bed"))
                || !level.getBlockState(bed.above()).isAir()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            String mushroom = kind.equals("mushroom_spawn")
                    ? Species.MUSHROOMS.get(level.getRandom().nextInt(Species.MUSHROOMS.size())) : kind;
            level.setBlockAndUpdate(bed.above(), Content.block(mushroom + "_mushroom").defaultBlockState());
            level.playSound(null, bed, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 0.8F);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.SUCCESS;
    }
}
