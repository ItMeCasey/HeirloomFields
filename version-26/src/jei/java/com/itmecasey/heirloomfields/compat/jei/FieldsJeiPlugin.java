package com.itmecasey.heirloomfields.compat.jei;

import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.compat.Pages;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** JEI. JEI finds this class by its annotation, so only JEI loads it. */
@JeiPlugin
public class FieldsJeiPlugin implements IModPlugin {
    private static final Map<Pages.Category, IRecipeType<Pages.Page>> TYPES = new EnumMap<>(Pages.Category.class);

    static {
        for (Pages.Category category : Pages.Category.values()) {
            TYPES.put(category, IRecipeType.create(category.id(), Pages.Page.class));
        }
    }

    private static IJeiRuntime runtime;

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    /** For the dev tour: opens the milling pages. */
    @SuppressWarnings({"deprecation", "removal"}) // JEI's replacement does not exist on 26.1 and 26.2
    public static void show() {
        runtime.getRecipesGui().showTypes(List.of(TYPES.get(Pages.Category.MILLING)));
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(ModInfo.ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        for (Pages.Category category : Pages.Category.values()) {
            registration.addRecipeCategories(new Cards(category, registration.getJeiHelpers().getGuiHelper()));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        TYPES.forEach((category, type) -> registration.addRecipes(type, Pages.pages(category)));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        TYPES.forEach((category, type) -> registration.addCraftingStation(type, category.station().getItem()));
    }

    private static final class Cards implements IRecipeCategory<Pages.Page> {
        private final Pages.Category category;
        private final IDrawable icon;

        Cards(Pages.Category category, IGuiHelper gui) {
            this.category = category;
            this.icon = gui.createDrawableItemLike(category.station().getItem());
        }

        @Override
        public IRecipeType<Pages.Page> getRecipeType() {
            return TYPES.get(category);
        }

        @Override
        public Component getTitle() {
            return category.title();
        }

        @Override
        public int getWidth() {
            return Pages.WIDTH;
        }

        @Override
        public int getHeight() {
            return Pages.HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Pages.Page page, IFocusGroup focuses) {
            for (int i = 0; i < page.inputs().size(); i++) {
                builder.addInputSlot(Pages.inputX(i) + 1, Pages.inputY() + 1).setStandardSlotBackground().addItemStacks(page.inputs().get(i));
            }
            List<net.minecraft.world.item.ItemStack> outputs = page.outputs();
            for (int i = 0; i < outputs.size(); i++) {
                builder.addOutputSlot(Pages.outputX(i) + 1, Pages.outputY(i) + 1).setStandardSlotBackground().add(outputs.get(i));
            }
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, Pages.Page page, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(Pages.ARROW_X - 4, Pages.inputY());
        }

        @Override
        public Identifier getIdentifier(Pages.Page page) {
            return page.id();
        }
    }
}
