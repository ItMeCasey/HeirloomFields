package com.itmecasey.heirloomfields;

import net.minecraft.world.InteractionResultHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Filled at water, it wets the farmland around where it is poured. */
public final class WateringCanItem extends Item {
    private final boolean full;

    public WateringCanItem(boolean full, Properties properties) {
        super(properties);
        this.full = full;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        if (!level.isClientSide()) {
            player.setItemInHand(hand, new ItemStack(Content.item("watering_can_full")));
            level.playSound(null, player.blockPosition(), Sounds.CAN_FILL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    /** Wets the soil around a block and may push its crops on; false when there is no farmland. */
    public static boolean pour(ServerLevel level, BlockPos clicked) {
        BlockPos center = level.getBlockState(clicked).getBlock() instanceof CropPlant ? Soil.under(level, clicked)
                : Soil.isFarmland(level.getBlockState(clicked)) ? clicked : clicked.below();
        int radius = com.itmecasey.heirloomfields.Settings.waterRadius.get();
        boolean wet = false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            if (!Soil.isFarmland(level.getBlockState(pos))) {
                continue;
            }
            Soil.convert(level, pos);
            BlockState soil = level.getBlockState(pos);
            level.setBlock(pos, soil.setValue(FarmBlock.MOISTURE, 7), Block.UPDATE_CLIENTS);
            BlockState plant = level.getBlockState(pos.above());
            if (plant.getBlock() instanceof CropPlant && !CropPlant.ripe(plant)
                    && level.getRandom().nextDouble() < com.itmecasey.heirloomfields.Settings.waterBoostChance.get()) {
                level.setBlock(pos.above(), plant.setValue(CropPlant.STAGE, plant.getValue(CropPlant.STAGE) + 1), Block.UPDATE_CLIENTS);
            }
            wet = true;
        }
        if (wet) {
            level.playSound(null, center, Sounds.CAN_POUR.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            Effects.water(level, center.above());
        }
        return wet;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!full) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!(Soil.isFarmland(state) || state.getBlock() instanceof CropPlant || Soil.isFarmland(level.getBlockState(pos.below())))) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && pour(server, pos)) {
            ItemStack stack = context.getItemInHand();
            int used = stack.getOrDefault(FieldsContent.USES.get(), 0) + 1;
            if (used >= com.itmecasey.heirloomfields.Settings.waterUses.get() && context.getPlayer() != null) {
                context.getPlayer().setItemInHand(context.getHand(), new ItemStack(Content.item("watering_can")));
            } else {
                stack.set(FieldsContent.USES.get(), used);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return full;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(0, 13 - 13 * stack.getOrDefault(FieldsContent.USES.get(), 0) / com.itmecasey.heirloomfields.Settings.waterUses.get());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x3F9FE0;
    }
}
