package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The breeding bench: two seeds in, after a while one of each is used up and new seeds come out. */
public final class BenchBlockEntity extends BlockEntity implements WorldlyContainer {
    public static final int FIRST = 0;
    public static final int SECOND = 1;
    public static final int OUTPUT = 2;

    private final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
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
        super(FieldsContent.BENCH.get(), pos, state);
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
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack out = ContainerHelper.removeItem(items, slot, count);
        setChanged();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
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
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            Containers.dropContents(level, pos, items);
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), waiting);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.clear();
        ContainerHelper.loadAllItems(input, items);
        progress = input.getIntOr("progress", 0);
        pair = input.getStringOr("pair", "");
        waiting = input.read("waiting", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("progress", progress);
        output.putString("pair", pair);
        if (!waiting.isEmpty()) {
            output.store("waiting", ItemStack.CODEC, waiting);
        }
    }
}
