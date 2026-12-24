package com.itmecasey.heirloomfields;

import java.util.Optional;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import com.itmecasey.heirloomfields.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** One item worked at a hand station: milled, threshed or ground. */
public final class ProcessingRecipe implements Recipe<SingleRecipeInput> {
    /** A station's recipe type and how its JSON reads. */
    public static final class Kind {
        public final String id;
        public final String station;
        public final RecipeType<ProcessingRecipe> type;
        public final RecipeSerializer<ProcessingRecipe> serializer;

        Kind(String id, String station) {
            this.id = id;
            this.station = station;
            this.type = new RecipeType<ProcessingRecipe>() {
                @Override
                public String toString() {
                    return "heirloomfields:" + id;
                }
            };
            this.serializer = new RecipeSerializer<>() {
                @Override
                public ProcessingRecipe fromJson(ResourceLocation name, JsonObject json) {
                    return new ProcessingRecipe(Kind.this, name, Ingredient.fromJson(json.get("ingredient")),
                            RecipeJson.result(GsonHelper.getAsJsonObject(json, "result")),
                            json.has("byproduct") ? Optional.of(RecipeJson.result(GsonHelper.getAsJsonObject(json, "byproduct")))
                                    : Optional.empty(), GsonHelper.getAsInt(json, "strokes", 0));
                }

                @Override
                public ProcessingRecipe fromNetwork(ResourceLocation name, FriendlyByteBuf buf) {
                    Ingredient in = Ingredient.fromNetwork(buf);
                    ItemStackTemplate out = new ItemStackTemplate(buf.readItem());
                    Optional<ItemStackTemplate> extra = buf.readBoolean() ? Optional.of(new ItemStackTemplate(buf.readItem())) : Optional.empty();
                    return new ProcessingRecipe(Kind.this, name, in, out, extra, buf.readVarInt());
                }

                @Override
                public void toNetwork(FriendlyByteBuf buf, ProcessingRecipe recipe) {
                    recipe.ingredient.toNetwork(buf);
                    buf.writeItem(recipe.result.stack());
                    buf.writeBoolean(recipe.byproduct.isPresent());
                    recipe.byproduct.ifPresent(extra -> buf.writeItem(extra.stack()));
                    buf.writeVarInt(recipe.strokes);
                }
            };
        }

        /** The configured number of strokes, which a recipe's own "strokes" replaces. */
        public int strokes() {
            return id.equals("milling") ? Settings.millStrokes.get()
                    : id.equals("threshing") ? Settings.threshStrokes.get() : Settings.grindStrokes.get();
        }
    }

    private final Kind kind;
    private final Ingredient ingredient;
    private final ItemStackTemplate result;
    private final Optional<ItemStackTemplate> byproduct;
    private final int strokes;

    private final ResourceLocation id;

    private ProcessingRecipe(Kind kind, ResourceLocation id, Ingredient ingredient, ItemStackTemplate result,
            Optional<ItemStackTemplate> byproduct, int strokes) {
        this.kind = kind;
        this.id = id;
        this.ingredient = ingredient;
        this.result = result;
        this.byproduct = byproduct;
        this.strokes = strokes;
    }

    public Kind kind() {
        return kind;
    }

    public Ingredient ingredient() {
        return ingredient;
    }

    public ItemStackTemplate result() {
        return result;
    }

    public Optional<ItemStackTemplate> byproduct() {
        return byproduct;
    }

    public int strokesNeeded() {
        return strokes > 0 ? strokes : kind.strokes();
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, RegistryAccess registries) {
        return result.create();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return result.create();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<ProcessingRecipe> getSerializer() {
        return kind.serializer;
    }

    @Override
    public RecipeType<ProcessingRecipe> getType() {
        return kind.type;
    }


}
