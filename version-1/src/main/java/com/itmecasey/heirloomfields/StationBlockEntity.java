package com.itmecasey.heirloomfields;

import com.itmecasey.heirloomfields.ModInfo;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.itmecasey.heirloomfields.version.ValueInput;
import com.itmecasey.heirloomfields.version.ValueOutput;

/**
 * What is loaded on a hand station and how far the next item has got. Results pop out on top, unless a hopper, container or
 * another mod's pipe touches the station: then they wait in two output slots to be taken.
 */
public final class StationBlockEntity extends InventoryBlockEntity {
    public static final int INPUT = 0;
    public static final int RESULT = 1;
    public static final int BYPRODUCT = 2;

    private int strokes;

    public StationBlockEntity(BlockPos pos, BlockState state) {
        super(FieldsContent.STATION.get(), pos, state, 3);
    }

    public ItemStack input() {
        return items.get(INPUT);
    }

    public ItemStack result() {
        return items.get(RESULT);
    }

    public ItemStack byproduct() {
        return items.get(BYPRODUCT);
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
        ItemStack input = input();
        if (recipe(level, stack) == null || !input.isEmpty() && !ItemStack.isSameItemSameComponents(input, stack)) {
            return false;
        }
        int moved = Math.min(stack.getCount(), stack.getMaxStackSize() - input.getCount());
        if (moved <= 0) {
            return false;
        }
        if (input.isEmpty()) {
            items.set(INPUT, stack.split(moved));
            strokes = 0;
        } else {
            input.grow(moved);
            stack.shrink(moved);
        }
        setChanged();
        return true;
    }

    /** One turn or strike; false when there is nothing to work or no room for what it would give. */
    public boolean stroke(ServerLevel level) {
        ItemStack input = input();
        ProcessingRecipe recipe = recipe(level, input);
        if (recipe == null) {
            return false;
        }
        ItemStack result = Traits.graded(recipe.result().create(), Traits.gradeOf(input));
        ItemStack extra = recipe.byproduct().map(template -> template.create()).orElse(ItemStack.EMPTY);
        boolean keep = collected(level);
        if (keep && !(fits(RESULT, result) && fits(BYPRODUCT, extra))) {
            return false;
        }
        ProcessingRecipe.Kind kind = recipe.kind();
        level.playSound(null, worldPosition, (kind == FieldsContent.MILLING ? Sounds.HAND_MILL
                : kind == FieldsContent.GRINDING ? Sounds.MORTAR : Sounds.FLAIL).get(), SoundSource.BLOCKS, 1.0F, 0.95F + 0.05F * (strokes % 3));
        if (++strokes >= recipe.strokesNeeded()) {
            strokes = 0;
            input.shrink(1);
            FieldsEvents.processed(level, worldPosition, recipe.kind().id, result.copy());
            if (keep) {
                store(RESULT, result);
                store(BYPRODUCT, extra);
            } else {
                InventoryBlockEntity.spit(level, worldPosition.above(), result);
                if (!extra.isEmpty()) {
                    InventoryBlockEntity.spit(level, worldPosition.above(), extra);
                }
            }
        }
        setChanged();
        return true;
    }

    /** Whether something beside the station can take results out of it: a container, or another mod's block. */
    private boolean collected(ServerLevel level) {
        for (Direction side : Direction.values()) {
            BlockEntity next = level.getBlockEntity(worldPosition.relative(side));
            if (next == null) {
                continue;
            }
            String mod = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(next.getType()).getNamespace();
            if (!mod.equals(ModInfo.ID) && (!mod.equals("minecraft") || next instanceof Container)) {
                return true;
            }
        }
        return false;
    }

    private boolean fits(int slot, ItemStack stack) {
        ItemStack held = items.get(slot);
        return stack.isEmpty() || held.isEmpty()
                || ItemStack.isSameItemSameComponents(held, stack) && held.getCount() + stack.getCount() <= held.getMaxStackSize();
    }

    private void store(int slot, ItemStack stack) {
        if (items.get(slot).isEmpty()) {
            items.set(slot, stack);
        } else {
            items.get(slot).grow(stack.getCount());
        }
    }

    /** Takes the unworked load back. */
    public ItemStack take() {
        ItemStack back = items.set(INPUT, ItemStack.EMPTY);
        setChanged();
        return back;
    }

    /** Takes the finished goods out of the output slots. */
    public List<ItemStack> takeResults() {
        List<ItemStack> back = List.of(items.set(RESULT, ItemStack.EMPTY), items.set(BYPRODUCT, ItemStack.EMPTY)).stream()
                .filter(stack -> !stack.isEmpty()).toList();
        setChanged();
        return back;
    }

    @Override
    protected void changed() {
        if (input().isEmpty()) {
            strokes = 0;
        }
        if (level instanceof ServerLevel server && server.getBlockState(worldPosition).getBlock() instanceof StationBlock) {
            BlockState state = server.getBlockState(worldPosition);
            int stage = input().isEmpty() ? 0 : 1;
            if (state.getValue(StationBlock.STAGE) != stage) {
                server.setBlock(worldPosition, state.setValue(StationBlock.STAGE, stage), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT && level instanceof ServerLevel server && recipe(server, stack) != null;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return new int[] {INPUT, RESULT, BYPRODUCT};
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot != INPUT;
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return slot != INPUT;
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.set(INPUT, in.read("input", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        items.set(RESULT, in.read("result", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        items.set(BYPRODUCT, in.read("byproduct", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        strokes = in.getIntOr("strokes", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        String[] keys = {"input", "result", "byproduct"};
        for (int slot = 0; slot < keys.length; slot++) {
            if (!items.get(slot).isEmpty()) {
                out.store(keys[slot], ItemStack.CODEC, items.get(slot));
            }
        }
        out.putInt("strokes", strokes);
    }
}
