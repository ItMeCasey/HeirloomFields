package com.itmecasey.heirloomfields;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import com.itmecasey.heirloomfields.version.ValueInput;
import com.itmecasey.heirloomfields.version.ValueOutput;

/** The breeding bench: two seeds in, after a while one of each is used up and new seeds come out. */
public final class BenchBlockEntity extends InventoryBlockEntity {
    public static final int FIRST = 0;
    public static final int SECOND = 1;
    public static final int OUTPUT = 2;

    private int progress;
    private String pair = "";
    /** Seeds bred and waiting for room in the output slot. */
    private ItemStack waiting = ItemStack.EMPTY;

    final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return progress * 1000 / Settings.ticks(Settings.breedSeconds.get());
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public BenchBlockEntity(BlockPos pos, BlockState state) {
        super(FieldsContent.BENCH.get(), pos, state, 3);
    }

    /** How far along the breeding is, 0 to 1. */
    public double fraction() {
        return Math.min(1.0, data.get(0) / 1000.0);
    }

    public void tick(ServerLevel level) {
        ItemStack a = items.get(FIRST);
        ItemStack b = items.get(SECOND);
        if (a.isEmpty() || b.isEmpty() || !BreedingRecipe.canBreed(level, a, b)) {
            progress = 0;
            return;
        }
        String now = a.getItem() + "+" + b.getItem();
        if (!now.equals(pair)) {
            pair = now;
            progress = 0;
            waiting = ItemStack.EMPTY;
        }
        if (progress < Settings.ticks(Settings.breedSeconds.get())) {
            progress++;
            setChanged();
            return;
        }
        if (waiting.isEmpty()) {
            waiting = BreedingRecipe.breed(level, a, b, level.getRandom());
        }
        ItemStack out = items.get(OUTPUT);
        if (out.isEmpty()) {
            items.set(OUTPUT, waiting.copy());
        } else if (ItemStack.isSameItemSameComponents(out, waiting) && out.getCount() + waiting.getCount() <= out.getMaxStackSize()) {
            out.grow(waiting.getCount());
        } else {
            return;
        }
        FieldsEvents.bred(level, worldPosition, waiting.copy());
        waiting = ItemStack.EMPTY;
        a.shrink(1);
        b.shrink(1);
        progress = 0;
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.COMPOSTER_READY, SoundSource.BLOCKS, 0.8F, 1.4F);
        Effects.burst(level, worldPosition.above(), 0xFFD54F);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack out = ContainerHelper.removeItem(items, slot, count);
        setChanged();
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack.copy());
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot != OUTPUT && stack.is(BreedingRecipe.SEEDS);
    }

    /** The top fills the first parent, the four sides the second; the bred seeds come out of any face, mostly the bottom. */
    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.UP ? new int[] {FIRST, OUTPUT} : side == Direction.DOWN ? new int[] {OUTPUT}
                : new int[] {SECOND, OUTPUT};
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT;
    }

    /** Hoppers and hopper minecarts may take the bred seeds, never the parents. */
    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return slot == OUTPUT;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), waiting);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.clear();
        ContainerHelper.loadAllItems(input.tag(), items, input.registries());
        progress = input.getIntOr("progress", 0);
        pair = input.getStringOr("pair", "");
        waiting = input.read("waiting", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output.tag(), items, output.registries());
        output.putInt("progress", progress);
        output.putString("pair", pair);
        if (!waiting.isEmpty()) {
            output.store("waiting", ItemStack.CODEC, waiting);
        }
    }
}
