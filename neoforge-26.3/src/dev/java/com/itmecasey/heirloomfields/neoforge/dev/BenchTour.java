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

/** Dev only: opens a fresh flat world, places breeding benches, saves screenshots and quits. */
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
        if (mc.level == null || mc.player == null || mc.gui.screen() != null || mc.getSingleplayerServer() == null) {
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
                run("tp @p 0.0 " + y + " 0.9 0 30");
            }
            case 130 -> shot(mc, "bench_front");
            case 140 -> run("tp @p 2.3 " + (y + 0.3) + " 1.0 33 33");
            case 200 -> shot(mc, "bench_angle");
            case 210 -> run("tp @p -0.2 " + y + " 6.0 180 30");
            case 270 -> shot(mc, "bench_back");
            case 290 -> {
                System.out.println("FIELDS-TOUR DONE");
                mc.stop();
            }
            default -> {
            }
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
