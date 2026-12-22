package com.itmecasey.heirloomfields.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomfields.neoforge.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.Vec3;

/** Dev only: every block and state in a fresh flat world with its outline drawn over it, one screenshot per group, then quits. */
public final class ShapeTour {
    private static final String WORLD = "fields_shapes";
    private static final int STEP = 50;

    /** A block state (as a command takes it) at a spot in the scene, on the ground named, and whether to outline it. */
    private record Spot(int x, int up, int z, String state, String ground) {
    }

    private record Scene(String name, Vec3 eye, float yaw, float pitch, List<Spot> spots) {
    }

    private static final List<Scene> SCENES = new ArrayList<>();
    private static int ticks;
    private static int y;
    private static boolean loading;

    private ShapeTour() {
    }

    public static void install() {
        BarelyCoreClient.tick(ShapeTour::tick);
    }

    private static void tick(Minecraft mc) {
        if (!loading) {
            if (mc.gui.overlay() == null && mc.level == null && mc.gui.screen() != null && ++ticks > 20) {
                start(mc);
            }
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || mc.gui.screen() != null) {
            return;
        }
        if (++ticks < 60) {
            return;
        }
        if (ticks == 60) {
            y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
            mc.getWindow().setWindowed(1600, 900);
            mc.gui.hud.toggle();
            run("time set noon", "weather clear", "kill @e[type=!player]", "clear @p", "gamemode creative @p");
            scenes();
        }
        int scene = (ticks - 61) / STEP, step = (ticks - 61) % STEP;
        if (scene >= SCENES.size()) {
            System.out.println("FIELDS-SHAPES DONE " + SCENES.size());
            mc.stop();
            return;
        }
        Scene now = SCENES.get(scene);
        if (step == 0) {
            build(now);
        }
        // the client keeps flying where it is put
        mc.player.getAbilities().flying = true;
        mc.player.setDeltaMovement(Vec3.ZERO);
        if (step > 5) {
            outline(mc, now);
        }
        if (step == STEP - 6) {
            Screenshot.grab(mc.gameDirectory, "shape_" + now.name() + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                    message -> System.out.println("FIELDS-SHAPES saved " + now.name()));
        }
    }

    /** The lines the game draws around a targeted block, for every block of the scene at once. */
    private static void outline(Minecraft mc, Scene scene) {
        try (var gizmos = mc.collectPerTickGizmos()) {
            for (Spot spot : scene.spots()) {
                BlockPos pos = new BlockPos(spot.x(), y + spot.up(), spot.z());
                mc.level.getBlockState(pos).getShape(mc.level, pos).forAllEdges((x0, y0, z0, x1, y1, z1) ->
                        Gizmos.line(new Vec3(pos.getX() + x0, pos.getY() + y0, pos.getZ() + z0),
                                new Vec3(pos.getX() + x1, pos.getY() + y1, pos.getZ() + z1), 0xFF000000, 2.0F));
            }
        }
    }

    private static void build(Scene scene) {
        List<String> lines = new ArrayList<>();
        lines.add("fill -16 " + (y - 1) + " -10 16 " + (y - 1) + " 14 minecraft:smooth_stone strict");
        lines.add("fill -16 " + y + " -10 16 " + (y + 4) + " 14 minecraft:air strict");
        for (Spot spot : scene.spots()) {
            if (spot.ground() != null) {
                lines.add("setblock " + spot.x() + " " + (y + spot.up() - 1) + " " + spot.z() + " " + spot.ground() + " strict");
            }
        }
        for (Spot spot : scene.spots()) {
            lines.add("setblock " + spot.x() + " " + (y + spot.up()) + " " + spot.z() + " " + spot.state() + " strict");
        }
        Vec3 eye = scene.eye();
        lines.add("tp @p " + eye.x + " " + (y + eye.y - 1.62) + " " + eye.z + " " + scene.yaw() + " " + scene.pitch());
        run(lines.toArray(String[]::new));
    }

