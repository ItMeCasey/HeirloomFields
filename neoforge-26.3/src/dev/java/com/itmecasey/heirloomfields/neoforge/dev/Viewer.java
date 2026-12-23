package com.itmecasey.heirloomfields.neoforge.dev;

import com.itmecasey.heirloomfields.neoforge.compat.Pages;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Dev only: what the compat tour asks a recipe viewer. Each viewer has its own class, so only the installed one's is loaded. */
interface Viewer {
    String name();

    /** Ids of the pages the viewer lists under one of our categories. */
    List<String> pages(Pages.Category category);

    /** Ids of every recipe the viewer has. */
    Set<String> recipes();

    /** Ids of every item in the viewer's list. */
    Set<String> items();

    void open(Pages.Category category);

    /** How the item is made. */
    void open(ItemStack stack);

    static Set<String> ids(java.util.stream.Stream<ItemStack> stacks) {
        return stacks.map(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString()).collect(Collectors.toSet());
    }
}
