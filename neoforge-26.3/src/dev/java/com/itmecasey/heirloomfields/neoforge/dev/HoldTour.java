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
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dev only: every block that holds something, empty, partly filled and full, then changed by hoppers, hand processing and
 * taking out, then after its chunks have been unloaded. At each look what the client holds is compared with the server.
 */
public final class HoldTour {
    private static final String WORLD = "fields_hold";
    private static int ticks;
    private static int y;
    private static boolean loading;
    private static final List<BlockPos> HOLDERS = new ArrayList<>();
    private static final List<Step> STEPS = new ArrayList<>();
    private static int next;
    private static int wait;

    private record Step(int after, Runnable work) {
    }

    private record Look(String name, double x, double up, double z, float yaw, float pitch) {
    }

    /** The overview of each row: seen from the north, except the case, which opens to the south. */
    private static final List<Look> ROWS = List.of(
            new Look("mill", 0.5, 2.3, -1.6, 0, 32), new Look("mortar", 0.5, 2.3, 6.4, 0, 32),
            new Look("threshing", 0.5, 2.3, 14.4, 0, 32), new Look("compost", 0.5, 2.9, 22.1, 0, 32),
            new Look("case", 0.5, 1.5, 35.4, 180, 18), new Look("bench", 0.5, 2.4, 38.4, 0, 32));

    private static final List<Look> CLOSE = List.of(
            new Look("mill_full", -1.0, 1.9, -0.5, 20, 45), new Look("mill_side", -4.0, 1.7, -0.2, -35, 34), new Look("mill_partial", 0.5, 1.9, -0.3, 0, 48),
            new Look("bench_east", 6.5, 3.4, 44.4, 0, 62), new Look("bench_south", 1.0, 3.4, 45.0, 0, 62),
            new Look("bench_west", -5.5, 3.4, 45.4, 0, 62),
            new Look("mortar_partial", 0.5, 1.8, 8.9, 0, 58), new Look("mortar_full", -1.5, 1.8, 8.9, 0, 58),
            new Look("threshing_full", -1.5, 2.0, 16.6, 0, 55),
            new Look("compost_partial", 2.5, 2.3, 24.6, 0, 58), new Look("compost_full", -1.5, 2.3, 24.6, 0, 58),
            new Look("compost_ready", -3.5, 2.3, 24.6, 0, 58), new Look("compost_side", 0.5, 1.2, 24.0, 0, 18),
            new Look("case_full", -1.5, 1.0, 34.2, 180, 12), new Look("case_partial", 0.5, 1.0, 34.2, 180, 12),
            new Look("bench_full", -3.0, 2.0, 40.8, 0, 48));

    private HoldTour() {
    }

