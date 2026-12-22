package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What is loaded on a hand station and how far the next item has got. */
public final class StationBlockEntity extends BlockEntity {
    private ItemStack input = ItemStack.EMPTY;
    private int strokes;

    public StationBlockEntity(BlockPos pos, BlockState state) {
        super(FieldsContent.STATION.get(), pos, state);
    }

    public ItemStack input() {
        return input;
    }

    public int strokes() {
        return strokes;
    }

    private ProcessingRecipe recipe(ServerLevel level, ItemStack stack) {
        ProcessingRecipe.Kind kind = ((StationBlock) getBlockState().getBlock()).kind;
        return stack.isEmpty() ? null : level.getServer().getRecipeManager()
                .getRecipeFor(kind.type, new SingleRecipeInput(stack), level).map(holder -> holder.value()).orElse(null);
    }

    /** Moves what fits of {@code stack} onto the station; false when it takes nothing. */
    public boolean load(ServerLevel level, ItemStack stack) {
        if (recipe(level, stack) == null || !input.isEmpty() && !ItemStack.isSameItemSameComponents(input, stack)) {
            return false;
        }
        int moved = Math.min(stack.getCount(), stack.getMaxStackSize() - input.getCount());
        if (moved <= 0) {
            return false;
        }
        if (input.isEmpty()) {
            input = stack.split(moved);
            strokes = 0;
        } else {
            input.grow(moved);
            stack.shrink(moved);
        }
        update(level);
        return true;
    }

    /** One turn or strike; false when there is nothing to work. */
    public boolean stroke(ServerLevel level) {
        ProcessingRecipe recipe = recipe(level, input);
        if (recipe == null) {
            return false;
        }
        level.playSound(null, worldPosition, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.6F, 0.8F + 0.1F * (strokes % 3));
        if (++strokes >= recipe.strokesNeeded()) {
            strokes = 0;
            ItemStack result = Traits.graded(recipe.result().create(), Traits.gradeOf(input));
            input.shrink(1);
            FieldsEvents.processed(level, worldPosition, recipe.kind().id, result.copy());
            Block.popResource(level, worldPosition.above(), result);
            recipe.byproduct().ifPresent(extra -> Block.popResource(level, worldPosition.above(), extra.create()));
        }
        update(level);
        return true;
    }

    public ItemStack take() {
        ItemStack back = input;
        input = ItemStack.EMPTY;
        strokes = 0;
        if (level instanceof ServerLevel server) {
            update(server);
        }
        return back;
    }

    private void update(ServerLevel level) {
        setChanged();
        BlockState state = getBlockState();
        int stage = input.isEmpty() ? 0 : 1;
        if (state.getValue(StationBlock.STAGE) != stage) {
            level.setBlock(worldPosition, state.setValue(StationBlock.STAGE, stage), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), input);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        input = in.read("input", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        strokes = in.getIntOr("strokes", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!input.isEmpty()) {
            out.store("input", ItemStack.CODEC, input);
        }
        out.putInt("strokes", strokes);
    }
}
