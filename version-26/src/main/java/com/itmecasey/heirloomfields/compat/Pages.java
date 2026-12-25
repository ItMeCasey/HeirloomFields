package com.itmecasey.heirloomfields.compat;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.BreedingRecipe;
import com.itmecasey.heirloomfields.CompostBlock;
import com.itmecasey.heirloomfields.Content;
import com.itmecasey.heirloomfields.FieldsContent;
import com.itmecasey.heirloomfields.ProcessingRecipe;
import com.itmecasey.heirloomfields.Settings;
import com.itmecasey.heirloomfields.Species;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * What every recipe viewer shows: stations, breeding, composting, what crops give and where seeds come from. The server
 * builds the pages and sends them; no viewer classes are used here.
 */
public final class Pages {
    /** The categories, in the order viewers list them. The station is an item id. */
    public enum Category {
        MILLING("hand_mill"), THRESHING("threshing_block"), GRINDING("mortar"), BREEDING("breeding_bench"),
        COMPOSTING("compost_bin"), CROPS("scythe"), MUSHROOMS("mushroom_bed"), GIANT("giant_cabbage"),
        SOURCES("minecraft:short_grass");

        private final String station;

        Category(String station) {
            this.station = station;
        }

        public Identifier id() {
            return Identifier.fromNamespaceAndPath(ModInfo.ID, name().toLowerCase(java.util.Locale.ROOT));
        }

        public Component title() {
            return Component.translatable("gui.heirloomfields." + name().toLowerCase(java.util.Locale.ROOT));
        }

        public ItemStack station() {
            return new ItemStack(Content.item(station));
        }
    }

    public static final int PAD = 6;
    public static final int INPUTS = 2;
    public static final int OUTPUTS = 6;
    public static final int WIDTH = 126;
    public static final int HEIGHT = 2 * 18 + 2 * PAD;
    public static final int ARROW_X = PAD + 2 * 18 + 5;

    public static int inputX(int slot) {
        return PAD + slot * 18;
    }

    public static int inputY() {
        return PAD + 9;
    }

    public static int outputX(int slot) {
        return WIDTH - PAD - 3 * 18 + slot % 3 * 18;
    }

    public static int outputY(int slot) {
        return PAD + slot / 3 * 18;
    }

    /** One card: up to two inputs, each a list of alternatives, and up to six outputs. */
    public record Page(Category category, Identifier id, List<List<ItemStack>> inputs, List<ItemStack> outputs) {
    }

    private static volatile List<Page> pages = List.of();

    private Pages() {
    }

    public static List<Page> pages() {
        return pages;
    }

    public static List<Page> pages(Category category) {
        return pages.stream().filter(p -> p.category() == category).toList();
    }

    public static void register() {
        BarelyCorePayloads.playToClient(PagesPayload.TYPE, PagesPayload.CODEC, (payload, player) -> pages = List.copyOf(payload.pages()));
        BarelyCoreEvents.datapackSync((player, joined) ->
                BarelyCorePayloads.sendToPlayer(player, new PagesPayload(collect(player.level().getServer()))));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModInfo.ID, path);
    }

    @SuppressWarnings({"deprecation", "removal"}) // no other call lists an ingredient's items
    private static List<ItemStack> items(Ingredient ingredient) {
        return ingredient.items().map(item -> new ItemStack(item.value())).toList();
    }

    private static ItemStack stack(String name) {
        return new ItemStack(Content.item(name));
    }

    public static List<Page> collect(MinecraftServer server) {
        List<Page> out = new ArrayList<>();
        List<RecipeHolder<?>> recipes = server.getRecipeManager().getRecipes().stream()
                .sorted(java.util.Comparator.comparing(h -> h.id().identifier().toString())).toList();
        for (RecipeHolder<?> holder : recipes) {
            Identifier id = holder.id().identifier();
            if (holder.value() instanceof ProcessingRecipe recipe) {
                Category category = recipe.kind() == FieldsContent.MILLING ? Category.MILLING
                        : recipe.kind() == FieldsContent.THRESHING ? Category.THRESHING : Category.GRINDING;
                List<ItemStack> results = new ArrayList<>(List.of(recipe.result().create()));
                recipe.byproduct().ifPresent(extra -> results.add(extra.create()));
                out.add(new Page(category, id, List.of(items(recipe.ingredient())), results));
            } else if (holder.value() instanceof BreedingRecipe recipe) {
                ItemStack result = recipe.result().create();
                out.add(new Page(Category.BREEDING, id, List.of(items(recipe.first()), items(recipe.second())),
                        List.of(result.copyWithCount(BreedingRecipe.bredCount(result)))));
            }
        }
        for (Species species : Species.ALL.values()) {
            ItemStack seed = stack(species.id() + "_seeds");
            out.add(new Page(Category.BREEDING, id("breeding/same/" + species.id()), List.of(List.of(seed), List.of(seed)),
                    List.of(seed.copyWithCount(BreedingRecipe.bredCount(seed)))));
            out.add(new Page(Category.CROPS, id("crops/" + species.id()), List.of(List.of(seed)),
                    List.of(stack(species.id()), seed)));
            if (species.giant()) {
                out.add(new Page(Category.GIANT, id("giant/" + species.id()), List.of(List.of(seed.copyWithCount(4))),
                        List.of(stack("giant_" + species.id()), stack(species.id()).copyWithCount(4))));
            }
        }
        for (String mushroom : Species.MUSHROOMS) {
            out.add(new Page(Category.MUSHROOMS, id("mushrooms/" + mushroom),
                    List.of(List.of(stack(mushroom), stack("mushroom_spawn")), mushroom.equals("shiitake")
                            ? List.of(stack("mushroom_bed"), new ItemStack(Items.MYCELIUM)) : List.of(stack("mushroom_bed"))),
                    List.of(stack(mushroom).copyWithCount(3))));
        }
        List<ItemStack> waste = BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(CompostBlock::compostable).toList();
        out.add(new Page(Category.COMPOSTING, id("composting"), List.of(waste.stream()
                .map(s -> s.copyWithCount(Math.min(s.getMaxStackSize(), Settings.compostItems.get()))).toList()),
                List.of(stack("compost").copyWithCount(Math.min(64, Settings.compostOutput.get())))));
        for (String climate : List.of("temperate", "cold", "warm", "tropical")) {
            sources(out, "grass_" + climate, new ItemStack(Items.SHORT_GRASS),
                    Species.ALL.values().stream().filter(s -> !s.flags().contains("hybrid") && s.climate().equals(climate)).toList());
        }
        sources(out, "village", new ItemStack(Items.CHEST),
                Species.ALL.values().stream().filter(s -> !s.flags().contains("hybrid")).toList());
        sources(out, "trader", new ItemStack(Items.EMERALD),
                Species.ALL.values().stream().filter(s -> s.flags().contains("trader")).toList());
        return out;
    }

    private static void sources(List<Page> out, String name, ItemStack from, List<Species> species) {
        for (int i = 0; i < species.size(); i += OUTPUTS) {
            out.add(new Page(Category.SOURCES, id("sources/" + name + "/" + i / OUTPUTS), List.of(List.of(from)),
                    species.subList(i, Math.min(i + OUTPUTS, species.size())).stream().map(s -> stack(s.id() + "_seeds")).toList()));
        }
    }
}
