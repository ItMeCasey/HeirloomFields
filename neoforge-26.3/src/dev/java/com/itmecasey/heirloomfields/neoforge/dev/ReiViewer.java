package com.itmecasey.heirloomfields.neoforge.dev;

import com.itmecasey.heirloomfields.neoforge.compat.Pages;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.world.item.ItemStack;

final class ReiViewer implements Viewer {
    @Override
    public String name() {
        return "rei";
    }

    private static String id(Display display) {
        return display.getDisplayLocation().map(Object::toString).orElse("none");
    }

    @Override
    public List<String> pages(Pages.Category category) {
        return DisplayRegistry.getInstance().getAll().entrySet().stream().filter(e -> e.getKey().getIdentifier().equals(category.id()))
                .flatMap(e -> e.getValue().stream()).map(ReiViewer::id).toList();
    }

    @Override
    public Set<String> recipes() {
        Set<String> out = new HashSet<>();
        DisplayRegistry.getInstance().getAll().values().forEach(list -> list.forEach(display -> out.add(id(display))));
        return out;
    }

    @Override
    public Set<String> items() {
        return Viewer.ids(EntryRegistry.getInstance().getEntryStacks().filter(e -> e.getValue() instanceof ItemStack)
                .map(e -> (ItemStack) e.getValue()));
    }

    @Override
    public void open(Pages.Category category) {
        ViewSearchBuilder.builder().addCategory(CategoryIdentifier.of(category.id())).open();
    }

    @Override
    public void open(ItemStack stack) {
        ViewSearchBuilder.builder().addRecipesFor(EntryStacks.of(stack)).open();
    }
}
