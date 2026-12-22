package com.itmecasey.heirloomfields.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomfields.neoforge.BenchBlockEntity;
import com.itmecasey.heirloomfields.neoforge.compat.Pages;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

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
            default -> {
                if (ticks >= 520) {
                    fixes(mc, ticks - 520);
                }
            }
        }
    }

    private static final int PATCHES = 10;
    private static int seeds;

    /** The hybrid cards, then the scythe on vanilla wheat and a hopper under the bench, all as a player meets them. */
    private static void fixes(Minecraft mc, int t) {
        if (t == 0) {
            mc.gui.setScreen(null);
            var cards = Pages.pages(Pages.Category.BREEDING);
            System.out.println("FIELDS-TOUR client breeding cards " + cards.size() + ", output counts "
                    + cards.stream().map(c -> c.outputs().getFirst().getCount()).distinct().toList() + ", hybrid cards "
                    + cards.stream().filter(c -> !c.id().getPath().startsWith("breeding/same/"))
                            .map(c -> c.id().getPath() + " x" + c.outputs().getFirst().getCount()).toList());
        } else if (t == 5) {
            openBench();
        } else if (t == 25) {
            openHybrid(); // over the bench screen: BEI only draws its window on top of a screen
        } else if (t == 60) {
            shot(mc, "hybrid_cards");
        } else if (t == 70) {
            mc.gui.setScreen(null);
            run("gamemode creative @p", "tp @p 0.5 " + y + " -0.8 180 45");
        }
        int patch = t - 90;
        if (patch >= 0 && patch < PATCHES * 30) {
            int step = patch % 30;
            boolean first = patch < 30;
            if (step == 0) {
                wheat();
            } else if (step == 12 && first) {
                shot(mc, "wheat_ripe");
            } else if (step == 15) {
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(
                        Vec3.atCenterOf(new BlockPos(0, y, -3)), Direction.UP, new BlockPos(0, y, -3), false));
            } else if (step == 20) {
                countWheat(patch / 30);
            } else if (step == 25 && first) {
                shot(mc, "wheat_replanted");
            }
        }
        int hopper = t - 90 - PATCHES * 30;
        if (hopper == 0) {
            System.out.println("FIELDS-TOUR scythe " + seeds + " wheat seeds from " + PATCHES * 9
                    + " wheat (about 154 when each replant costs a seed, about 244 when it is free)");
            hopperSetup();
        } else if (hopper == 40) {
            run("tick sprint 1300");
        } else if (hopper == 300) {
            hopperReport();
            run("tp @p 7.5 " + y + " 0.0 0 0");
        } else if (hopper == 340) {
            shot(mc, "hopper");
        } else if (hopper == 350) {
            openHopperBench();
        } else if (hopper == 380) {
            shot(mc, "hopper_bench_menu");
        } else if (hopper == 400) {
            System.out.println("FIELDS-TOUR DONE");
            mc.stop();
        }
    }

    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> work) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> work.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void wheat() {
        run("fill -1 " + y + " -4 1 " + y + " -2 minecraft:air",
                "fill -1 " + (y - 1) + " -4 1 " + (y - 1) + " -2 minecraft:farmland[moisture=7] strict",
                "fill -1 " + y + " -4 1 " + y + " -2 minecraft:wheat[age=7] strict");
        server(player -> player.setItemInHand(InteractionHand.MAIN_HAND, stack("scythe", 1)));
    }

    private static void countWheat(int patch) {
        server(player -> {
            var level = player.level();
            var items = level.getEntitiesOfClass(ItemEntity.class, new AABB(-3, y - 1, -6, 4, y + 3, 0));
            int got = items.stream().map(ItemEntity::getItem).filter(i -> i.is(Items.WHEAT_SEEDS)).mapToInt(i -> i.getCount()).sum();
            seeds += got;
            long young = BlockPos.betweenClosedStream(-1, y, -4, 1, y, -2)
                    .filter(pos -> level.getBlockState(pos) == ((CropBlock) Blocks.WHEAT).getStateForAge(0)).count();
            System.out.println("FIELDS-TOUR patch " + patch + ": " + young + "/9 replanted, " + got + " seeds dropped");
            items.forEach(ItemEntity::discard);
        });
    }

    private static void hopperSetup() {
        run("setblock 8 " + y + " 3 minecraft:chest",
                "setblock 8 " + (y + 1) + " 3 minecraft:hopper[facing=down]",
                "setblock 8 " + (y + 2) + " 3 heirloomfields:breeding_bench[facing=north,part=foot] strict",
                "setblock 7 " + (y + 2) + " 3 heirloomfields:breeding_bench[facing=north,part=head] strict");
        server(player -> {
            var bench = (BenchBlockEntity) player.level().getBlockEntity(new BlockPos(8, y + 2, 3));
            bench.setItem(0, stack("chili_seeds", 5));
            bench.setItem(1, stack("pepper_seeds", 5));
        });
    }

    private static void hopperReport() {
        server(player -> {
            var level = player.level();
            var bench = (BenchBlockEntity) level.getBlockEntity(new BlockPos(8, y + 2, 3));
            System.out.println("FIELDS-TOUR hopper: bench parents " + bench.getItem(0) + " and " + bench.getItem(1) + ", output "
                    + bench.getItem(2) + "; hopper " + contents((Container) level.getBlockEntity(new BlockPos(8, y + 1, 3)))
                    + "; chest " + contents((Container) level.getBlockEntity(new BlockPos(8, y, 3))));
        });
    }

    private static String contents(Container box) {
        var out = new java.util.ArrayList<String>();
        for (int i = 0; i < box.getContainerSize(); i++) {
            if (!box.getItem(i).isEmpty()) {
                out.add(box.getItem(i).toString());
            }
        }
        return out.toString();
    }

    private static void openHopperBench() {
        server(player -> {
            var pos = new BlockPos(8, y + 2, 3);
            player.level().getBlockState(pos).useWithoutItem(player.level(), player,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        });
    }

    /** The viewer's view of a hybrid: BEI by the seed, JEI and REI by the breeding category, hybrids first. */
    private static void openHybrid() {
        try {
            Class.forName("com.itmecasey.bei.client.ViewerFacade").getMethod("showRecipes", ItemStack.class, boolean.class)
                    .invoke(null, stack("triticale_seeds", 1), false);
            System.out.println("FIELDS-TOUR hybrid viewer bei");
        } catch (ClassNotFoundException e) {
            try {
                var plugin = Class.forName("com.itmecasey.heirloomfields.neoforge.compat.jei.FieldsJeiPlugin");
                var runtime = plugin.getDeclaredField("runtime");
                runtime.setAccessible(true);
                var types = plugin.getDeclaredField("TYPES");
                types.setAccessible(true);
                Object gui = Class.forName("mezz.jei.api.runtime.IJeiRuntime").getMethod("getRecipesGui").invoke(runtime.get(null));
                Class.forName("mezz.jei.api.runtime.IRecipesGui").getMethod("showTypes", java.util.List.class)
                        .invoke(gui, java.util.List.of(((java.util.Map<?, ?>) types.get(null)).get(Pages.Category.BREEDING)));
                System.out.println("FIELDS-TOUR hybrid viewer jei");
            } catch (ReflectiveOperationException | LinkageError noJei) {
                openRei(Pages.Category.BREEDING);
            }
        } catch (ReflectiveOperationException e) {
            System.out.println("FIELDS-TOUR hybrid viewer failed: " + e);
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
                openRei(Pages.Category.MILLING);
            }
        } catch (ReflectiveOperationException e) {
            System.out.println("FIELDS-TOUR viewer failed: " + e);
        }
    }

    private static void openRei(Pages.Category category) {
        try {
            var builder = Class.forName("me.shedaniel.rei.api.client.view.ViewSearchBuilder").getMethod("builder").invoke(null);
            var type = Class.forName("me.shedaniel.rei.api.common.category.CategoryIdentifier");
            var id = type.getMethod("of", net.minecraft.resources.Identifier.class)
                    .invoke(null, category.id());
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
