package com.itmecasey.heirloomfields.neoforge.compat.bei;

import com.itmecasey.bei.api.BeiPlugin;
import com.itmecasey.bei.api.CardPainter;
import com.itmecasey.bei.api.CustomRecipe;
import com.itmecasey.bei.api.IBeiPlugin;
import com.itmecasey.bei.api.ICategoryRegistration;
import com.itmecasey.bei.api.IRecipeRegistration;
import com.itmecasey.bei.api.RecipeCategory;
import com.itmecasey.heirloomfields.neoforge.compat.Pages;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Barely Enough Items. BEI finds this class by its annotation, so only BEI loads it. */
@BeiPlugin
public class FieldsBeiPlugin implements IBeiPlugin {
    private final Map<Pages.Category, RecipeCategory> categories = new EnumMap<>(Pages.Category.class);

    @Override
    public void registerCategories(ICategoryRegistration registration) {
        for (Pages.Category category : Pages.Category.values()) {
            RecipeCategory.Builder builder = RecipeCategory.builder(category.id()).title(category.title())
                    .station(category.station()).size(Pages.WIDTH, Pages.HEIGHT);
            for (int i = 0; i < Pages.INPUTS; i++) {
                builder.input(Pages.inputX(i), Pages.inputY());
            }
            for (int i = 0; i < Pages.OUTPUTS; i++) {
                builder.output(Pages.outputX(i), Pages.outputY(i));
            }
            RecipeCategory built = builder.painter(new Arrow()).build();
            categories.put(category, built);
            registration.register(built);
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (Pages.Page page : Pages.pages()) {
            CustomRecipe.Builder builder = CustomRecipe.builder().id(page.id().toString());
            for (List<ItemStack> input : page.inputs()) {
                builder.input(input);
            }
            // the second input slot stays empty on single input cards, so outputs land in their own slots
            for (int i = page.inputs().size(); i < Pages.INPUTS; i++) {
                builder.input(List.of());
            }
            page.outputs().forEach(builder::output);
            registration.add(categories.get(page.category()), builder.build());
        }
    }

    private static final class Arrow implements CardPainter {
        @Override
        public void paint(GuiGraphicsExtractor g, CustomRecipe recipe, int mouseX, int mouseY) {
            int x = Pages.ARROW_X;
            int y = Pages.inputY() + 8;
            g.fill(x, y, x + 12, y + 2, 0xFF8B8B8B);
            g.fill(x + 12, y - 3, x + 14, y + 5, 0xFF8B8B8B);
        }
    }
}
