package com.itmecasey.heirloomfields.dev;

import com.itmecasey.heirloomfields.compat.Pages;
import com.itmecasey.heirloomfields.compat.jei.FieldsJeiPlugin;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;

final class JeiViewer implements Viewer {
    private static IJeiRuntime runtime() {
        try {
            var field = FieldsJeiPlugin.class.getDeclaredField("runtime");
            field.setAccessible(true);
            return (IJeiRuntime) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static IRecipeType<Pages.Page> type(Pages.Category category) {
        return IRecipeType.create(category.id(), Pages.Page.class);
    }

    @Override
    public String name() {
        return "jei";
    }

    @Override
    public List<String> pages(Pages.Category category) {
        return runtime().getRecipeManager().createRecipeLookup(type(category)).get().map(p -> p.id().toString()).toList();
    }

    @Override
    public Set<String> recipes() {
        Set<String> out = new HashSet<>();
        runtime().getRecipeManager().createRecipeCategoryLookup().get().forEach(category -> add(out, category));
        return out;
    }

    private static <T> void add(Set<String> out, IRecipeCategory<T> category) {
        runtime().getRecipeManager().createRecipeLookup(category.getRecipeType()).get().forEach(recipe -> {
            var id = category.getIdentifier(recipe);
            if (id != null) {
                out.add(id.toString());
            }
        });
    }

    @Override
    public Set<String> items() {
        return Viewer.ids(runtime().getIngredientManager().getAllItemStacks().stream());
    }

    @SuppressWarnings("removal") // the replacement does not exist in the older JEI this also compiles against
    @Override
    public void open(Pages.Category category) {
        runtime().getRecipesGui().showTypes(List.of(type(category)));
    }

    @SuppressWarnings("removal") // the replacement does not exist in the older JEI this also compiles against
    @Override
    public void open(ItemStack stack) {
        runtime().getRecipesGui().show(runtime().getJeiHelpers().getFocusFactory()
                .createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack));
    }
}
