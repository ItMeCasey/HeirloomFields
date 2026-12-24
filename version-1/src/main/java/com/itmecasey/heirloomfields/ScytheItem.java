package com.itmecasey.heirloomfields;

import com.itmecasey.heirloomfields.version.ItemData;
import com.itmecasey.heirloomfields.version.Game;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Cuts every ripe crop around the clicked one and replants it. */
public final class ScytheItem extends Item {
    public ScytheItem(Properties properties) {
        super(properties);
    }

    /** Drops what the crop gives, less the seed that replants it; false when the drops hold no seed. */
    private static boolean dropKeepingSeed(ServerLevel level, BlockPos pos, BlockState state, Item seed) {
        boolean kept = false;
        for (ItemStack stack : Game.drops(state, level, pos, level.getBlockEntity(pos))) {
            if (!kept && stack.is(seed)) {
                stack.shrink(1);
                kept = true;
            }
            Block.popResource(level, pos, stack);
        }
        return kept;
    }

    /** Harvests one ripe crop and leaves it growing again; false when there is nothing ripe here. */
    @SuppressWarnings("deprecation") // as CropPlant.getCloneItemStack
    private static boolean cut(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CropPlant crop && CropPlant.ripe(state)) {
            if (crop.picked()) {
                crop.pick(level, pos, state);
            } else {
                boolean replanted = dropKeepingSeed(level, pos, state, crop.seed());
                level.setBlock(pos, replanted ? state.setValue(CropPlant.STAGE, 0) : level.getFluidState(pos).createLegacyBlock(),
                        Block.UPDATE_ALL);
                Soil.harvested(level, pos.below());
                FieldsEvents.harvest(level, pos, crop.species.id(), new ItemStack(Content.item(crop.species.id())));
            }
            return true;
        }
        if (state.getBlock() instanceof CropBlock vanilla && vanilla.isMaxAge(state)) {
            boolean replanted = dropKeepingSeed(level, pos, state, state.getBlock().getCloneItemStack(level, pos, state).getItem());
            level.setBlock(pos, replanted ? vanilla.getStateForAge(0) : level.getFluidState(pos).createLegacyBlock(),
                    Block.UPDATE_ALL);
            Soil.harvested(level, pos.below());
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        if (!(level.getBlockState(clicked).getBlock() instanceof CropPlant || level.getBlockState(clicked).getBlock() instanceof CropBlock
                || Soil.isFarmland(level.getBlockState(clicked)))) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            BlockPos center = Soil.isFarmland(level.getBlockState(clicked)) ? clicked.above() : clicked;
            int radius = com.itmecasey.heirloomfields.Settings.scytheRadius.get();
            int cut = 0;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
                if (cut(server, pos.immutable())) {
                    cut++;
                }
            }
            if (cut > 0) {
                server.playSound(null, clicked, Sounds.SCYTHE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                server.playSound(null, clicked, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
                wear(context.getItemInHand(), cut);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void wear(ItemStack stack, int amount) {
        int limit = com.itmecasey.heirloomfields.Settings.scytheUses.get();
        if (limit > 0) {
            int used = ItemData.uses(stack) + amount;
            if (used >= limit) {
                stack.shrink(1);
            } else {
                ItemData.uses(stack, used);
            }
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return com.itmecasey.heirloomfields.Settings.scytheUses.get() > 0 && ItemData.uses(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(0, 13 - 13 * ItemData.uses(stack) / Math.max(1, com.itmecasey.heirloomfields.Settings.scytheUses.get()));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x5FD35F;
    }
}