    private static void scenes() {
        List<String> crops = new ArrayList<>(), climbers = new ArrayList<>(), giants = new ArrayList<>(), mushrooms = new ArrayList<>();
        for (var supplier : Content.BLOCKS) {
            Block block = supplier.get();
            String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
            if (block instanceof ClimberPlant) {
                climbers.add(name);
            } else if (block instanceof CropPlant crop && crop.kind == CropPlant.Kind.GROUND) {
                crops.add(name);
            } else if (block instanceof GiantBlock) {
                giants.add(name);
            } else if (block instanceof MushroomPlant) {
                mushrooms.add(name);
            }
        }
        String soil = "heirloomfields:normal_farmland[moisture=7]";
        // ground crops, nine to a picture, youngest at the front
        for (int first = 0; first < crops.size(); first += 9) {
            List<Spot> spots = new ArrayList<>();
            for (int i = first; i < Math.min(first + 9, crops.size()); i++) {
                for (int stage = 0; stage < 4; stage++) {
                    spots.add(new Spot(8 - 2 * (i - first), 0, 2 * stage, id(crops.get(i), "stage=" + stage), soil));
                }
            }
            SCENES.add(new Scene("crops" + first / 9, new Vec3(0.5, 5.5, -5.5), 0, 36, spots));
        }
        for (int first = 0; first < climbers.size(); first += 4) {
            List<Spot> spots = new ArrayList<>();
            for (int i = first; i < Math.min(first + 4, climbers.size()); i++) {
                for (int stage = 0; stage < 4; stage++) {
                    spots.add(new Spot(5 - 3 * (i - first), 0, 3 * stage, id(climbers.get(i), "stage=" + stage + ",axis=z"), soil));
                }
            }
            SCENES.add(new Scene("climbers" + first / 4, new Vec3(3.5, 4.0, -4.5), 16, 26, spots));
        }
        // a lone frame, a run, a corner, a tee, a crossing and a stack
        List<Spot> frames = new ArrayList<>();
        String trellis = "heirloomfields:trellis";
        frames.add(new Spot(8, 0, 1, trellis + "[axis=z]", null));
        for (int z = 0; z < 3; z++) {
            frames.add(new Spot(6, 0, z, trellis + "[axis=z,north=" + (z > 0) + ",south=" + (z < 2) + "]", null));
        }
        frames.add(new Spot(3, 0, 1, trellis + "[axis=z,south=true,west=true]", null));
        frames.add(new Spot(2, 0, 1, trellis + "[axis=x,east=true]", null));
        frames.add(new Spot(3, 0, 2, trellis + "[axis=z,north=true]", null));
        frames.add(new Spot(-1, 0, 1, trellis + "[axis=z,south=true,west=true,east=true]", null));
        frames.add(new Spot(0, 0, 1, trellis + "[axis=x,west=true]", null));
        frames.add(new Spot(-2, 0, 1, trellis + "[axis=x,east=true]", null));
        frames.add(new Spot(-1, 0, 2, trellis + "[axis=z,north=true]", null));
        frames.add(new Spot(-5, 0, 1, trellis + "[north=true,south=true,west=true,east=true]", null));
        frames.add(new Spot(-4, 0, 1, trellis + "[axis=x,west=true]", null));
        frames.add(new Spot(-6, 0, 1, trellis + "[axis=x,east=true]", null));
        frames.add(new Spot(-5, 0, 0, trellis + "[axis=z,south=true]", null));
        frames.add(new Spot(-5, 0, 2, trellis + "[axis=z,north=true]", null));
        frames.add(new Spot(-8, 0, 1, trellis + "[axis=z,up=true]", soil));
        frames.add(new Spot(-8, 1, 1, "heirloomfields:grape_trellis[stage=3,axis=z]", null));
        SCENES.add(new Scene("trellises", new Vec3(0.5, 5.0, -5.5), 0, 34, frames));
        SCENES.add(new Scene("trellis_front", new Vec3(5.0, 1.0, -2.8), -8, 8, frames));
        List<Spot> wet = new ArrayList<>();
        for (int stage = 0; stage < 4; stage++) {
            wet.add(new Spot(5 - 2 * stage, 0, 1, "heirloomfields:paddy_rice[stage=" + stage + "]", "minecraft:dirt"));
        }
        for (int i = 0; i < 3; i++) {
            wet.add(new Spot(-4 - 2 * i, 0, 1, new String[] {"heirloomfields:poor_farmland", "heirloomfields:normal_farmland",
                    "heirloomfields:rich_farmland"}[i], null));
        }
        SCENES.add(new Scene("paddy_soil", new Vec3(0.0, 3.0, -4.0), 0, 30, wet));
        List<Spot> beds = new ArrayList<>();
        for (int i = 0; i < mushrooms.size(); i++) {
            for (int stage = 0; stage < 3; stage++) {
                beds.add(new Spot(3 - 2 * i, 0, 2 * stage, id(mushrooms.get(i), "stage=" + stage), "heirloomfields:mushroom_bed"));
            }
        }
        SCENES.add(new Scene("mushrooms", new Vec3(0.5, 3.5, -4.0), 0, 36, beds));
        List<Spot> big = new ArrayList<>();
        for (int i = 0; i < giants.size(); i++) {
            big.add(new Spot(5 - 3 * (i % 4), 0, 1 + 3 * (i / 4), "heirloomfields:" + giants.get(i), soil));
        }
        SCENES.add(new Scene("giants", new Vec3(2.5, 4.0, -4.5), 14, 33, big));
        row("compost", "compost_bin[stage=0]", "compost_bin[stage=1]", "compost_bin[stage=2]");
        row("case", "seed_display_case[stage=0]", "seed_display_case[stage=1]", "greenhouse_glass");
        SCENES.add(new Scene("case_front", new Vec3(-0.8, 2.4, 5.0), 163, 26, List.of(
                new Spot(1, 0, 1, "heirloomfields:seed_display_case[stage=0]", null),
                new Spot(-1, 0, 1, "heirloomfields:seed_display_case[stage=1]", null))));
        row("mill", "hand_mill", "mortar[stage=0]", "mortar[stage=1]");
        row("threshing", "threshing_block[stage=0]", "threshing_block[stage=1]", "irrigation_channel[distance=0]",
                "irrigation_channel[distance=33]");
        SCENES.add(new Scene("scarecrow", new Vec3(1.8, 1.8, -1.8), 33, 8, List.of(new Spot(0, 0, 1, "heirloomfields:scarecrow", null))));
        List<Spot> benches = new ArrayList<>();
        String[] facings = {"north", "east", "south", "west"};
        int[][] right = {{-1, 0}, {0, -1}, {1, 0}, {0, 1}};
        for (int i = 0; i < 4; i++) {
            String bench = "heirloomfields:breeding_bench[facing=" + facings[i] + ",part=";
            int x = 6 - 4 * i;
            benches.add(new Spot(x, 0, 2, bench + "foot]", null));
            benches.add(new Spot(x + right[i][0], 0, 2 + right[i][1], bench + "head]", null));
        }
        SCENES.add(new Scene("benches", new Vec3(0.5, 4.5, -3.5), 0, 38, benches));
        SCENES.add(new Scene("bench_close", new Vec3(7.2, 2.4, -0.2), 25, 28, benches.subList(0, 2)));
    }

    /** A few station states side by side, seen close from a little above and to one side. */
    private static void row(String name, String... states) {
        List<Spot> spots = new ArrayList<>();
        for (int i = 0; i < states.length; i++) {
            spots.add(new Spot(states.length - 1 - 2 * i, 0, 1, "heirloomfields:" + states[i], null));
        }
        SCENES.add(new Scene(name, new Vec3(1.8, 2.4, -2.6), 17, 26, spots));
    }

    private static String id(String block, String values) {
        return "heirloomfields:" + block + "[" + values + "]";
    }

    private static void run(String... lines) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            for (String line : lines) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
            }
        });
    }

    private static void start(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        LevelStorageSource source = mc.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        loading = true;
        ticks = 0;
        mc.createWorldOpenFlows().createFreshLevel(WORLD, new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
                new WorldOptions(0L, false, false), registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }
}