    public static void install() {
        BarelyCoreClient.tick(HoldTour::tick);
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
            run("time set noon", "weather clear", "kill @e[type=!player]", "clear @p", "gamemode creative @p",
                    "tp @p 0.5 " + (y + 3) + " 20 0 40",
                    "fill -14 " + (y - 1) + " -8 14 " + (y - 1) + " 52 minecraft:smooth_stone strict");
            steps(mc);
            wait = 40;
        }
        mc.player.getAbilities().flying = true;
        mc.player.setDeltaMovement(Vec3.ZERO);
        if (--wait > 0) {
            return;
        }
        if (next >= STEPS.size()) {
            System.out.println("FIELDS-HOLD DONE");
            mc.stop();
            return;
        }
        Step step = STEPS.get(next++);
        wait = step.after();
        step.work().run();
    }

    private static void then(int after, Runnable work) {
        STEPS.add(new Step(after, work));
    }

    private static void steps(Minecraft mc) {
        then(30, HoldTour::build);
        then(40, HoldTour::fill);
        then(1, () -> compare("filled"));
        pictures(mc, "", ROWS);
        pictures(mc, "", CLOSE);
        // by hand: the mill and mortar are worked until something comes out, the case gives a stack back, a finished bin is emptied
        then(20, () -> server(level -> {
            var mill = (StationBlockEntity) level.getBlockEntity(at(0, 1));
            for (int i = 0; i < 12; i++) {
                mill.stroke(level);
            }
            var mortar = (StationBlockEntity) level.getBlockEntity(at(0, 9));
            for (int i = 0; i < 12; i++) {
                mortar.stroke(level);
            }
            var box = (SeedCaseBlockEntity) level.getBlockEntity(at(-2, 32));
            for (int i = 0; i < 4; i++) {
                box.takeLast();
            }
            var bench = (BenchBlockEntity) level.getBlockEntity(at(-2, 43));
            bench.removeItem(0, 64);
            var bin = at(-4, 27);
            level.getBlockState(bin).useWithoutItem(level, level.getServer().getPlayerList().getPlayers().get(0),
                    new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(bin), net.minecraft.core.Direction.UP, bin, false));
            level.getEntitiesOfClass(ItemEntity.class, new AABB(-20, y - 2, -10, 20, y + 6, 60)).forEach(ItemEntity::discard);
        }));
        then(1, () -> compare("by_hand"));
        pictures(mc, "after_", List.of(ROWS.get(0), ROWS.get(1), ROWS.get(3), ROWS.get(4), ROWS.get(5)));
        // hoppers: into the empty case, into the empty bin, out of the full case
        then(100, () -> run("setblock 2 " + (y + 1) + " 32 minecraft:hopper[facing=down]",
                "setblock 4 " + (y + 1) + " 27 minecraft:hopper[facing=down]",
                "item replace block 2 " + (y + 1) + " 32 container.0 with heirloomfields:barley_seeds 3",
                "item replace block 2 " + (y + 1) + " 32 container.1 with heirloomfields:corn_seeds 2",
                "item replace block 4 " + (y + 1) + " 27 container.0 with minecraft:wheat 3",
                // and one under the full case takes from it
                "setblock -2 " + (y - 1) + " 32 minecraft:hopper[facing=down]"));
        then(1, () -> compare("hoppers"));
        then(1, () -> run("setblock -4 " + y + " 32 minecraft:hopper[facing=east]", "setblock -3 " + y + " 32 minecraft:air"));
        then(1, () -> run("setblock 2 " + (y + 1) + " 32 minecraft:air", "setblock 4 " + (y + 1) + " 27 minecraft:air"));
        pictures(mc, "hopper_", List.of(ROWS.get(3), ROWS.get(4)));
        // far enough away that the client drops the chunks and the server unloads them
        then(400, () -> run("tp @p 3000.5 " + (y + 3) + " 3000.5 0 40"));
        then(1, () -> server(level -> System.out.println("FIELDS-HOLD away: server still has the chunk "
                + level.getChunkSource().hasChunk(0, 0) + ", client " + Minecraft.getInstance().level.getChunkSource().hasChunk(0, 0))));
        then(60, () -> run("tp @p 0.5 " + (y + 3) + " 20 0 40"));
        then(1, () -> compare("reloaded"));
        pictures(mc, "reload_", ROWS);
    }

    private static void pictures(Minecraft mc, String prefix, List<Look> looks) {
        for (Look look : looks) {
            then(25, () -> run("tp @p " + look.x() + " " + (y + look.up() - 1.62) + " " + look.z() + " " + look.yaw() + " " + look.pitch()));
            then(3, () -> Screenshot.grab(mc.gameDirectory, "hold_" + prefix + look.name() + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                    message -> System.out.println("FIELDS-HOLD saved " + prefix + look.name())));
        }
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, y, z);
    }

    private static void set(int x, int z, String state) {
        run("setblock " + x + " " + y + " " + z + " heirloomfields:" + state + " strict");
        HOLDERS.add(at(x, z));
    }

    private static void build() {
        // in each row the viewer's left is empty, the middle partly filled and the right full
        for (int i = 0; i < 3; i++) {
            set(2 - 2 * i, 1, "hand_mill");
            set(2 - 2 * i, 9, "mortar");
            set(2 - 2 * i, 17, "threshing_block");
        }
        set(4, 1, "hand_mill");
        for (int i = 0; i < 5; i++) {
            set(4 - 2 * i, 25, "compost_bin");
        }
        set(4, 27, "compost_bin");
        set(-4, 27, "compost_bin");
        // the case is looked at from the south, so its row runs the other way
        set(2, 32, "seed_display_case");
        set(0, 32, "seed_display_case");
        set(-2, 32, "seed_display_case");
        set(2, 43, "breeding_bench[facing=north,part=foot]");
        set(-2, 43, "breeding_bench[facing=north,part=foot]");
        run("setblock 1 " + y + " 43 heirloomfields:breeding_bench[facing=north,part=head] strict",
                "setblock -3 " + y + " 43 heirloomfields:breeding_bench[facing=north,part=head] strict");
        // turned ones behind, to see that what they hold turns with them
        set(6, 46, "breeding_bench[facing=east,part=foot]");
        set(0, 46, "breeding_bench[facing=south,part=foot]");
        set(-6, 46, "breeding_bench[facing=west,part=foot]");
        run("setblock 6 " + y + " 45 heirloomfields:breeding_bench[facing=east,part=head] strict",
                "setblock 1 " + y + " 46 heirloomfields:breeding_bench[facing=south,part=head] strict",
                "setblock -6 " + y + " 47 heirloomfields:breeding_bench[facing=west,part=head] strict");
    }

    private static ItemStack stack(String name, int count) {
        return new ItemStack(Content.item(name), count);
    }

    private static void put(BlockEntity holder, int slot, ItemStack stack) {
        var box = (net.minecraft.world.Container) holder;
        box.setItem(slot, stack);
        box.setChanged();
    }

    private static void fill() {
        server(level -> {
            // partly filled
            put(level.getBlockEntity(at(0, 1)), 0, stack("barley", 9));
            put(level.getBlockEntity(at(0, 9)), 0, stack("chili", 9));
            put(level.getBlockEntity(at(0, 17)), 0, stack("rice", 9));
            // full, with what hoppers have not taken yet
            put(level.getBlockEntity(at(-2, 1)), 0, stack("barley", 64));
            put(level.getBlockEntity(at(-2, 1)), 1, stack("barley_flour", 64));
            put(level.getBlockEntity(at(-2, 9)), 0, stack("chili", 64));
            put(level.getBlockEntity(at(-2, 9)), 1, stack("chili_powder", 64));
            put(level.getBlockEntity(at(-2, 17)), 0, stack("rice", 64));
            put(level.getBlockEntity(at(-2, 17)), 1, stack("white_rice", 64));
            put(level.getBlockEntity(at(-2, 17)), 2, stack("straw", 64));
            // the fourth mill has results only
            put(level.getBlockEntity(at(4, 1)), 1, stack("barley_flour", 1));
            ItemStack[] waste = {new ItemStack(Items.WHEAT), stack("tomato", 1), stack("cabbage", 1), new ItemStack(Items.WHEAT_SEEDS),
                    stack("corn", 1), new ItemStack(Items.OAK_LEAVES), stack("onion", 1), stack("strawberry", 1)};
            // bins: empty, 1, 4, 8 still rotting (more added before it can finish), finished
            int[] amounts = {0, 1, 4, 8, 8};
            for (int i = 1; i < 5; i++) {
                BlockPos bin = at(4 - 2 * i, 25);
                for (int n = 0; n < amounts[i]; n++) {
                    CompostBlock.add(level, bin, waste[n].copy());
                }
            }
            level.getBlockState(at(-4, 25)).tick(level, at(-4, 25), level.getRandom());
            for (int n = 0; n < 8; n++) {
                CompostBlock.add(level, at(-4, 27), waste[n].copy());
            }
            level.getBlockState(at(-4, 27)).tick(level, at(-4, 27), level.getRandom());
            String[] seeds = {"barley", "tomato", "cabbage", "onion", "corn", "strawberry", "sunflower", "chili", "pepper"};
            var some = (SeedCaseBlockEntity) level.getBlockEntity(at(0, 32));
            for (int i = 0; i < 3; i++) {
                some.store(stack(seeds[i] + "_seeds", 5));
            }
            var all = (SeedCaseBlockEntity) level.getBlockEntity(at(-2, 32));
            for (String seed : seeds) {
                all.store(stack(seed + "_seeds", 64));
            }
            put(level.getBlockEntity(at(2, 43)), 0, stack("chili_seeds", 1));
            for (BlockPos pos : List.of(at(-2, 43), at(6, 46), at(0, 46), at(-6, 46))) {
                put(level.getBlockEntity(pos), 0, stack("chili_seeds", 64));
                put(level.getBlockEntity(pos), 1, stack("pepper_seeds", 30));
                // a different seed waiting in the output keeps the bench from breeding more
                put(level.getBlockEntity(pos), 2, stack("corn_seeds", 8));
            }
        });
    }

    /** Whether the client has the same things in every holder as the server. */
    private static void compare(String label) {
        server(level -> {
            List<String> real = HOLDERS.stream().map(pos -> contents(level.getBlockEntity(pos))).toList();
            Minecraft mc = Minecraft.getInstance();
            // the packets are on their way: look once they have been handled
            level.getServer().execute(() -> mc.execute(() -> {
                int same = 0;
                for (int i = 0; i < HOLDERS.size(); i++) {
                    String seen = contents(mc.level.getBlockEntity(HOLDERS.get(i)));
                    if (seen.equals(real.get(i))) {
                        same++;
                    } else {
                        System.out.println("FIELDS-HOLD DIFF " + label + " " + HOLDERS.get(i).toShortString() + " server " + real.get(i)
                                + " client " + seen);
                    }
                }
                System.out.println("FIELDS-HOLD " + label + ": " + same + "/" + HOLDERS.size() + " holders match; " + real);
            }));
        });
    }

    private static String contents(BlockEntity holder) {
        if (holder == null) {
            return "none";
        }
        var out = new ArrayList<String>();
        if (holder instanceof CompostBlockEntity bin) {
            bin.scraps().forEach(scrap -> out.add(scrap.toString()));
            out.add("output " + bin.output());
        } else {
            var box = (net.minecraft.world.Container) holder;
            for (int i = 0; i < box.getContainerSize(); i++) {
                if (!box.getItem(i).isEmpty()) {
                    out.add(i + " " + box.getItem(i));
                }
            }
        }
        return out.toString();
    }

    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerLevel> work) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> work.accept(server.overworld()));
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
