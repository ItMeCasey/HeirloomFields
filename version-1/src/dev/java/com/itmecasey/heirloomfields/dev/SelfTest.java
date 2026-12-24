package com.itmecasey.heirloomfields.dev;

import com.itmecasey.heirloomfields.version.Game;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.*;
import com.itmecasey.heirloomfields.compat.FieldsApi;
import com.itmecasey.heirloomfields.compat.Pages;
import com.itmecasey.heirloomfields.compat.PagesPayload;
import com.itmecasey.heirloomfields.compat.Scripting;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.itmecasey.heirloomfields.TrellisBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Headless self test: runs on a real server a few seconds after startup, prints SELFTEST lines and stops the server. */
public final class SelfTest {
    private static final int Y = 200;
    private static int failures;
    private static int ticks;
    private static ServerLevel level;

    private SelfTest() {
    }

    public static void install() {
        BarelyCoreEvents.serverStarted(server -> {
            for (int x = -1; x <= 8; x++) {
                for (int z = -1; z <= 2; z++) {
                    server.overworld().setChunkForced(x, z, true);
                }
            }
        });
        BarelyCoreEvents.serverTick(server -> {
            ticks++;
            if (ticks == 100) {
                run(server);
            } else if (ticks > 100) {
                Automation.tick(server, ticks - 100);
            }
        });
    }

