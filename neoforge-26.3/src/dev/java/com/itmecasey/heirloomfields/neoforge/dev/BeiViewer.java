package com.itmecasey.heirloomfields.neoforge.dev;

import com.itmecasey.heirloomfields.neoforge.compat.Pages;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.ItemStack;

/** By reflection: BEI's API jar has no way to ask what the viewer shows. */
final class BeiViewer implements Viewer {
    private static final String INDEX = "com.itmecasey.bei.index.";
    private static final String FACADE = "com.itmecasey.bei.client.ViewerFacade";

    private static Object call(String type, String method, Class<?>[] types, Object... args) {
        try {
            return Class.forName(type).getMethod(method, types).invoke(null, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object field(Object of, String name) {
        try {
            var field = of.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(of);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public String name() {
        return "bei";
    }

    @Override
    public List<String> pages(Pages.Category category) {
        return ((List<?>) call(INDEX + "RecipeIndex", "ofType", new Class<?>[] {String.class}, category.id().toString())).stream()
                .map(recipe -> (String) field(recipe, "id")).toList();
    }

    @Override
    public Set<String> recipes() {
        try {
            var byId = Class.forName(INDEX + "RecipeIndex").getDeclaredField("byId");
            byId.setAccessible(true);
            Set<String> out = new HashSet<>();
            ((Map<?, ?>) byId.get(null)).keySet().forEach(id -> out.add((String) id));
            return out;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public Set<String> items() {
        return Viewer.ids(((List<?>) call(INDEX + "ItemIndex", "entries", new Class<?>[0])).stream()
                .map(entry -> (ItemStack) field(entry, "stack")));
    }

    @Override
    public void open(Pages.Category category) {
        call(FACADE, "showCategories", new Class<?>[] {List.class}, List.of(category.id().toString()));
    }

    @Override
    public void open(ItemStack stack) {
        call(FACADE, "showRecipes", new Class<?>[] {ItemStack.class, boolean.class}, stack, false);
    }
}
