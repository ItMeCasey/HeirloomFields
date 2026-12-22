package com.itmecasey.heirloomfields.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;

/** Dev only: opens a fresh flat world, places the blocks, opens the bench and a recipe viewer, saves screenshots and quits. */
public final class BenchTour {
    private static final String WORLD = "fields_tour";
    private static int ticks;
    private static int y;
    private static boolean loading;

    private BenchTour() {
    }

    public static void install() {
        BarelyCoreClient.tick(BenchTour::tick);
    }

    private static void tick(Minecraft mc) {
        if (!loading) {
            if (mc.gui.overlay() == null && mc.level == null && mc.gui.screen() != null && ++ticks > 20) {
                start(mc);
            }
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || mc.gui.screen() != null && ticks < 415) {
            return;
        }
        switch (++ticks) {
            case 60 -> {
                y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                mc.gui.hud.toggle();
                run("time set noon", "weather clear", "kill @e[type=!player]", "clear @p",
                        "fill -12 " + (y - 1) + " -6 12 " + (y - 1) + " 8 minecraft:smooth_stone");
            }
            // facing north the viewer's right is -x, so the right half sits at x-1
            case 70 -> {
                place(0, 3, "north", "foot");
                place(-1, 3, "north", "head");
                run("tp @p 0.0 " + y + " 1.5 0 33");
            }
            case 130 -> shot(mc, "bench_front");
            case 140 -> run("tp @p 1.6 " + (y + 0.2) + " 1.6 30 36");
            case 200 -> shot(mc, "bench_angle");
            case 210 -> run("tp @p -0.2 " + y + " 6.0 180 30");
            case 270 -> shot(mc, "bench_back");
            case 280 -> field();
            case 340 -> shot(mc, "field");
            case 350 -> run("tp @p 1.5 " + (y + 1.5) + " 19.0 180 35");
            case 410 -> shot(mc, "stations");
            case 420 -> openBench();
            case 450 -> shot(mc, "bench_menu");
            case 470 -> openViewer();
            case 500 -> shot(mc, "viewer");
            case 520 -> {
                System.out.println("FIELDS-TOUR DONE");
                mc.stop();
            }
            default -> {
            }
        }
    }

    /** Crops at every look, soils, trellises, a paddy, then the stations in a row. */
    private static void field() {
        run("gamerule doDaylightCycle false",
                "fill -12 " + (y - 1) + " 10 12 " + (y - 1) + " 20 minecraft:smooth_stone");
        String[] crops = {"barley", "tomato", "cabbage", "onion", "corn", "strawberry", "sunflower", "saffron"};
        for (int i = 0; i < crops.length; i++) {
            for (int stage = 0; stage < 4; stage++) {
                int x = 4 - i;
                int z = 10 + stage;
                String soil = i < 3 ? "poor" : i < 6 ? "normal" : "rich";
                run("setblock " + x + " " + (y - 1) + " " + z + " heirloomfields:" + soil + "_farmland[moisture=" + (stage % 2 * 7) + "] strict",
                        "setblock " + x + " " + y + " " + z + " heirloomfields:" + crops[i] + "_crop[stage=" + stage + "] strict");
            }
        }
        run("setblock -5 " + (y - 1) + " 11 heirloomfields:normal_farmland[moisture=7] strict",
                "setblock -5 " + y + " 11 heirloomfields:grape_trellis[stage=3] strict",
                "setblock -5 " + (y + 1) + " 11 heirloomfields:grape_trellis[stage=2] strict",
                "setblock -6 " + y + " 11 heirloomfields:trellis",
                "setblock -7 " + y + " 11 heirloomfields:paddy_rice[stage=3] strict",
                "setblock -8 " + y + " 11 heirloomfields:giant_cabbage",
                "setblock -9 " + y + " 11 heirloomfields:mushroom_bed",
                "setblock -9 " + (y + 1) + " 11 heirloomfields:shiitake_mushroom[stage=2] strict",
                "tp @p -2.0 " + (y + 2) + " 6.5 0 30");
        String[] stations = {"compost_bin", "seed_display_case", "scarecrow", "hand_mill", "threshing_block", "mortar",
                "irrigation_channel[distance=0]", "irrigation_channel", "greenhouse_glass", "trellis"};
        for (int i = 0; i < stations.length; i++) {
            run("setblock " + (6 - i) + " " + y + " 15 heirloomfields:" + stations[i] + " strict");
        }
    }

    private static void openBench() {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayers().get(0);
            var pos = new net.minecraft.core.BlockPos(0, y, 3);
            player.teleportTo(0.0, y, 1.5);
            var bench = (com.itmecasey.heirloomfields.neoforge.BenchBlockEntity) player.level().getBlockEntity(pos);
            bench.setItem(0, stack("chili_seeds", 5));
            bench.setItem(1, stack("pepper_seeds", 5));
            player.level().getBlockState(pos).useWithoutItem(player.level(), player,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
        });
    }

    private static net.minecraft.world.item.ItemStack stack(String name, int count) {
        return new net.minecraft.world.item.ItemStack(com.itmecasey.heirloomfields.neoforge.Content.item(name), count);
    }

    /** Opens the milling page in whichever viewer this run has. */
    private static void openViewer() {
        try {
            Class.forName("com.itmecasey.bei.client.ViewerFacade")
                    .getMethod("showRecipes", net.minecraft.world.item.ItemStack.class, boolean.class)
                    .invoke(null, stack("barley_flour", 1), false);
            System.out.println("FIELDS-TOUR viewer bei");
        } catch (ClassNotFoundException e) {
            try {
                Class.forName("com.itmecasey.heirloomfields.neoforge.compat.jei.FieldsJeiPlugin").getMethod("show").invoke(null);
                System.out.println("FIELDS-TOUR viewer jei");
            } catch (ReflectiveOperationException | LinkageError noJei) {
                openRei();
            }
        } catch (ReflectiveOperationException e) {
            System.out.println("FIELDS-TOUR viewer failed: " + e);
        }
    }

    private static void openRei() {
        try {
            var builder = Class.forName("me.shedaniel.rei.api.client.view.ViewSearchBuilder").getMethod("builder").invoke(null);
            var type = Class.forName("me.shedaniel.rei.api.common.category.CategoryIdentifier");
            var id = type.getMethod("of", net.minecraft.resources.Identifier.class)
                    .invoke(null, com.itmecasey.heirloomfields.neoforge.compat.Pages.Category.MILLING.id());
            var search = Class.forName("me.shedaniel.rei.api.client.view.ViewSearchBuilder");
            builder = search.getMethod("addCategory", type).invoke(builder, id);
            System.out.println("FIELDS-TOUR viewer rei opened " + search.getMethod("open").invoke(builder));
        } catch (ReflectiveOperationException | LinkageError none) {
            System.out.println("FIELDS-TOUR no viewer: " + none);
        }
    }

    private static void place(int x, int z, String facing, String part) {
        run("setblock " + x + " " + y + " " + z + " heirloomfields:breeding_bench[facing=" + facing + ",part=" + part + "] strict");
    }

    private static void run(String... lines) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            for (String line : lines) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
            }
        });
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> System.out.println("FIELDS-TOUR saved " + name));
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
