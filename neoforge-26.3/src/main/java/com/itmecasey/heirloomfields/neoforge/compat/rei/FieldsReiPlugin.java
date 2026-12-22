package com.itmecasey.heirloomfields.neoforge.compat.rei;

import com.itmecasey.heirloomfields.neoforge.compat.Pages;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;

/** REI. REI finds this class by its annotation, so only REI loads it. */
@REIPluginClient
public class FieldsReiPlugin implements REIClientPlugin {
    private static CategoryIdentifier<PageDisplay> id(Pages.Category category) {
        return CategoryIdentifier.of(category.id());
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        for (Pages.Category category : Pages.Category.values()) {
            registry.add(new Cards(category));
            registry.configure(id(category), config -> config.addWorkstations(EntryStacks.of(category.station())));
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (Pages.Page page : Pages.pages()) {
            registry.add(new PageDisplay(page));
        }
    }

    /** One card as REI sees it. */
    static final class PageDisplay extends BasicDisplay {
        /** These displays never travel, so the serializer only exists because REI asks every display for one. */
        private static final DisplaySerializer<PageDisplay> SERIALIZER = DisplaySerializer.of(
                MapCodec.unit(() -> {
                    throw new UnsupportedOperationException("Heirloom Fields REI displays are client-side only");
                }),
                StreamCodec.of((buf, display) -> {
                    throw new UnsupportedOperationException("Heirloom Fields REI displays are client-side only");
                }, buf -> {
                    throw new UnsupportedOperationException("Heirloom Fields REI displays are client-side only");
                }),
                false);

        private final Pages.Category category;

        PageDisplay(Pages.Page page) {
            super(page.inputs().stream().map(EntryIngredients::ofItemStacks).toList(),
                    page.outputs().stream().map(EntryIngredients::of).toList(), Optional.of(page.id()));
            this.category = page.category();
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return id(category);
        }

        @Override
        public DisplaySerializer<? extends PageDisplay> getSerializer() {
            return SERIALIZER;
        }
    }

    private static final class Cards implements DisplayCategory<PageDisplay> {
        private final Pages.Category category;

        Cards(Pages.Category category) {
            this.category = category;
        }

        @Override
        public CategoryIdentifier<? extends PageDisplay> getCategoryIdentifier() {
            return id(category);
        }

        @Override
        public Component getTitle() {
            return category.title();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(category.station());
        }

        @Override
        public int getDisplayHeight() {
            return Pages.HEIGHT + 8;
        }

        @Override
        public int getDisplayWidth(PageDisplay display) {
            return Pages.WIDTH + 8;
        }

        @Override
        public List<Widget> setupDisplay(PageDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int ox = bounds.x + 4;
            int oy = bounds.y + 4;
            List<EntryIngredient> inputs = display.getInputEntries();
            for (int i = 0; i < inputs.size(); i++) {
                widgets.add(Widgets.createSlot(new Point(ox + Pages.inputX(i) + 1, oy + Pages.inputY() + 1)).entries(inputs.get(i)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(ox + Pages.ARROW_X - 4, oy + Pages.inputY())));
            List<EntryIngredient> outputs = display.getOutputEntries();
            for (int i = 0; i < outputs.size(); i++) {
                widgets.add(Widgets.createSlot(new Point(ox + Pages.outputX(i) + 1, oy + Pages.outputY(i) + 1))
                        .entries(outputs.get(i)).markOutput());
            }
            return widgets;
        }
    }
}
