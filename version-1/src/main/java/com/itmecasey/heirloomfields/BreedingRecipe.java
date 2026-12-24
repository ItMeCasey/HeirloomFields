package com.itmecasey.heirloomfields;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import com.itmecasey.heirloomfields.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Two seeds that can give a hybrid, in either order. */
public final class BreedingRecipe implements Recipe<BreedingRecipe.Pair> {
    public record Pair(ItemStack a, ItemStack b) implements RecipeInput {
        @Override
        public ItemStack getItem(int slot) {
            return slot == 0 ? a : b;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    public static final TagKey<Item> SEEDS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("heirloomfields", "seeds"));
    private static final MapCodec<BreedingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                    Ingredient.CODEC_NONEMPTY.fieldOf("first").forGetter(BreedingRecipe::first),
                    Ingredient.CODEC_NONEMPTY.fieldOf("second").forGetter(BreedingRecipe::second),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(BreedingRecipe::result))
            .apply(i, BreedingRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, BreedingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, BreedingRecipe::first,
            Ingredient.CONTENTS_STREAM_CODEC, BreedingRecipe::second,
            ItemStackTemplate.STREAM_CODEC, BreedingRecipe::result,
            BreedingRecipe::new);
    public static final RecipeSerializer<BreedingRecipe> SERIALIZER = new RecipeSerializer<>() {
            @Override
            public MapCodec<BreedingRecipe> codec() {
                return MAP_CODEC;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, BreedingRecipe> streamCodec() {
                return STREAM_CODEC;
            }
        };

    private final Ingredient first;
    private final Ingredient second;
    private final ItemStackTemplate result;

    private BreedingRecipe(Ingredient first, Ingredient second, ItemStackTemplate result) {
        this.first = first;
        this.second = second;
        this.result = result;
    }

    public Ingredient first() {
        return first;
    }

    public Ingredient second() {
        return second;
    }

    public ItemStackTemplate result() {
        return result;
    }

    private static BreedingRecipe find(ServerLevel level, ItemStack a, ItemStack b) {
        return level.getServer().getRecipeManager().getRecipeFor(FieldsContent.BREEDING, new Pair(a, b), level)
                .map(holder -> holder.value()).orElse(null);
    }

    /** Whether the bench can work on these two: the same seed twice, or a pair with a hybrid. */
    public static boolean canBreed(ServerLevel level, ItemStack a, ItemStack b) {
        return a.is(SEEDS) && b.is(SEEDS) && (a.is(b.getItem()) || find(level, a, b) != null);
    }

    /** How many of {@code out} one breeding gives; the bench and the recipe viewers both ask here. */
    public static int bredCount(ItemStack out) {
        return Math.min(Settings.bredSeeds.get(), out.getMaxStackSize());
    }

    /** The seeds these two give: rarely the hybrid, otherwise one parent's kind, with traits from both. */
    public static ItemStack breed(ServerLevel level, ItemStack a, ItemStack b, RandomSource random) {
        BreedingRecipe hybrid = find(level, a, b);
        ItemStack out = hybrid != null && random.nextDouble() < Settings.hybridChance.get() ? hybrid.result.create()
                : new ItemStack((random.nextBoolean() ? a : b).getItem());
        out.setCount(bredCount(out));
        Traits traits = Traits.of(a).cross(Traits.of(b), random);
        return out.getItem() instanceof SeedItem ? traits.seed(out) : out;
    }

    @Override
    public boolean matches(Pair input, Level level) {
        return first.test(input.a) && second.test(input.b) || first.test(input.b) && second.test(input.a);
    }

    @Override
    public ItemStack assemble(Pair input, HolderLookup.Provider registries) {
        return result.create();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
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
    public RecipeSerializer<BreedingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<BreedingRecipe> getType() {
        return FieldsContent.BREEDING;
    }


}
