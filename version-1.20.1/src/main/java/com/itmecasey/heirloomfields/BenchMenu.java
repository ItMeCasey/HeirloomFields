package com.itmecasey.heirloomfields;

import com.itmecasey.heirloomfields.version.BaseSlot;
import com.itmecasey.barelycore.api.inventory.MenuTransfers;
import com.itmecasey.barelycore.api.inventory.PlayerInventorySlots;
import com.itmecasey.barelycore.api.inventory.SlotRange;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Two seed slots, the bred seeds and the player's inventory. */
public final class BenchMenu extends AbstractContainerMenu {
    public static final int FIRST_X = 26;
    public static final int SECOND_X = 62;
    public static final int OUTPUT_X = 134;
    public static final int SLOT_Y = 35;

    private final Container bench;
    private final ContainerData data;

    public BenchMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(3), new SimpleContainerData(1));
    }

    public BenchMenu(int id, Inventory inventory, Container bench, ContainerData data) {
        super(FieldsContent.BENCH_MENU.type(), id);
        this.bench = bench;
        this.data = data;
        addSlot(seedSlot(BenchBlockEntity.FIRST, FIRST_X));
        addSlot(seedSlot(BenchBlockEntity.SECOND, SECOND_X));
        addSlot(new BaseSlot(bench, BenchBlockEntity.OUTPUT, OUTPUT_X, SLOT_Y, true) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new net.minecraft.world.inventory.Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new net.minecraft.world.inventory.Slot(inventory, column, 8 + column * 18, 142));
        }
        addDataSlots(data);
    }

    private Slot seedSlot(int index, int x) {
        return new BaseSlot(bench, index, x, SLOT_Y, false) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(BreedingRecipe.SEEDS);
            }
        };
    }

    /** 0 to 1000. */
    public int progress() {
        return data.get(0);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = MenuTransfers.moveBetweenMachineAndPlayer(this::moveItemStackTo, stack, new SlotRange(0, 3),
                new PlayerInventorySlots(new SlotRange(3, 30), new SlotRange(30, 39)), index);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return bench.stillValid(player);
    }
}
