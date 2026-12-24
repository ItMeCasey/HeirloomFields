package com.itmecasey.heirloomfields;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.itmecasey.heirloomfields.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Two seeds that can give a hybrid, in either order. */
public final class BreedingRecipe implements Recipe<BreedingRecipe.Pair> {
    public static final class Pair extends SimpleContainer {
        public Pair(ItemStack a, ItemStack b) {
            super(a, b);
        }
    }

    public static final TagKey<Item> SEEDS = TagKey.create(Registries.ITEM, com.itmecasey.heirloomfields.version.Ids.of("heirloomfields", "seeds"));
    public static final RecipeSerializer<BreedingRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public BreedingRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new BreedingRecipe(id, Ingredient.fromJson(json.get("first")), Ingredient.fromJson(json.get("second")),
                    RecipeJson.result(GsonHelper.getAsJsonObject(json, "result")));
        }

        @Override
        public BreedingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new BreedingRecipe(id, Ingredient.fromNetwork(buf), Ingredient.fromNetwork(buf), new ItemStackTemplate(buf.readItem()));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, BreedingRecipe recipe) {
            recipe.first.toNetwork(buf);
            recipe.second.toNetwork(buf);
            buf.writeItem(recipe.result.stack());
        }
    };

    private final ResourceLocation id;
    private final Ingredient first;
    private final Ingredient second;
    private final ItemStackTemplate result;

    private BreedingRecipe(ResourceLocation id, Ingredient first, Ingredient second, ItemStackTemplate result) {
        this.id = id;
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
                .orElse(null);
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
        return first.test(input.getItem(0)) && second.test(input.getItem(1))
                || first.test(input.getItem(1)) && second.test(input.getItem(0));
    }

    @Override
    public ItemStack assemble(Pair input, RegistryAccess registries) {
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
    public RecipeSerializer<BreedingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<BreedingRecipe> getType() {
        return FieldsContent.BREEDING;
    }


}
