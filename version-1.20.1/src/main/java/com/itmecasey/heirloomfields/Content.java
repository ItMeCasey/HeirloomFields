package com.itmecasey.heirloomfields;

import com.itmecasey.heirloomfields.version.Game;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import com.itmecasey.heirloomfields.ModInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Registers everything listed in {@code content.json}, which scripts/gen_assets.py writes from the art. */
public final class Content {
    public static final List<Supplier<Block>> BLOCKS = new ArrayList<>();
    public static final List<Supplier<Item>> ITEMS = new ArrayList<>();

    private Content() {
    }

    public static void register() {
        JsonObject content = read();
        for (JsonElement element : content.getAsJsonArray("blocks")) {
            JsonObject entry = element.getAsJsonObject();
            String id = entry.get("id").getAsString();
            String type = entry.get("type").getAsString();
            Supplier<Block> block = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK, id,
                    name -> create(id, type, BlockBehaviour.Properties.of()));
            BLOCKS.add(block);
            if (entry.get("item").getAsBoolean()) {
                item(id, properties -> new BlockItem(block.get(), properties));
            }
        }
        for (JsonElement element : content.getAsJsonArray("items")) {
            String id = element.getAsString();
            item(id, properties -> createItem(id, properties));
        }
        BarelyCoreTabs.register(ModInfo.ID, "main", Component.translatable("itemGroup." + ModInfo.ID),
                () -> item("breeding_bench"), output -> ITEMS.forEach(item -> output.accept(item.get())));
    }

    private static void item(String id, Function<Item.Properties, Item> factory) {
        ITEMS.add(BarelyCoreRegistrations.register(ModInfo.ID, Registries.ITEM, id,
                name -> factory.apply(new Item.Properties())));
    }

    private static Item createItem(String id, Item.Properties properties) {
        if (id.endsWith("_seeds") && Species.get(id.substring(0, id.length() - 6)) != null) {
            return new SeedItem(Species.get(id.substring(0, id.length() - 6)), properties);
        }
        if (Species.MUSHROOMS.contains(id) || id.equals("mushroom_spawn")) {
            return new SpawnItem(id, properties);
        }
        return switch (id) {
            case "seed_pouch" -> new PouchItem(properties.stacksTo(1));
            case "scythe" -> new ScytheItem(properties.stacksTo(1));
            case "soil_probe" -> new ProbeItem(properties.stacksTo(1));
            case "watering_can" -> new WateringCanItem(false, properties.stacksTo(1));
            case "watering_can_full" -> new WateringCanItem(true, properties.stacksTo(1));
            case "compost", "fertilizer" -> new SoilFoodItem(id.equals("fertilizer"), properties);
            case "threshing_flail" -> new Item(properties.stacksTo(1));
            default -> new Item(properties);
        };
    }

    @SuppressWarnings("deprecation") // forceSolidOff has no replacement: it keeps water and pistons treating these as open
    private static Block create(String id, String type, BlockBehaviour.Properties base) {
        // Properties calls change the object they are on, so plants' settings are applied only when a plant asks for them.
        Supplier<BlockBehaviour.Properties> plant = () -> Game.sound(base.noCollission().instabreak(), "crop").noOcclusion().randomTicks();
        return switch (type) {
            case "crop" -> new CropPlant(species(id, "_crop"), CropPlant.Kind.GROUND, plant.get());
            case "trellis_crop" -> new ClimberPlant(species(id, "_trellis"), plant.get().forceSolidOff());
            case "paddy" -> new CropPlant(Species.get("rice"), CropPlant.Kind.PADDY, plant.get());
            case "mushroom" -> new MushroomPlant(plant.get(), id.equals("shiitake_mushroom"));
            case "farmland" -> new SoilBlock(Blocks.DIRT, Game.solid(Game.sound(base.randomTicks().strength(0.6F), "gravel"), true));
            case "giant" -> new GiantBlock(Game.sound(base.strength(1.0F), "wood"));
            case "mushroom_bed" -> new Block(Game.sound(base.strength(0.6F), "rooted_dirt"));
            case "trellis" -> new TrellisBlock(Game.sound(base.strength(0.4F), "wood").noOcclusion().forceSolidOff());
            case "compost_bin" -> new CompostBlock(Game.sound(base.strength(1.5F), "wood").noOcclusion().randomTicks());
            case "seed_display_case" -> new SeedCaseBlock(Game.sound(base.strength(1.5F), "wood").noOcclusion());
            case "scarecrow" -> new ScarecrowBlock(Game.sound(base.strength(0.8F), "wood").noOcclusion().forceSolidOff());
            case "hand_mill" -> new StationBlock(FieldsContent.MILLING, Game.sound(base.strength(1.5F), "stone").noOcclusion());
            case "threshing_block" -> new StationBlock(FieldsContent.THRESHING, Game.sound(base.strength(1.5F), "wood").noOcclusion());
            case "mortar" -> new StationBlock(FieldsContent.GRINDING, Game.sound(base.strength(1.0F), "stone").noOcclusion());
            case "irrigation_channel" -> new ChannelBlock(Game.sound(base.strength(1.0F), "stone").noOcclusion());
            case "greenhouse_glass" -> new net.minecraft.world.level.block.GlassBlock(Game.solid(Game.sound(base.strength(0.3F), "glass"), false)
                    .noOcclusion().isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false)) {
            };
            case "bench" -> new BenchBlock(Game.sound(base.strength(2.0F, 3.0F), "wood").noOcclusion());
            default -> throw new IllegalStateException("content.json has an unknown block type: " + type);
        };
    }

    private static Species species(String block, String suffix) {
        return Species.get(block.substring(0, block.length() - suffix.length()));
    }

    /** A block by name: this mod's, or with a namespace any other. */
    public static Block block(String name) {
        return BuiltInRegistries.BLOCK.get(id(name));
    }

    /** An item by name: this mod's, or with a namespace any other. */
    public static Item item(String name) {
        return BuiltInRegistries.ITEM.get(id(name));
    }

    private static ResourceLocation id(String name) {
        return name.contains(":") ? com.itmecasey.heirloomfields.version.Ids.of(name) : com.itmecasey.heirloomfields.version.Ids.of(ModInfo.ID, name);
    }

    private static JsonObject read() {
        String path = "/assets/" + ModInfo.ID + "/content.json";
        try (InputStream in = Content.class.getResourceAsStream(path);
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
