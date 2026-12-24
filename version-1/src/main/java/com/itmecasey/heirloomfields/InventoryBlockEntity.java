package com.itmecasey.heirloomfields;

import com.itmecasey.heirloomfields.version.SyncedBlockEntity;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Slots that hoppers, droppers and pipes reach. Taking and putting only move stacks; whatever follows from a change happens
 * in {@code setChanged}, which hoppers and pipes call once a move has really happened and not for one they undo.
 *
 * <p>Clients draw what is held, so a change to it is also sent to everyone who sees the block, and comes with its chunk.
 */
public abstract class InventoryBlockEntity extends SyncedBlockEntity implements WorldlyContainer {
    protected final NonNullList<ItemStack> items;
    /**
     * Set on Fabric, whose pipes work in transactions that can be undone and say so themselves once one holds. NeoForge's and
     * Forge's wrappers leave saying so to the container, as the game's own containers do.
     */
    public static boolean transactions;
    /** What clients were last told, or null before the first time. */
    private List<ItemStack> sent;

    protected InventoryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        items = NonNullList.withSize(slots, ItemStack.EMPTY);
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
        if (!out.isEmpty() && !transactions) {
            setChanged();
        }
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack.copy());
        if (!transactions) {
            setChanged();
        }
    }

    /** Hands back what was stored. Block.popResource would lose it with tile drops off. */
    static void spit(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, ItemStack stack) {
        if (!level.isClientSide() && !stack.isEmpty()) {
            level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5,
                    pos.getZ() + 0.5, stack));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return net.minecraft.world.Container.stillValidBlockEntity(this, player);
    }

    @Override
    public final void setChanged() {
        super.setChanged();
        changed();
        sync();
    }

    /** Whatever follows from a change to the slots. */
    protected void changed() {
    }

    /** Everything clients draw. */
    protected List<ItemStack> shown() {
        return items;
    }

    private void sync() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        List<ItemStack> now = shown();
        if (sent != null && sent.size() == now.size()
                && IntStream.range(0, now.size()).allMatch(i -> ItemStack.matches(sent.get(i), now.get(i)))) {
            return;
        }
        sent = now.stream().map(ItemStack::copy).toList();
        server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            Containers.dropContents(level, pos, items);
        }
    }
}
