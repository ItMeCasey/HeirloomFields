package com.itmecasey.heirloomfields;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.itmecasey.heirloomfields.version.ValueInput;
import com.itmecasey.heirloomfields.version.ValueOutput;

/**
 * How much is in the compost bin. Waste goes into the intake slot and is counted as soon as the move is final; the compost of
 * a finished bin waits in the second slot.
 */
public final class CompostBlockEntity extends InventoryBlockEntity {
    public static final int INTAKE = 0;
    public static final int OUTPUT = 1;

    /** How many of the last things put in are remembered, to show them on the heap. */
    private static final int SHOWN_SCRAPS = 8;

    private int count;
    private final List<ItemStack> scraps = new ArrayList<>();

    public CompostBlockEntity(BlockPos pos, BlockState state) {
        super(FieldsContent.COMPOST.get(), pos, state, 2);
    }

    public int count() {
        return count;
    }

    public List<ItemStack> scraps() {
        return scraps;
    }

    public ItemStack output() {
        return items.get(OUTPUT);
    }

    @Override
    public List<ItemStack> shown() {
        List<ItemStack> out = new ArrayList<>(scraps);
        out.add(items.get(OUTPUT));
        return out;
    }

    private static ItemStack compost() {
        return new ItemStack(Content.item("compost"), Settings.compostOutput.get());
    }

    /** The bin has rotted: its compost is ready to take. */
    void finish(ServerLevel level, BlockState state) {
        items.set(OUTPUT, compost());
        scraps.clear();
        level.setBlock(worldPosition, state.setValue(CompostBlock.STAGE, 2).setValue(CompostBlock.FILL, 0), Block.UPDATE_CLIENTS);
        setChanged();
    }

    /** What a player gets from a finished bin, leaving it empty. */
    ItemStack empty() {
        ItemStack out = items.set(OUTPUT, ItemStack.EMPTY);
        setChanged();
        return out.isEmpty() ? compost() : out;
    }

    @Override
    public void changed() {
        if (!(level instanceof ServerLevel server) || !(server.getBlockState(worldPosition).getBlock() instanceof CompostBlock)) {
            return;
        }
        BlockState state = server.getBlockState(worldPosition);
        ItemStack waste = items.get(INTAKE);
        if (!waste.isEmpty()) {
            items.set(INTAKE, ItemStack.EMPTY);
            count += waste.getCount();
            for (int i = Math.min(waste.getCount(), SHOWN_SCRAPS); i > 0; i--) {
                scraps.add(waste.copyWithCount(1));
            }
            while (scraps.size() > SHOWN_SCRAPS) {
                scraps.remove(0);
            }
            int fill = com.itmecasey.heirloomfields.Clamp.of(com.itmecasey.heirloomfields.Clamp.ceilDiv(count * 4, Settings.compostItems.get()), 1, 4);
            server.setBlock(worldPosition, state.setValue(CompostBlock.STAGE, 1).setValue(CompostBlock.FILL, fill), Block.UPDATE_CLIENTS);
            server.playSound(null, worldPosition, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (count >= Settings.compostItems.get()) {
                server.scheduleTick(worldPosition, state.getBlock(), Settings.ticks(Settings.compostSeconds.get()));
            }
        } else if (state.getValue(CompostBlock.STAGE) == 2 && items.get(OUTPUT).isEmpty()) {
            count = 0;
            server.setBlock(worldPosition, state.setValue(CompostBlock.STAGE, 0), Block.UPDATE_CLIENTS);
        } else if (state.getValue(CompostBlock.STAGE) == 0 && !items.get(OUTPUT).isEmpty()) {
            // a hopper that could not place what it took puts it back
            server.setBlock(worldPosition, state.setValue(CompostBlock.STAGE, 2), Block.UPDATE_CLIENTS);
        }
    }

    /** Room left for waste, which is all a move into the bin can use. */
    @Override
    public int getMaxStackSize() {
        return Math.max(0, Settings.compostItems.get() - count);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INTAKE && getBlockState().getValue(CompostBlock.STAGE) != 2 && count < Settings.compostItems.get()
                && CompostBlock.compostable(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return new int[] {INTAKE, OUTPUT};
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT;
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return slot == OUTPUT;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && state.getValue(CompostBlock.STAGE) == 2) {
            spit(level, pos, items.get(OUTPUT).isEmpty() ? compost() : items.get(OUTPUT));
        }
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        count = input.getIntOr("count", 0);
        scraps.clear();
        input.read("scraps", ItemStack.CODEC.listOf()).ifPresent(scraps::addAll);
        items.set(OUTPUT, input.read("output", ItemStack.CODEC).orElse(ItemStack.EMPTY));
    }

    @Override
    public void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("count", count);
        output.store("scraps", ItemStack.CODEC.listOf(), List.copyOf(scraps));
        if (!items.get(OUTPUT).isEmpty()) {
            output.store("output", ItemStack.CODEC, items.get(OUTPUT));
        }
    }
}
