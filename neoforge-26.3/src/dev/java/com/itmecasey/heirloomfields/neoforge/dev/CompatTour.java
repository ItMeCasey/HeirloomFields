package com.itmecasey.heirloomfields.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.neoforge.*;
import com.itmecasey.heirloomfields.neoforge.compat.Pages;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;

/**
 * Dev only: the optional mods of this run. With SMWTI the player looks at each block it has something to say about; with a
 * recipe viewer every page, recipe and item is looked for in it, before and after a data pack reload, and every category
 * is opened. FIELDS-COMPAT lines say PASS or FAIL.
 */
public final class CompatTour {
    private static final String WORLD = "fields_compat";
    private static int ticks;
    private static int y;
    private static boolean loading;
    private static final List<Step> STEPS = new ArrayList<>();
    private static int next;
    private static int wait;
    private static volatile List<Pages.Page> served = List.of();
    private static volatile List<String> recipes = List.of();

    private record Step(int after, Runnable work) {
    }

    private CompatTour() {
    }

    public static void install() {
        BarelyCoreClient.tick(CompatTour::tick);
    }

    private static void tick(Minecraft mc) {
        if (!loading) {
            if (mc.gui.overlay() == null && mc.level == null && mc.gui.screen() != null && ++ticks > 20) {
                start(mc);
            }
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || ++ticks < 60) {
            return;
        }
        if (ticks == 60) {
            y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
            mc.getWindow().setWindowed(1600, 900);
            run("time set noon", "weather clear", "kill @e[type=!player]", "clear @p", "gamemode survival @p",
                    "fill -14 " + (y - 1) + " -8 30 " + (y - 1) + " 8 minecraft:smooth_stone strict");
            steps(mc);
            wait = 60;
        }
        if (--wait > 0) {
            return;
        }
        if (next >= STEPS.size()) {
            System.out.println("FIELDS-COMPAT DONE");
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

    private static void check(String name, boolean ok) {
        System.out.println("FIELDS-COMPAT " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static void steps(Minecraft mc) {
        if (BarelyCoreMods.isLoaded("smwti")) {
            overlay(mc);
        }
        Viewer viewer = BarelyCoreMods.isLoaded("bei") ? new BeiViewer() : BarelyCoreMods.isLoaded("jei") ? new JeiViewer()
                : BarelyCoreMods.isLoaded("roughlyenoughitems") ? new ReiViewer() : null;
        if (viewer == null) {
            System.out.println("FIELDS-COMPAT no recipe viewer in this run");
            return;
        }
        // a second look after a reload: the pages are sent again and must not double or vanish
        for (String when : List.of("on joining", "after a reload")) {
            then(20, () -> server(level -> {
                served = Pages.collect(level.getServer());
                recipes = level.getServer().getRecipeManager().getRecipes().stream().map(h -> h.id().identifier().toString())
                        .filter(id -> id.startsWith(ModInfo.ID + ":")).toList();
            }));
            then(20, () -> compare(viewer, when));
            if (when.equals("on joining")) {
                then(200, () -> run("reload"));
            }
        }
        for (Pages.Category category : Pages.Category.values()) {
            String name = category.name().toLowerCase(Locale.ROOT);
            then(10, () -> mc.gui.setScreen(new InventoryScreen(mc.player)));
            then(20, () -> viewer.open(category));
            then(5, () -> shot(mc, viewer.name() + "_" + name));
            then(5, () -> close(mc));
        }
        for (String item : List.of("breeding_bench", "triticale_seeds", "dried_tea")) {
            then(10, () -> mc.gui.setScreen(new InventoryScreen(mc.player)));
            then(20, () -> viewer.open(stack(item, 1)));
            then(5, () -> shot(mc, viewer.name() + "_item_" + item));
            then(5, () -> close(mc));
        }
    }

    private static void close(Minecraft mc) {
        // a viewer's own screen goes back to the inventory first
        mc.gui.setScreen(null);
        mc.gui.setScreen(null);
    }

    private static void compare(Viewer viewer, String when) {
        String label = viewer.name() + " " + when + ": ";
        check(label + "the server made " + served.size() + " pages and " + recipes.size() + " recipes", !served.isEmpty() && !recipes.isEmpty());
        for (Pages.Category category : Pages.Category.values()) {
            List<String> want = served.stream().filter(p -> p.category() == category).map(p -> p.id().toString()).sorted().toList();
            List<String> have = viewer.pages(category).stream().sorted().toList();
            check(label + category.name().toLowerCase(Locale.ROOT) + " lists " + have.size() + " of " + want.size() + " pages", have.equals(want));
        }
        missing(label + "every recipe", recipes, viewer.recipes());
        missing(label + "every item", Content.ITEMS.stream().map(i -> BuiltInRegistries.ITEM.getKey(i.get()).toString()).toList(), viewer.items());
    }

    private static void missing(String label, List<String> want, Set<String> have) {
        List<String> gone = want.stream().filter(id -> !have.contains(id)).toList();
        check(label + " (" + want.size() + ") " + gone, gone.isEmpty());
    }

    /** One block to look at, with how far above the floor it sits. */
    private record Target(String name, String state, int up) {
    }

    private static final List<Target> TARGETS = List.of(new Target("crop", "tomato_crop[stage=3]", 0),
            new Target("soil", "rich_farmland[moisture=7]", -1), new Target("climber", "grape_trellis[stage=3]", 0),
            new Target("mill", "hand_mill", 0), new Target("mortar", "mortar", 0), new Target("threshing", "threshing_block", 0),
            new Target("compost", "compost_bin", 0), new Target("case", "seed_display_case", 0),
            new Target("bench", "breeding_bench[facing=north,part=foot]", 0));

    private static void overlay(Minecraft mc) {
        then(20, () -> {
            for (int i = 0; i < TARGETS.size(); i++) {
                Target target = TARGETS.get(i);
                int x = i * 3;
                if (target.name().equals("crop") || target.name().equals("climber")) {
                    run("setblock " + x + " " + (y - 1) + " 3 heirloomfields:rich_farmland[moisture=7] strict");
                }
                run("setblock " + x + " " + (y + target.up()) + " 3 heirloomfields:" + target.state() + " strict");
                if (target.name().equals("bench")) {
                    run("setblock " + (x - 1) + " " + y + " 3 heirloomfields:breeding_bench[facing=north,part=head] strict");
                }
            }
        });
        then(20, () -> server(level -> {
            for (int i = 0; i < TARGETS.size(); i++) {
                BlockPos pos = new BlockPos(i * 3, y + TARGETS.get(i).up(), 3);
                switch (TARGETS.get(i).name()) {
                    case "crop", "climber" -> {
                        Soil.set(level, pos.below(), 85);
                        // planted by hand, so that the seed's traits are on it
                        level.removeBlock(pos, false);
                        if (TARGETS.get(i).name().equals("climber")) {
                            level.setBlockAndUpdate(pos, Content.block("trellis").defaultBlockState());
                        }
                        boolean planted = Planting.plant(level, pos, Species.get(TARGETS.get(i).name().equals("climber") ? "grape" : "tomato"),
                                new Traits(4, 3, 5, 2));
                        check("planted the " + TARGETS.get(i).name(), planted);
                    }
                    case "soil" -> Soil.set(level, pos, 85);
                    case "mill" -> put(level, pos, stack("barley", 12));
                    case "mortar" -> put(level, pos, stack("chili", 12));
                    case "threshing" -> put(level, pos, stack("rice", 12));
                    case "compost" -> {
                        for (int n = 0; n < 4; n++) {
                            CompostBlock.add(level, pos, new ItemStack(Items.WHEAT));
                        }
                    }
                    case "case" -> ((SeedCaseBlockEntity) level.getBlockEntity(pos)).store(stack("corn_seeds", 7));
                    default -> {
                        put(level, pos, stack("chili_seeds", 5));
                        ((Container) level.getBlockEntity(pos)).setItem(1, stack("pepper_seeds", 5));
                    }
                }
            }
        }));
        for (int i = 0; i < TARGETS.size(); i++) {
            Target target = TARGETS.get(i);
            double x = i * 3 + 0.5;
            then(40, () -> run("tp @p " + x + " " + y + " 1.6 0 " + (target.up() < 0 ? 42 : 30)));
            then(5, () -> shot(mc, "smwti_" + target.name()));
        }
        // the bench again, from its other half
        then(40, () -> run("tp @p " + ((TARGETS.size() - 1) * 3 - 0.5) + " " + y + " 1.6 0 30"));
        then(5, () -> shot(mc, "smwti_bench_right"));
    }

    private static void put(ServerLevel level, BlockPos pos, ItemStack stack) {
        var box = (Container) level.getBlockEntity(pos);
        box.setItem(0, stack);
        box.setChanged();
    }

    private static ItemStack stack(String name, int count) {
        return new ItemStack(Content.item(name), count);
    }

    private static void server(Consumer<ServerLevel> work) {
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

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "compat_" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> System.out.println("FIELDS-COMPAT saved " + name));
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
        mc.createWorldOpenFlows().createFreshLevel(WORLD, new LevelSettings(WORLD, GameType.SURVIVAL,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
                new WorldOptions(0L, false, false), registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }
}