    static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, Y, z);
    }

    private static void set(BlockPos pos, String block) {
        level.setBlockAndUpdate(pos, Content.block(block).defaultBlockState());
    }

    private static BlockState state(BlockPos pos) {
        return level.getBlockState(pos);
    }

    private static ItemStack stack(String name, int count) {
        return new ItemStack(Content.item(name), count);
    }

    private static String id(BlockPos pos) {
        return BuiltInRegistries.BLOCK.getKey(state(pos).getBlock()).getPath();
    }

    private static List<ItemStack> dropped(BlockPos pos) {
        var items = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
        List<ItemStack> out = new ArrayList<>(items.stream().map(ItemEntity::getItem).toList());
        items.forEach(ItemEntity::discard);
        return out;
    }

    private static int count(List<ItemStack> stacks, String item) {
        return stacks.stream().filter(s -> s.is(Content.item(item))).mapToInt(ItemStack::getCount).sum();
    }

    /** Farmland at {@code pos} with the air above it cleared. */
    private static void farm(BlockPos pos) {
        level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(pos, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), 2);
    }

    private static void grow(BlockPos pos) {
        for (int i = 0; i < 4000 && state(pos).getBlock() instanceof CropPlant && !CropPlant.ripe(state(pos)); i++) {
            state(pos).randomTick(level, pos, level.getRandom());
        }
    }

    private static List<ItemStack> drops(BlockPos pos) {
        return Game.drops(state(pos), level, pos, level.getBlockEntity(pos));
    }

    private static UseOnContext use(ItemStack stack, BlockPos pos, Direction face) {
        return new UseOnContext(level, null, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false)) {
        };
    }

    private static void clear() {
        for (BlockPos pos : BlockPos.betweenClosed(-8, Y - 2, -8, 72, Y + 8, 16)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        for (BlockPos pos : BlockPos.betweenClosed(-8, Y - 3, -8, 72, Y - 3, 16)) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
        }
        level.getEntitiesOfClass(ItemEntity.class, new AABB(-8, Y - 4, -8, 72, Y + 8, 8)).forEach(ItemEntity::discard);
    }

    private static void soil() {
        BlockPos soil = at(0, 0);
        farm(soil);
        SeedItem seed = (SeedItem) Content.item("barley_seeds");
        ItemStack seeds = new ItemStack(seed, 3);
        seed.useOn(use(seeds, soil, Direction.UP));
        check("planting turns farmland into fertility 70 soil and takes a seed", id(soil).equals("normal_farmland")
                && Soil.fertility(level, soil) == 70 && id(soil.above()).equals("barley_crop") && seeds.getCount() == 2);
        grow(soil.above());
        check("a crop grows ripe on random ticks", CropPlant.ripe(state(soil.above())));
        List<ItemStack> drops = drops(soil.above());
        check("a ripe crop drops produce and seeds from its drop table", count(drops, "barley") >= 1 && count(drops, "barley_seeds") >= 1);
        Soil.set(level, soil, 45);
        Soil.harvested(level, soil);
        check("a harvest drains 10 and below 40 the soil turns poor", Soil.fertility(level, soil) == 35 && id(soil).equals("poor_farmland"));
        ItemStack compost = stack("compost", 2);
        Content.item("compost").useOn(use(compost, soil, Direction.UP));
        check("compost restores 30", Soil.fertility(level, soil) == 65 && id(soil).equals("normal_farmland") && compost.getCount() == 1);
        Content.item("fertilizer").useOn(use(stack("fertilizer", 1), soil.above(), Direction.UP));
        check("fertilizer on the crop feeds the soil under it, which turns rich", Soil.fertility(level, soil) == 100 && id(soil).equals("rich_farmland"));
        dropped(soil);
    }

    private static void traits() {
        BlockPos soil = at(3, 0);
        farm(soil);
        double temperature = Math.round(level.getBiome(soil).value().getBaseTemperature() * 100) / 100.0;
        Species good = Species.ALL.values().stream().filter(s -> temperature >= s.minTemperature() && temperature <= s.maxTemperature()
                && !s.paddy()).findFirst()
                // no crop may like a new world's biome at the test spot; what follows holds for any of them
                .orElseGet(() -> Species.ALL.values().stream().filter(s -> !s.paddy()).findFirst().orElseThrow());
        Traits best = new Traits(5, 5, 5, 1);
        Planting.plant(level, soil.above(), good, best);
        check("a planted crop keeps its seed's traits", CropBlockEntity.traits(level, soil.above()).equals(best));
        level.setBlock(soil.above(), state(soil.above()).setValue(CropPlant.STAGE, 3), 2);
        List<ItemStack> drops = drops(soil.above());
        check("five yield stars add two produce, five flavor stars grade it", count(drops, good.id()) >= 3
                && drops.stream().anyMatch(s -> s.is(Content.item(good.id())) && Traits.gradeOf(s) == 5));
        check("its seeds keep the traits", drops.stream().anyMatch(s -> s.is(Content.item(good.id() + "_seeds")) && Traits.of(s).equals(best)));
        Soil.set(level, soil, 10);
        check("exhausted soil caps the grade at 2", drops(soil.above()).stream()
                .anyMatch(s -> s.is(Content.item(good.id())) && Traits.gradeOf(s) == 2));
        Species bad = Species.ALL.values().stream().filter(s -> temperature < s.minTemperature() || temperature > s.maxTemperature())
                .findFirst().orElse(null);
        if (bad != null) {
            farm(soil);
            Planting.plant(level, soil.above(), bad, Traits.PLAIN);
            level.setBlock(soil.above(), state(soil.above()).setValue(CropPlant.STAGE, 3), 2);
            boolean one = true;
            for (int i = 0; i < 40; i++) {
                one &= count(drops(soil.above()), bad.id()) == 1;
            }
            check("the wrong climate halves the produce (" + bad.id() + " at " + temperature + ")", one);
            set(soil.above(3), "greenhouse_glass");
            check("greenhouse glass above makes the climate right", Growth.likesClimate(bad, level, soil.above()));
            level.setBlock(soil.above(3), Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static void regrow() {
        BlockPos soil = at(6, 0);
        farm(soil);
        Planting.plant(level, soil.above(), Species.get("strawberry"), Traits.PLAIN);
        grow(soil.above());
        List<String> heard = new ArrayList<>();
        new FieldsApi("test").on("harvest", e -> heard.add(e.what()));
        dropped(soil);
        ((CropPlant) state(soil.above()).getBlock()).pick(level, soil.above(), state(soil.above()));
        check("picking a ripe strawberry gives fruit, keeps the plant and drains the soil", count(dropped(soil.above()), "strawberry") >= 1
                && state(soil.above()).getValue(CropPlant.STAGE) == 1 && Soil.fertility(level, soil) == 60);
        check("scripts hear the harvest", heard.contains("strawberry"));
        FieldsEvents.clear("test");
    }

    /** What the KubeJS helper scripts do around each load, with the listeners a user's scripts would add. */
    private static void reloads() {
        BlockPos soil = at(6, 3);
        farm(soil);
        Planting.plant(level, soil.above(), Species.get("strawberry"), Traits.PLAIN);
        List<String> heard = new ArrayList<>();
        Scripting.startupScriptsLoading();
        Scripting.API.on("harvest", e -> heard.add("startup"));
        for (String load : List.of("first", "second", "third")) {
            Scripting.serverScriptsLoading();
            Scripting.API.on("harvest", e -> heard.add(load));
        }
        grow(soil.above());
        ((CropPlant) state(soil.above()).getBlock()).pick(level, soil.above(), state(soil.above()));
        check("a reload keeps startup listeners and drops the last load's " + heard, heard.equals(List.of("startup", "third")));
        heard.clear();
        Scripting.startupScriptsLoading();
        grow(soil.above());
        ((CropPlant) state(soil.above()).getBlock()).pick(level, soil.above(), state(soil.above()));
        check("reloading startup scripts starts over " + heard, heard.isEmpty());
        dropped(soil);
        try {
            Path game = Files.createTempDirectory("hf-kubejs");
            Scripting.writeKubeHelper(game);
            Path kube = game.resolve("kubejs");
            check("the KubeJS helpers call those hooks",
                    Files.readString(kube.resolve("startup_scripts/heirloomfields.js")).contains("startupScriptsLoading()")
                    && Files.readString(kube.resolve("server_scripts/heirloomfields.js")).contains("serverScriptsLoading()"));
        } catch (IOException e) {
            check("the KubeJS helpers were written " + e, false);
        }
    }

    private static void climbers() {
        BlockPos soil = at(9, 0);
        farm(soil);
        set(soil.above(), "trellis");
        set(soil.above(2), "trellis");
        boolean planted = Planting.plant(level, soil.above(), Species.get("grape"), Traits.PLAIN);
        check("grape seeds go into a trellis on farmland", planted && id(soil.above()).equals("grape_trellis"));
        check("a crop that does not climb stays off the trellis", !Planting.plant(level, soil.above(2), Species.get("barley"), Traits.PLAIN));
        grow(soil.above());
        for (int i = 0; i < 4000 && !id(soil.above(2)).equals("grape_trellis"); i++) {
            state(soil.above()).randomTick(level, soil.above(), level.getRandom());
        }
        check("the vine climbs into the trellis above", id(soil.above(2)).equals("grape_trellis"));
        check("a climber gives its trellis back when broken", count(drops(soil.above()), "trellis") == 1);
    }

    /** The rules that act a tick or a random tick later, asked directly. */
    private static void survival() {
        BlockPos climbed = at(2, 12);
        farm(climbed);
        Soil.convert(level, climbed);
        set(climbed.above(), "trellis");
        Planting.plant(level, climbed.above(), Species.get("grape"), Traits.PLAIN);
        check("soil stays under a climber", state(climbed).canSurvive(level, climbed));

        BlockPos dry = at(20, 12);
        farm(dry);
        ((SeedItem) Content.item("barley_seeds")).useOn(use(stack("barley_seeds", 1), dry, Direction.UP));
        level.setBlock(dry, state(dry).setValue(FarmBlock.MOISTURE, 0), 2);
        state(dry).randomTick(level, dry, level.getRandom());
        check("dry soil stays under our crop", state(dry).getBlock() instanceof SoilBlock);

        for (String vanilla : new String[] {"wheat", "carrots", "potatoes", "beetroots", "pumpkin_stem", "attached_melon_stem"}) {
            BlockPos soil = at(26, 12);
            farm(soil);
            Soil.convert(level, soil);
            BlockState crop = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("minecraft:" + vanilla))
                    .defaultBlockState();
            check(vanilla + " can stand on our soil", crop.canSurvive(level, soil.above()));
            level.setBlock(soil.above(), crop, 2 | 16);
            level.setBlock(soil, state(soil).setValue(FarmBlock.MOISTURE, 0), 2 | 16);
            state(soil).randomTick(level, soil, level.getRandom());
            check("dry soil stays under " + vanilla, state(soil).getBlock() instanceof SoilBlock);
            level.setBlock(soil.above(), Blocks.AIR.defaultBlockState(), 2 | 16);
        }

        BlockPos rice = at(32, 12);
        level.setBlock(rice.below(), Blocks.DIRT.defaultBlockState(), 2);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            level.setBlock(rice.relative(side), Blocks.STONE.defaultBlockState(), 2);
        }
        level.setBlock(rice, Blocks.WATER.defaultBlockState(), 2);
        Content.item("rice_seeds").useOn(use(stack("rice_seeds", 1), rice.below(), Direction.UP));
        dropped(rice);
        level.setBlockAndUpdate(rice.below(), Blocks.AIR.defaultBlockState());
        check("rice drops when its ground goes", !dropped(rice).isEmpty() && !(state(rice).getBlock() instanceof CropPlant));
    }

    private static void paddy() {
        BlockPos water = at(12, 0);
        level.setBlock(water.below(), Blocks.DIRT.defaultBlockState(), 2);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            level.setBlock(water.relative(side), Blocks.STONE.defaultBlockState(), 2);
        }
        level.setBlock(water, Blocks.WATER.defaultBlockState(), 2);
        ItemStack rice = stack("rice_seeds", 1);
        Content.item("rice_seeds").useOn(use(rice, water.below(), Direction.UP));
        check("rice seeds under water plant a paddy that keeps the water", id(water).equals("paddy_rice") && !state(water).getFluidState().isEmpty());
        grow(water);
        check("paddy rice ripens and drops rice", CropPlant.ripe(state(water)) && count(drops(water), "rice") >= 1);
        level.destroyBlock(water, false);
        check("breaking the paddy leaves the water", state(water).is(Blocks.WATER));
        check("other seeds do not go in water", !Planting.plant(level, water, Species.get("barley"), Traits.PLAIN));
        level.setBlock(water, Blocks.AIR.defaultBlockState(), 2);
    }

    private static void giants() {
        BlockPos corner = at(16, 0);
        for (BlockPos p : List.of(corner, corner.east(), corner.south(), corner.south().east())) {
            farm(p);
            Planting.plant(level, p.above(), Species.get("cabbage"), Traits.PLAIN);
            level.setBlock(p.above(), state(p.above()).setValue(CropPlant.STAGE, 3), 2);
        }
        CropPlant cabbage = (CropPlant) state(corner.above()).getBlock();
        boolean formed = Giants.form(level, corner.above(), cabbage);
        check("a ripe 2 by 2 patch on good soil turns giant", formed && id(corner.above().east().south()).equals("giant_cabbage"));
        check("farmland holds under a giant crop", state(corner).canSurvive(level, corner));
        check("a giant crop drops 3 to 5 produce", count(drops(corner.above()), "cabbage") >= 3);
    }

    private static void mushrooms() {
        BlockPos bed = at(20, 0);
        set(bed, "mushroom_bed");
        level.setBlock(bed.above(), Blocks.AIR.defaultBlockState(), 2);
        Content.item("shiitake").useOn(use(stack("shiitake", 1), bed, Direction.UP));
        check("a mushroom used on a bed starts growing", id(bed.above()).equals("shiitake_mushroom"));
        level.setBlock(bed.above(2), Blocks.STONE.defaultBlockState(), 2);
        ((MushroomPlant) state(bed.above()).getBlock()).bonemeal(level, level.getRandom(), bed.above(), state(bed.above()));
        ((MushroomPlant) state(bed.above()).getBlock()).bonemeal(level, level.getRandom(), bed.above(), state(bed.above()));
        check("a grown bed gives 2 to 3 mushrooms", count(drops(bed.above()), "shiitake") >= 2);
        level.setBlock(bed.above(), Blocks.AIR.defaultBlockState(), 2);
        Content.item("mushroom_spawn").useOn(use(stack("mushroom_spawn", 1), bed, Direction.UP));
        check("mushroom spawn starts a random mushroom", id(bed.above()).endsWith("_mushroom"));

        BlockPos fungus = at(20, 3);
        level.setBlock(fungus, Blocks.MYCELIUM.defaultBlockState(), 2);
        level.setBlock(fungus.above(), Blocks.AIR.defaultBlockState(), 2);
        Content.item("mushroom_spawn").useOn(use(stack("mushroom_spawn", 1), fungus, Direction.UP));
        check("spawn used on mycelium starts shiitake", id(fungus.above()).equals("shiitake_mushroom"));
        for (int i = 0; i < 4000 && state(fungus.above()).getValue(MushroomPlant.STAGE) < 2; i++) {
            state(fungus.above()).randomTick(level, fungus.above(), level.getRandom());
        }
        check("shiitake ripens on mycelium in full light", state(fungus.above()).getValue(MushroomPlant.STAGE) == 2);
        level.setBlock(fungus.above(), Blocks.AIR.defaultBlockState(), 2);
        Content.item("lions_mane").useOn(use(stack("lions_mane", 1), fungus, Direction.UP));
        check("other mushrooms stay off mycelium", state(fungus.above()).isAir());
    }

    /** Only plants may be walked through. */
    private static void solid() {
        BlockPos pos = at(52, 3);
        List<String> hollow = new ArrayList<>();
        for (var block : Content.BLOCKS) {
            BlockState state = block.get().defaultBlockState();
            boolean plant = state.getBlock() instanceof CropPlant && !(state.getBlock() instanceof ClimberPlant)
                    || state.getBlock() instanceof MushroomPlant;
            if (!plant && state.getCollisionShape(level, pos).isEmpty()) {
                hollow.add(BuiltInRegistries.BLOCK.getKey(block.get()).getPath());
            }
        }
        check("every block but a plant has collision " + hollow, hollow.isEmpty());
        check("our farmland stands as high as vanilla farmland", List.of("poor", "normal", "rich").stream().allMatch(kind ->
                Content.block(kind + "_farmland").defaultBlockState().getCollisionShape(level, pos).max(Direction.Axis.Y) == 15.0 / 16.0));
    }

    /** Outlines and collision follow the models, for every state. */
    private static void shapes() {
        BlockPos pos = at(52, 3);
        List<String> empty = new ArrayList<>();
        int states = 0;
        int outlines = 0;
        int collisions = 0;
        boolean cached = true;
        for (var block : Content.BLOCKS) {
            for (BlockState state : block.get().getStateDefinition().getPossibleStates()) {
                states++;
                outlines = Math.max(outlines, state.getShape(level, pos).toAabbs().size());
                collisions = Math.max(collisions, state.getCollisionShape(level, pos).toAabbs().size());
                cached &= state.getShape(level, pos) == state.getShape(level, pos);
                if (state.getShape(level, pos).isEmpty()) {
                    empty.add(state.toString());
                }
            }
        }
        check("every one of " + states + " block states has an outline " + empty.stream().limit(3).toList(), empty.isEmpty());
        check("no state has more than one box: outline " + outlines + ", collision " + collisions, outlines == 1 && collisions == 1);
        check("outlines are built once and kept", cached);
        check("a crop's outline grows with it, from the farmland up", bounds("barley_crop", "stage=0", 2, -1, 2, 14, 4, 13)
                && bounds("barley_crop", "stage=3", 2, -1, 3, 14, 15, 14));
        check("paddy rice and mushrooms stop at the block they stand on", bounds("paddy_rice", "stage=0", 0, 0, 0, 16, 5, 16)
                && bounds("shiitake_mushroom", "stage=0", 4, 0, 4, 12, 3, 11));
        check("the stations are about as big as their models", bounds("hand_mill", "", 3, 0, 3, 13, 15, 13)
                && bounds("mortar", "stage=0", 4, 0, 3, 13, 13, 13) && bounds("scarecrow", "", 3, 0, 5, 13, 28, 11)
                && bounds("seed_display_case", "stage=0", 0, 0, 0, 16, 16, 8)
                && bounds("irrigation_channel", "distance=33", 3, 0, 0, 13, 6, 16)
                && bounds("compost_bin", "stage=0", 1, 0, 1, 15, 14, 15));
        check("the bench's outline turns with it", bounds("breeding_bench", "facing=north,part=foot", 0, 0, 1, 16, 24, 16)
                && bounds("breeding_bench", "facing=east,part=foot", 0, 0, 0, 15, 24, 16));
        BlockState bare = shaped("trellis", "north=true,south=true");
        BlockState planted = shaped("grape_trellis", "stage=0,north=true,south=true");
        VoxelShape frame = bare.getCollisionShape(level, pos);
        check("a trellis run is solid along its length and too tall to step onto",
                inside(frame, 8, 0.5, 0.5) && inside(frame, 8, 15.5, 15.5) && frame.max(Direction.Axis.Y) * 16 > 9.6);
        check("a planted trellis collides like a bare one", inside(planted.getCollisionShape(level, pos), 8, 15.5, 8)
                && !planted.getCollisionShape(level, pos).isEmpty() && shaped("barley_crop", "stage=3").getCollisionShape(level, pos).isEmpty());
        BlockState giant = shaped("giant_cabbage", "");
        check("a giant crop is outlined down to the farmland and stands as a full block", bounds("giant_cabbage", "", 0, -1, 0, 16, 16, 16)
                && giant.getCollisionShape(level, pos) == Shapes.block() && giant.isSolidRender(level, pos));
    }

    /** A state of one of our blocks, from "name=value,name=value". */
    private static BlockState shaped(String block, String values) {
        BlockState state = Content.block(block).defaultBlockState();
        for (String pair : values.split(",")) {
            if (!pair.isEmpty()) {
                String[] parts = pair.split("=");
                state = with(state, Content.block(block).getStateDefinition().getProperty(parts[0]), parts[1]);
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state,
            net.minecraft.world.level.block.state.properties.Property<T> property, String value) {
        return state.setValue(property, property.getValue(value).orElseThrow());
    }

    /** Whether the outline reaches exactly this far, in pixels. */
    private static boolean bounds(String block, String values, int x0, int y0, int z0, int x1, int y1, int z1) {
        AABB box = shaped(block, values).getShape(level, at(52, 3)).bounds();
        AABB want = new AABB(x0 / 16.0, y0 / 16.0, z0 / 16.0, x1 / 16.0, y1 / 16.0, z1 / 16.0);
        if (!box.equals(want)) {
            System.out.println("SELFTEST shape of " + block + "[" + values + "] is " + box);
        }
        return box.equals(want);
    }

    private static boolean inside(VoxelShape shape, double x, double y, double z) {
        return shape.toAabbs().stream().anyMatch(box -> box.contains(x / 16, y / 16, z / 16));
    }

    private static boolean joined(BlockPos pos, boolean north, boolean east, boolean south, boolean west) {
        BlockState state = state(pos);
        return state.getValue(BlockStateProperties.NORTH) == north && state.getValue(BlockStateProperties.EAST) == east
                && state.getValue(BlockStateProperties.SOUTH) == south && state.getValue(BlockStateProperties.WEST) == west;
    }

    private static void frames() {
        BlockPos a = at(56, 0);
        farm(a);
        farm(a.east());
        set(a.above(), "trellis");
        set(a.above().east(), "trellis");
        check("trellises side by side join and turn along the run", joined(a.above(), false, true, false, false)
                && joined(a.above().east(), false, false, false, true) && state(a.above()).getValue(TrellisBlock.AXIS) == Direction.Axis.X);
        Planting.plant(level, a.above(), Species.get("grape"), Traits.PLAIN);
        check("a planted trellis stays joined", id(a.above()).equals("grape_trellis") && joined(a.above(), false, true, false, false)
                && joined(a.above().east(), false, false, false, true));
        set(a.above().south(), "trellis");
        check("a corner joins both ways", joined(a.above(), false, true, true, false));
        level.setBlockAndUpdate(a.above().east(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(a.above().south(), Blocks.AIR.defaultBlockState());
        check("taking the neighbors away lets go", joined(a.above(), false, false, false, false));
        for (String block : List.of("trellis", "scarecrow")) {
            set(a.east().above(), block);
            check("farmland holds under a " + block, state(a.east()).canSurvive(level, a.east()));
        }
    }

    private static void compost() {
        BlockPos pos = at(23, 0);
        set(pos, "compost_bin");
        int added = 0;
        ItemStack waste = new ItemStack(Items.WHEAT, 20);
        while (CompostBlock.add(level, pos, waste)) {
            added++;
        }
        check("the compost bin takes 8 items", added == 8 && waste.getCount() == 12 && state(pos).getValue(CompostBlock.STAGE) == 1);
        check("it does not take stone", !CompostBlock.compostable(new ItemStack(Items.STONE)));
        CompostBlockEntity bin = (CompostBlockEntity) level.getBlockEntity(pos);
        check("a full bin's heap stands high and clients are told what is in it", state(pos).getValue(CompostBlock.FILL) == 4
                && bin.scraps().size() == 8 && bin.getUpdateTag(level.registryAccess()).getList("scraps", 10).size() == 8);
        state(pos).tick(level, pos, level.getRandom());
        check("a full bin finishes", state(pos).getValue(CompostBlock.STAGE) == 2);
        dropped(pos);
        level.destroyBlock(pos, false);
        check("a finished bin holds 2 compost", count(dropped(pos), "compost") == 2);
    }

    private static List<ItemStack> work(BlockPos pos, String station, ItemStack input) {
        set(pos, station);
        StationBlockEntity entity = (StationBlockEntity) level.getBlockEntity(pos);
        entity.load(level, input);
        dropped(pos);
        for (int i = 0; i < 8; i++) {
            entity.stroke(level);
        }
        return dropped(pos.above());
    }

    private static void stations() {
        BlockPos pos = at(26, 0);
        List<ItemStack> milled = work(pos, "hand_mill", Traits.graded(stack("barley", 1), 4));
        check("the hand mill grinds barley to flour and keeps its grade", count(milled, "barley_flour") == 1 && Traits.gradeOf(milled.get(0)) == 4);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        List<ItemStack> threshed = work(pos, "threshing_block", stack("rice", 1));
        check("threshing rice gives white rice and straw", count(threshed, "white_rice") == 1 && count(threshed, "straw") == 1);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        List<ItemStack> ground = work(pos, "mortar", stack("chili", 2));
        check("the mortar grinds chili", count(ground, "chili_powder") == 2);
        ItemStack stone = new ItemStack(Items.STONE);
        check("a station refuses what it cannot work", !((StationBlockEntity) level.getBlockEntity(pos)).load(level, stone));
        ((StationBlockEntity) level.getBlockEntity(pos)).load(level, stack("chili", 5));
        dropped(pos);
        level.destroyBlock(pos, false);
        check("a broken station drops its load", count(dropped(pos), "chili") == 5);
    }

    private static void seedCase() {
        BlockPos pos = at(29, 0);
        set(pos, "seed_display_case");
        SeedCaseBlockEntity box = (SeedCaseBlockEntity) level.getBlockEntity(pos);
        ItemStack seeds = new Traits(3, 1, 1, 1).seed(stack("corn_seeds", 7));
        box.store(seeds);
        check("clients are told what the case holds", box.getUpdateTag(level.registryAccess()).getList("Items", 10).size() == 1);
        check("the seed case stores seeds with their traits", seeds.isEmpty() && state(pos).getValue(SeedCaseBlock.STAGE) == 1
                && Traits.of(box.seed(0)).yield() == 3);
        check("and gives them back", box.takeLast().getCount() == 7 && state(pos).getValue(SeedCaseBlock.STAGE) == 0);
    }

    private static void channels() {
        BlockPos source = at(32, 0);
        level.setBlock(source.below(), Blocks.STONE.defaultBlockState(), 2);
        level.setBlock(source, Blocks.WATER.defaultBlockState(), 2);
        for (int i = 1; i <= 3; i++) {
            set(source.east(i), "irrigation_channel");
        }
        for (int i = 1; i <= 3; i++) {
            state(source.east(i)).tick(level, source.east(i), level.getRandom());
        }
        check("water runs along the channels", state(source.east(3)).getValue(ChannelBlock.DISTANCE) == 2);
        BlockPos soil = source.east(5);
        farm(soil);
        Soil.convert(level, soil);
        level.setBlock(soil, state(soil).setValue(FarmBlock.MOISTURE, 0), 2);
        state(soil).randomTick(level, soil, level.getRandom());
        check("a wet channel keeps farmland wet", state(soil).getValue(FarmBlock.MOISTURE) == 7);
        level.setBlock(source, Blocks.AIR.defaultBlockState(), 3);
        for (int round = 0; round < 20; round++) {
            for (int i = 1; i <= 3; i++) {
                state(source.east(i)).tick(level, source.east(i), level.getRandom());
            }
        }
        check("without a source the channels run dry", state(source.east(1)).getValue(ChannelBlock.DISTANCE) == ChannelBlock.DRY);
    }

    private static void tools() {
        BlockPos center = at(44, 0);
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            farm(p.immutable());
        }
        ItemStack pouch = stack("seed_pouch", 1);
        com.itmecasey.heirloomfields.version.ItemData.pouch(pouch, 
                List.of(new Traits(2, 1, 1, 1).seed(stack("oat_seeds", 20))));
        int planted = PouchItem.plant(level, center.above(), pouch);
        var left = com.itmecasey.heirloomfields.version.ItemData.pouch(pouch);
        check("the seed pouch plants a 3 by 3 patch and keeps the rest", planted == 9 && left.size() == 1 && left.get(0).getCount() == 11
                && CropBlockEntity.traits(level, center.above()).yield() == 2);
        level.setBlock(center, state(center).setValue(FarmBlock.MOISTURE, 0), 2);
        check("the watering can wets the patch", WateringCanItem.pour(level, center.above()) && state(center).getValue(FarmBlock.MOISTURE) == 7);
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-1, 1, -1), center.offset(1, 1, 1))) {
            level.setBlock(p.immutable(), state(p).setValue(CropPlant.STAGE, 3), 2);
        }
        dropped(center);
        ItemStack scythe = stack("scythe", 1);
        Content.item("scythe").useOn(use(scythe, center.above(), Direction.UP));
        check("the scythe cuts the patch and replants it", count(dropped(center.above()), "oat") >= 9
                && state(center.above().east()).getValue(CropPlant.STAGE) == 0
                && com.itmecasey.heirloomfields.version.ItemData.uses(scythe) == 9);
        var text = ProbeItem.read(level, center);
        check("the soil probe reads the soil", text != null && text.getString().length() > 0);
        BlockPos scarecrow = center.offset(4, 0, 0);
        set(scarecrow, "scarecrow");
        check("a scarecrow guards farmland near it only", ScarecrowBlock.guards(level, center) && !ScarecrowBlock.guards(level, center.offset(-20, 0, 0)));
    }

    /** The scythe takes one seed back out of a vanilla crop's drops to replant it. */
    private static void scytheVanilla() {
        BlockPos soil = at(40, 5);
        ItemStack scythe = stack("scythe", 1);
        for (var crop : List.of((CropBlock) Blocks.WHEAT, (CropBlock) Blocks.CARROTS)) {
            boolean wheat = crop == Blocks.WHEAT;
            var seed = wheat ? Items.WHEAT_SEEDS : Items.CARROT;
            int least = 99;
            int most = 0;
            boolean replanted = true;
            for (int i = 0; i < 300; i++) {
                farm(soil);
                level.setBlock(soil.above(), crop.getStateForAge(crop.getMaxAge()), 2);
                com.itmecasey.heirloomfields.version.ItemData.uses(scythe, 0);
                Content.item("scythe").useOn(use(scythe, soil.above(), Direction.UP));
                int got = dropped(soil.above()).stream().filter(s -> s.is(seed)).mapToInt(ItemStack::getCount).sum();
                least = Math.min(least, got);
                most = Math.max(most, got);
                replanted &= state(soil.above()).is(crop) && crop.getAge(state(soil.above())) == 0;
            }
            // unreplanted, wheat drops 1 to 4 seeds and carrots 2 to 5
            check("replanting " + (wheat ? "wheat" : "carrots") + " costs one seed (" + least + " to " + most + " dropped)",
                    replanted && least == (wheat ? 0 : 1) && most <= (wheat ? 3 : 4));
        }
        level.setBlock(soil.above(), Blocks.AIR.defaultBlockState(), 2);
    }

    /** A hopper under the bench may take the bred seeds, never the parents. */
    private static void benchHopper() {
        Block bench = Content.block("breeding_bench");
        BlockPos pos = at(64, 3);
        level.setBlockAndUpdate(pos, bench.defaultBlockState());
        bench.setPlacedBy(level, pos, state(pos), null, ItemStack.EMPTY);
        BlockPos beside = BenchBlock.other(pos, state(pos));
        BenchBlockEntity entity = (BenchBlockEntity) level.getBlockEntity(pos);
        entity.setItem(0, stack("corn_seeds", 3));
        entity.setItem(1, stack("millet_seeds", 3));
        entity.setItem(2, stack("barley_seeds", 2));
        List<String> taken = new ArrayList<>();
        for (BlockPos under : List.of(pos.below(), beside.below())) {
            level.setBlockAndUpdate(under, Blocks.HOPPER.defaultBlockState());
            HopperBlockEntity hopper = (HopperBlockEntity) level.getBlockEntity(under);
            for (int i = 0; i < 16; i++) {
                HopperBlockEntity.suckInItems(level, hopper);
            }
            for (int i = 0; i < hopper.getContainerSize(); i++) {
                ItemStack in = hopper.getItem(i);
                if (!in.isEmpty()) {
                    taken.add(BuiltInRegistries.ITEM.getKey(in.getItem()).getPath() + " x" + in.getCount());
                }
            }
            hopper.clearContent();
            level.setBlockAndUpdate(under, Blocks.AIR.defaultBlockState());
        }
        check("a hopper under the bench takes only the bred seeds " + taken, taken.equals(List.of("barley_seeds x2"))
                && entity.getItem(0).getCount() == 3 && entity.getItem(1).getCount() == 3 && entity.getItem(2).isEmpty());
        entity.clearContent();
        level.destroyBlock(pos, false);
        dropped(pos);
    }

    private static void bench() {
        Block bench = Content.block("breeding_bench");
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos pos = at(52, 0);
            BlockState foot = bench.defaultBlockState().setValue(BenchBlock.FACING, facing);
            BlockPos beside = BenchBlock.other(pos, foot);
            level.setBlockAndUpdate(pos, foot);
            bench.setPlacedBy(level, pos, foot, null, ItemStack.EMPTY);
            BlockState head = level.getBlockState(beside);
            check("bench facing " + facing + " fills both halves", state(pos).is(bench) && head.is(bench)
                    && head.getValue(BenchBlock.PART) == BedPart.HEAD && BenchBlock.other(beside, head).equals(pos));
            check("bench facing " + facing + " drops one item from the left half only",
                    Game.drops(foot, level, pos, null).size() == 1 && Game.drops(head, level, beside, null).isEmpty());
            level.destroyBlock(beside, false);
            check("bench facing " + facing + " breaking the right half removes the left", state(pos).isAir());
        }
        BlockPos pos = at(52, 3);
        level.setBlockAndUpdate(pos, bench.defaultBlockState());
        bench.setPlacedBy(level, pos, state(pos), null, ItemStack.EMPTY);
        BenchBlockEntity entity = (BenchBlockEntity) level.getBlockEntity(pos);
        entity.setItem(0, stack("corn_seeds", 2));
        entity.setItem(1, stack("corn_seeds", 2));
        for (int i = 0; i < 1199; i++) {
            entity.tick(level);
        }
        boolean waiting = entity.getItem(2).isEmpty();
        for (int i = 0; i < 3; i++) {
            entity.tick(level);
        }
        check("the bench takes a minute, uses one of each seed and gives two", waiting && entity.getItem(0).getCount() == 1
                && entity.getItem(1).getCount() == 1 && entity.getItem(2).getCount() == 2 && entity.getItem(2).is(Content.item("corn_seeds")));
        check("two unrelated seeds do not breed", !BreedingRecipe.canBreed(level, stack("corn_seeds", 1), stack("tea_seeds", 1)));
        String[][] hybrids = {{"rye_seeds", "minecraft:wheat_seeds", "triticale_seeds"}, {"corn_seeds", "millet_seeds", "glass_gem_corn_seeds"},
                {"strawberry_seeds", "pineapple_seeds", "pineberry_seeds"}, {"chili_seeds", "pepper_seeds", "ghost_pepper_seeds"},
                {"minecraft:carrot", "minecraft:beetroot_seeds", "purple_carrot_seeds"}, {"tomato_seeds", "eggplant_seeds", "striped_tomato_seeds"},
                {"cantaloupe_seeds", "minecraft:melon_seeds", "moon_melon_seeds"}, {"sunflower_seeds", "sweet_potato_seeds", "sunroot_seeds"}};
        for (String[] pair : hybrids) {
            int seen = 0;
            for (int i = 0; i < 400; i++) {
                if (BreedingRecipe.breed(level, stack(pair[1], 1), stack(pair[0], 1), level.getRandom()).is(Content.item(pair[2]))) {
                    seen++;
                }
            }
            check(pair[0] + " and " + pair[1] + " give " + pair[2] + " about one time in ten (" + seen + " of 400)", seen > 15 && seen < 80);
        }
        int better = 0;
        for (int i = 0; i < 400; i++) {
            if (Traits.of(BreedingRecipe.breed(level, stack("corn_seeds", 1), stack("corn_seeds", 1), level.getRandom())).yield() == 2) {
                better++;
            }
        }
        check("a bred trait is a star better about one time in seven (" + better + " of 400)", better > 30 && better < 100);
        dropped(pos);
        entity.setItem(0, stack("corn_seeds", 3));
        level.destroyBlock(pos, false);
        check("a broken bench drops its seeds", count(dropped(pos), "corn_seeds") >= 3);
    }

    private static void sources(MinecraftServer server) {
        BlockPos pos = at(60, 0);
        level.setBlock(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        int seeds = 0;
        for (int i = 0; i < 2000; i++) {
            for (ItemStack s : Game.drops(Blocks.SHORT_GRASS.defaultBlockState(), level, pos, null)) {
                if (BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals(ModInfo.ID)) {
                    seeds++;
                }
            }
        }
        check("breaking grass sometimes gives our seeds (" + seeds + " from 2000)", seeds > 20 && seeds < 600);
        var table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.withDefaultNamespace("chests/village/village_plains_house")));
        boolean found = false;
        for (int i = 0; i < 30 && !found; i++) {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .create(LootContextParamSets.CHEST);
            found = table.getRandomItems(params).stream().anyMatch(s -> s.getItem() instanceof SeedItem);
        }
        check("village house chests hold seeds", found);
    }

    private static void pages(MinecraftServer server) {
        List<Pages.Page> pages = Pages.collect(server);
        for (Pages.Category category : Pages.Category.values()) {
            check("viewer pages for " + category.name().toLowerCase(java.util.Locale.ROOT),
                    pages.stream().anyMatch(p -> p.category() == category));
        }
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
        PagesPayload.CODEC.encode(buf, new PagesPayload(pages));
        check("the pages survive the trip to the client (" + pages.size() + " pages, " + buf.writerIndex() + " bytes)",
                PagesPayload.CODEC.decode(buf).pages().size() == pages.size() && !buf.isReadable());
        long recipes = server.getRecipeManager().getRecipes().stream()
                .filter(h -> h.id().getNamespace().equals(ModInfo.ID)).count();
        int bred = BreedingRecipe.breed(level, stack("corn_seeds", 1), stack("millet_seeds", 1), level.getRandom()).getCount();
        List<String> short_ = pages.stream().filter(p -> p.category() == Pages.Category.BREEDING
                && p.outputs().getFirst().getCount() != bred).map(p -> p.id().getPath()).toList();
        check("every breeding card shows the " + bred + " seeds the bench gives " + short_, short_.isEmpty());
        check("recipes loaded: " + recipes, recipes > 60);
        var tags = server.reloadableRegistries();
        boolean tables = Content.BLOCKS.stream().map(Supplier::get).filter(b -> b != Content.block("paddy_rice"))
                .allMatch(b -> tags.getLootTable(b.getLootTable()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY);
        check("every block has a drop table", tables);
    }

    private static void sounds() throws IOException {
        JsonObject json;
        JsonObject lang;
        try (var in = SelfTest.class.getResourceAsStream("/assets/" + ModInfo.ID + "/sounds.json");
                var names = SelfTest.class.getResourceAsStream("/assets/" + ModInfo.ID + "/lang/en_us.json")) {
            json = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            lang = JsonParser.parseString(new String(names.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
        List<String> ids = Sounds.ALL.stream().map(s -> BuiltInRegistries.SOUND_EVENT.getKey(s.get())).filter(java.util.Objects::nonNull)
                .filter(k -> k.getNamespace().equals(ModInfo.ID)).map(ResourceLocation::getPath).toList();
        check(ids.size() + " sound events registered, each in sounds.json", ids.size() == Sounds.ALL.size()
                && java.util.Set.copyOf(ids).equals(json.keySet()));
        check("every sound has a subtitle", json.keySet().stream()
                .allMatch(id -> lang.has(json.getAsJsonObject(id).get("subtitle").getAsString())));
        check("every sound's clips are in the mod", json.keySet().stream()
                .flatMap(id -> json.getAsJsonObject(id).getAsJsonArray("sounds").asList().stream()).map(e -> e.getAsJsonObject())
                .allMatch(e -> SelfTest.class.getResource("/assets/" + ModInfo.ID + "/sounds/"
                        + ResourceLocation.parse(e.get("name").getAsString()).getPath() + ".ogg") != null));
    }

    private static void run(MinecraftServer server) {
        failures = 0;
        level = server.overworld();
        try {
            check(Content.BLOCKS.size() + " blocks registered",
                    !Content.BLOCKS.isEmpty() && Content.BLOCKS.stream().allMatch(b -> BuiltInRegistries.BLOCK.getKey(b.get()).getNamespace().equals(ModInfo.ID)));
            check(Content.ITEMS.size() + " items registered",
                    !Content.ITEMS.isEmpty() && Content.ITEMS.stream().allMatch(i -> BuiltInRegistries.ITEM.getKey(i.get()).getNamespace().equals(ModInfo.ID)));
            sounds();
            clear();
            soil();
            traits();
            regrow();
            reloads();
            climbers();
            survival();
            paddy();
            giants();
            mushrooms();
            solid();
            shapes();
            frames();
            compost();
            stations();
            seedCase();
            channels();
            tools();
            bench();
            scytheVanilla();
            benchHopper();
            sources(server);
            pages(server);
            Automation.pipes(level);
            Automation.setUp(level);
            return;
        } catch (Throwable t) {
            t.printStackTrace();
            check("self test threw " + t, false);
        }
        finish(server);
    }

    static void finish(MinecraftServer server) {
        System.out.println("SELFTEST DONE failures=" + failures);
        server.halt(false);
    }
}
