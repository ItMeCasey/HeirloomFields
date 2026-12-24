package com.itmecasey.heirloomfields;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** The one item a station works, in the container this version's recipes look at. */
public final class SingleRecipeInput extends SimpleContainer {
    public SingleRecipeInput(ItemStack stack) {
        super(stack);
    }

    public ItemStack item() {
        return getItem(0);
    }
}
