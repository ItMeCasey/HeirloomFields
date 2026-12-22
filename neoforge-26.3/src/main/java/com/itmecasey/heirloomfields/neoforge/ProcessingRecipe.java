package com.itmecasey.heirloomfields.neoforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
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
            MapCodec<ProcessingRecipe> map = RecordCodecBuilder.mapCodec(i -> i.group(
                    Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
                    Ingredient.CODEC.fieldOf("ingredient").forGetter(ProcessingRecipe::ingredient),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(ProcessingRecipe::result),
                    ItemStackTemplate.CODEC.optionalFieldOf("byproduct").forGetter(ProcessingRecipe::byproduct),
                    Codec.intRange(0, 1000).optionalFieldOf("strokes", 0).forGetter(r -> r.strokes))
                    .apply(i, (info, in, out, extra, strokes) -> new ProcessingRecipe(Kind.this, info, in, out, extra, strokes)));
            StreamCodec<RegistryFriendlyByteBuf, ProcessingRecipe> stream = StreamCodec.composite(
                    Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo,
                    Ingredient.CONTENTS_STREAM_CODEC, ProcessingRecipe::ingredient,
                    ItemStackTemplate.STREAM_CODEC, ProcessingRecipe::result,
                    ByteBufCodecs.optional(ItemStackTemplate.STREAM_CODEC), ProcessingRecipe::byproduct,
                    ByteBufCodecs.VAR_INT, r -> r.strokes,
                    (info, in, out, extra, strokes) -> new ProcessingRecipe(Kind.this, info, in, out, extra, strokes));
            this.serializer = new RecipeSerializer<>(map, stream);
        }

        /** The configured number of strokes, which a recipe's own "strokes" replaces. */
        public int strokes() {
            return id.equals("milling") ? Settings.millStrokes.get()
                    : id.equals("threshing") ? Settings.threshStrokes.get() : Settings.grindStrokes.get();
        }
    }

    private final Kind kind;
    private final Recipe.CommonInfo commonInfo;
    private final Ingredient ingredient;
    private final ItemStackTemplate result;
    private final Optional<ItemStackTemplate> byproduct;
    private final int strokes;

    private ProcessingRecipe(Kind kind, Recipe.CommonInfo commonInfo, Ingredient ingredient, ItemStackTemplate result,
            Optional<ItemStackTemplate> byproduct, int strokes) {
        this.kind = kind;
        this.commonInfo = commonInfo;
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
    public ItemStack assemble(SingleRecipeInput input) {
        return result.create();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return commonInfo.showNotification();
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<ProcessingRecipe> getSerializer() {
        return kind.serializer;
    }

    @Override
    public RecipeType<ProcessingRecipe> getType() {
        return kind.type;
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
