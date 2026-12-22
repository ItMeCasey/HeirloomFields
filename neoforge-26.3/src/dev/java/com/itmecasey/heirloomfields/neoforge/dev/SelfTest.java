package com.itmecasey.heirloomfields.neoforge.dev;

import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.heirloomfields.neoforge.BenchBlock;
import com.itmecasey.heirloomfields.neoforge.Content;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;

/** Headless self test: runs on a real server at startup, prints SELFTEST lines and stops the server. Add a check per feature. */
public final class SelfTest {
    private static int failures;

    private SelfTest() {
    }

    public static void install() {
        BarelyCoreEvents.serverStarted(SelfTest::run);
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static void bench(ServerLevel level) {
        Block bench = Content.BLOCKS.stream().map(Supplier::get).filter(BenchBlock.class::isInstance).findFirst().orElseThrow();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos pos = new BlockPos(0, 200, 0);
            BlockState foot = bench.defaultBlockState().setValue(BenchBlock.FACING, facing);
            BlockPos beside = BenchBlock.other(pos, foot);
            level.setBlockAndUpdate(pos, foot);
            bench.setPlacedBy(level, pos, foot, null, ItemStack.EMPTY);
            BlockState head = level.getBlockState(beside);
            check("bench facing " + facing + " fills both halves", level.getBlockState(pos).is(bench) && head.is(bench)
                    && head.getValue(BenchBlock.PART) == BedPart.HEAD && BenchBlock.other(beside, head).equals(pos));
            check("bench facing " + facing + " drops one item from the left half only",
                    Block.getDrops(foot, level, pos, null).size() == 1 && Block.getDrops(head, level, beside, null).isEmpty());
            level.destroyBlock(beside, false);
            check("bench facing " + facing + " breaking the right half removes the left", level.getBlockState(pos).isAir());
            level.setBlockAndUpdate(pos, foot);
            bench.setPlacedBy(level, pos, foot, null, ItemStack.EMPTY);
            level.destroyBlock(pos, false);
            check("bench facing " + facing + " breaking the left half removes the right", level.getBlockState(beside).isAir());
        }
    }

    private static void run(MinecraftServer server) {
        failures = 0;
        try {
            check("server started with " + ModInfo.ID + " loaded", server.overworld() != null);
            check(Content.BLOCKS.size() + " blocks registered",
                    !Content.BLOCKS.isEmpty() && Content.BLOCKS.stream().allMatch(b -> BuiltInRegistries.BLOCK.getKey(b.get()).getNamespace().equals(ModInfo.ID)));
            check(Content.ITEMS.size() + " items registered",
                    !Content.ITEMS.isEmpty() && Content.ITEMS.stream().allMatch(i -> BuiltInRegistries.ITEM.getKey(i.get()).getNamespace().equals(ModInfo.ID)));
            bench(server.overworld());
        } catch (Throwable t) {
            t.printStackTrace();
            check("self test threw " + t, false);
        }
        System.out.println("SELFTEST DONE failures=" + failures);
        server.halt(false);
    }
}
