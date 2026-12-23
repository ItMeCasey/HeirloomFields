package com.itmecasey.heirloomfields.version;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;

/** A slot, whose constructor differs between Minecraft versions. */
public class BaseSlot extends Slot {
    public BaseSlot(Container container, int index, int x, int y, boolean result) {
        super(container, index, x, y, result ? Section.RESULT : Section.INPUT);
    }
}
