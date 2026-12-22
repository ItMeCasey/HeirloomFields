package com.itmecasey.heirloomfields.neoforge.dev;

import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import com.itmecasey.heirloomfields.neoforge.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.AABB;

/**
 * Hoppers, pipes and what vanilla contraptions do to the crops. Pipes go through the loader's sided item lookup; hoppers,
 * dispensers, pistons and water run on the server's own ticks, away from the other tests.
 */
final class Automation {
    private static final int Y = 220;
    private static final int STROKE = 100;
    private static final int LOOK = 300;
    private static final int END = 1800;
    private static ServerLevel level;

    private Automation() {
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, Y, z);
    }

    private static void put(BlockPos pos, Block block) {
        level.setBlockAndUpdate(pos, block.defaultBlockState());
    }

    private static void put(BlockPos pos, String block) {
        put(pos, Content.block(block));
    }

    private static ItemStack stack(String name, int count) {
        return new ItemStack(Content.item(name), count);
    }

    private static Container box(BlockPos pos) {
        return (Container) level.getBlockEntity(pos);
    }

    private static int has(BlockPos pos, String item) {
        Container box = box(pos);
        int count = 0;
        for (int i = 0; i < box.getContainerSize(); i++) {
            if (box.getItem(i).is(Content.item(item))) {
                count += box.getItem(i).getCount();
            }
        }
        return count;
    }

    private static int total(BlockPos pos) {
        Container box = box(pos);
        int count = 0;
        for (int i = 0; i < box.getContainerSize(); i++) {
            count += box.getItem(i).getCount();
        }
        return count;
    }

    private static List<ItemStack> loose(BlockPos pos, int reach) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(reach)).stream().map(ItemEntity::getItem).toList();
    }

    private static BlockPos hopper(BlockPos pos, Direction facing, ItemStack... load) {
        level.setBlockAndUpdate(pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing));
        for (int i = 0; i < load.length; i++) {
            box(pos).setItem(i, load[i]);
        }
        return pos;
    }

    /** A chest with a hopper over it, under whatever stands at {@code pos}; returns the chest. */
    private static BlockPos drain(BlockPos pos) {
        put(pos.below(2), Blocks.CHEST);
        hopper(pos.below(), Direction.DOWN);
        return pos.below(2);
    }

    private static BlockPos bench(BlockPos pos) {
        put(pos, "breeding_bench");
        Content.block("breeding_bench").setPlacedBy(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY);
        return BenchBlock.other(pos, level.getBlockState(pos));
    }

    private static BarelyCoreItemStorage pipe(BlockPos pos, Direction side) {
        return BarelyCoreTransfers.items(level, pos, side);
    }

    private static int extractable(BarelyCoreItemStorage storage) {
        int count = 0;
        for (int i = 0; i < storage.size(); i++) {
            count += storage.extract(i, 64, true).getCount();
        }
        return count;
    }

    static void pipes(ServerLevel in) {
        level = in;
        BlockPos foot = at(0, -6);
        put(foot.below(), Blocks.STONE);
        BlockPos head = bench(foot);
        BenchBlockEntity bench = (BenchBlockEntity) level.getBlockEntity(foot);
        boolean all = true;
        for (BlockPos half : List.of(foot, head)) {
            for (Direction side : Direction.values()) {
                all &= pipe(half, side) != null;
            }
        }
        BlockPos station = at(3, -6);
        BlockPos bin = at(6, -6);
        BlockPos seedCase = at(9, -6);
        put(station, "hand_mill");
        put(bin, "compost_bin");
        put(seedCase, "seed_display_case");
        for (BlockPos pos : List.of(station, bin, seedCase)) {
            for (Direction side : Direction.values()) {
                all &= pipe(pos, side) != null;
            }
        }
        check("pipes find the bench on both halves, the stations, the bin and the seed case on every side", all);

        check("a pipe can simulate without changing anything", pipe(head, Direction.UP).insert(stack("chili_seeds", 4), true).isEmpty()
                && bench.getItem(0).isEmpty());
        pipe(head, Direction.UP).insert(stack("chili_seeds", 4), false);
        pipe(foot, Direction.NORTH).insert(stack("pepper_seeds", 4), false);
        ItemStack stone = pipe(foot, Direction.UP).insert(new ItemStack(Items.STONE, 3), false);
        ItemStack below = pipe(foot, Direction.DOWN).insert(stack("corn_seeds", 3), false);
        check("into the bench: the top fills the first parent, a side the second, the bottom and other items nothing",
                bench.getItem(0).is(Content.item("chili_seeds")) && bench.getItem(1).is(Content.item("pepper_seeds"))
                        && stone.getCount() == 3 && below.getCount() == 3);
        boolean parents = false;
        for (Direction side : Direction.values()) {
            parents |= extractable(pipe(foot, side)) > 0 || extractable(pipe(head, side)) > 0;
        }
        bench.setItem(2, stack("barley_seeds", 2));
        check("a pipe takes the bred seeds and never a parent", !parents && extractable(pipe(foot, Direction.DOWN)) == 2
                && extractable(pipe(head, Direction.EAST)) == 2);
        bench.clearContent();
        bench.setItem(0, stack("corn_seeds", 3));
        dropped(foot);
        level.destroyBlock(head, true);
        check("breaking the right half drops the bench's seeds once", loose(foot, 3).stream()
                .filter(s -> s.is(Content.item("corn_seeds"))).mapToInt(ItemStack::getCount).sum() == 3);
        dropped(foot);

        StationBlockEntity mill = (StationBlockEntity) level.getBlockEntity(station);
        check("a pipe loads only what a station works", pipe(station, Direction.UP).insert(new ItemStack(Items.STONE), false).getCount() == 1
                && pipe(station, Direction.UP).insert(stack("barley", 2), false).isEmpty() && mill.input().getCount() == 2
                && level.getBlockState(station).getValue(StationBlock.STAGE) == 1 && extractable(pipe(station, Direction.DOWN)) == 0);
        put(station.east(), Blocks.CHEST);
        for (int i = 0; i < 8; i++) {
            mill.stroke(level);
        }
        check("beside a container the results wait for it", loose(station, 2).isEmpty() && extractable(pipe(station, Direction.DOWN)) == 2
                && level.getBlockState(station).getValue(StationBlock.STAGE) == 0);
        level.setBlockAndUpdate(station.east(), Blocks.AIR.defaultBlockState());

        CompostBlockEntity compost = (CompostBlockEntity) level.getBlockEntity(bin);
        check("a simulated fill leaves the bin alone", pipe(bin, Direction.UP).insert(new ItemStack(Items.WHEAT, 20), true).getCount() == 12
                && compost.count() == 0);
        check("a pipe fills the bin and no further", pipe(bin, Direction.UP).insert(new ItemStack(Items.WHEAT, 5), false).isEmpty()
                && pipe(bin, Direction.WEST).insert(new ItemStack(Items.WHEAT, 20), false).getCount() == 17 && compost.count() == 8
                && extractable(pipe(bin, Direction.DOWN)) == 0);
        level.getBlockState(bin).tick(level, bin, level.getRandom());
        int ready = extractable(pipe(bin, Direction.DOWN));
        for (int i = 0; i < pipe(bin, Direction.DOWN).size(); i++) {
            pipe(bin, Direction.DOWN).extract(i, 64, false);
        }
        check("a pipe takes the compost and the bin starts over", ready == 2 && compost.count() == 0
                && level.getBlockState(bin).getValue(CompostBlock.STAGE) == 0);

        check("a pipe stores and takes seeds, nothing else, in the seed case",
                pipe(seedCase, Direction.UP).insert(new ItemStack(Items.WHEAT_SEEDS), false).getCount() == 1
                        && pipe(seedCase, Direction.UP).insert(stack("corn_seeds", 5), false).isEmpty()
                        && level.getBlockState(seedCase).getValue(SeedCaseBlock.STAGE) == 1
                        && extractable(pipe(seedCase, Direction.DOWN)) == 5);
        for (BlockPos pos : List.of(station, bin, seedCase)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    private static void dropped(BlockPos pos) {
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4)).forEach(ItemEntity::discard);
    }

    private static BlockPos chain, headChain, mill, thresher, binAt, caseAt, held;
    private static BlockPos chainOut, headOut, millOut, threshOut, binOut, caseOut;
    private static BlockPos meal, wet, wheat, pistonCrop, pistonShroom, seeder;

    /** Farmland at {@code pos} holding a crop of the given stage. */
    private static void crop(BlockPos pos, String name, int stage) {
        put(pos.below(2), Blocks.STONE);
        level.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), 2);
        level.setBlock(pos, Content.block(name).defaultBlockState().setValue(CropPlant.STAGE, stage), 2);
    }

    /** A walled source right west of {@code pos}. */
    private static void water(BlockPos pos) {
        for (BlockPos wall : List.of(pos.east(), pos.north(), pos.south(), pos.west().north(), pos.west().south(), pos.west(2))) {
            put(wall, Blocks.STONE);
        }
        put(pos.west().below(), Blocks.STONE);
        put(pos.west(), Blocks.WATER);
    }

    static void setUp(ServerLevel in) {
        level = in;
        // breeding with hoppers only: one above, one at a side, one below
        chain = at(4, 6);
        bench(chain);
        chainOut = drain(chain);
        hopper(chain.above(), Direction.DOWN, stack("chili_seeds", 3));
        hopper(chain.south(), Direction.NORTH, stack("pepper_seeds", 3));
        // the right half feeds and empties the same slots
        headChain = at(10, 6);
        BlockPos head = bench(headChain);
        headOut = drain(head);
        hopper(head.above(), Direction.DOWN, stack("corn_seeds", 2));
        ((BenchBlockEntity) level.getBlockEntity(headChain)).setItem(2, stack("barley_seeds", 2));

        mill = at(16, 6);
        put(mill, "hand_mill");
        millOut = drain(mill);
        hopper(mill.above(), Direction.DOWN, stack("barley", 3));
        thresher = at(20, 6);
        put(thresher, "threshing_block");
        threshOut = drain(thresher);
        hopper(thresher.above(), Direction.DOWN, stack("rice", 2));
        binAt = at(24, 6);
        put(binAt, "compost_bin");
        binOut = drain(binAt);
        hopper(binAt.above(), Direction.DOWN, new ItemStack(Items.WHEAT, 16));
        caseAt = at(28, 6);
        put(caseAt, "seed_display_case");
        caseOut = drain(caseAt);
        hopper(caseAt.above(), Direction.DOWN, stack("corn_seeds", 5), new ItemStack(Items.WHEAT_SEEDS, 2));
        held = at(32, 6);
        put(held.below(), Blocks.STONE);
        put(held, "seed_display_case");
        hopper(held.above(), Direction.DOWN, stack("oat_seeds", 4));

        // a floor under the contraptions, so what they drop stays near
        for (BlockPos floor : BlockPos.betweenClosed(at(34, 1).below(2), at(68, 11).below(2))) {
            put(floor, Blocks.STONE);
        }
        // a dispenser of bone meal facing a young crop
        meal = at(36, 6);
        crop(meal, "barley_crop", 0);
        level.setBlock(meal.west(), Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST), 2);
        box(meal.west()).setItem(0, new ItemStack(Items.BONE_MEAL, 1));
        put(meal.west(2), Blocks.REDSTONE_BLOCK);
        // a dispenser of seeds facing bare farmland
        seeder = at(40, 6);
        crop(seeder, "barley_crop", 0);
        level.setBlock(seeder, Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(seeder.west(), Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST), 2);
        box(seeder.west()).setItem(0, stack("barley_seeds", 1));
        put(seeder.west(2), Blocks.REDSTONE_BLOCK);
        // water let onto ripe crops, this mod's and vanilla's
        wet = at(44, 6);
        crop(wet, "barley_crop", 3);
        water(wet);
        wheat = at(62, 6);
        crop(wheat, "barley_crop", 3);
        level.setBlock(wheat, ((CropBlock) Blocks.WHEAT).getStateForAge(7), 2);
        water(wheat);
        // a piston pushing into a ripe crop, and into a grown mushroom
        pistonCrop = at(50, 6);
        crop(pistonCrop, "barley_crop", 3);
        level.setBlock(pistonCrop.west(), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST), 2);
        put(pistonCrop.west(2), Blocks.REDSTONE_BLOCK);
        pistonShroom = at(56, 6);
        put(pistonShroom.below(), "mushroom_bed");
        level.setBlock(pistonShroom, Content.block("shiitake_mushroom").defaultBlockState().setValue(MushroomPlant.STAGE, 2), 2);
        level.setBlock(pistonShroom.west(), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST), 2);
        put(pistonShroom.west(2), Blocks.REDSTONE_BLOCK);
        for (BlockPos pos : List.of(meal.west(), seeder.west(), pistonCrop.west(), pistonShroom.west())) {
            level.updateNeighborsAt(pos.west(), Blocks.REDSTONE_BLOCK);
        }
    }

    static void tick(MinecraftServer server, int at) {
        if (at == STROKE) {
            StationBlockEntity handMill = (StationBlockEntity) level.getBlockEntity(mill);
            StationBlockEntity block = (StationBlockEntity) level.getBlockEntity(thresher);
            for (int i = 0; i < 12; i++) {
                handMill.stroke(level);
                block.stroke(level);
            }
        } else if (at == LOOK) {
            look();
        } else if (at == END) {
            slow();
            SelfTest.finish(server);
        }
    }

    private static void look() {
        check("hoppers fill both bench parents, from above and from a side", has(chain, "chili_seeds") == 3
                && has(chain, "pepper_seeds") == 3);
        check("hoppers on the right half feed and empty the bench", has(headChain, "corn_seeds") == 2
                && has(headOut, "barley_seeds") == 2 && total(headOut) == 2);
        check("hopper into the mill, turned by hand, hopper out: " + has(millOut, "barley_flour") + " flour",
                has(millOut, "barley_flour") == 3 && total(millOut) == 3);
        check("the threshing block's rice and straw both leave by hopper", has(threshOut, "white_rice") == 2
                && has(threshOut, "straw") == 2 && total(threshOut) == 4);
        check("seeds pass through the seed case and other items stay behind", has(caseOut, "corn_seeds") == 5 && total(caseOut) == 5
                && total(caseAt.above()) == 2 && level.getBlockState(caseAt).getValue(SeedCaseBlock.STAGE) == 0);
        check("a hopper stocks the seed case", has(held, "oat_seeds") == 4 && level.getBlockState(held).getValue(SeedCaseBlock.STAGE) == 1);
        // a random tick may grow it once more before this runs, so the meal being used up is what proves the dispenser did it
        check("a dispenser's bone meal grows a crop", level.getBlockState(meal).getValue(CropPlant.STAGE) >= 1
                && box(meal.west()).getItem(0).isEmpty());
        check("a dispenser drops seeds instead of planting them", level.getBlockState(seeder).isAir()
                && loose(seeder, 6).stream().anyMatch(s -> s.is(Content.item("barley_seeds"))));
        check("water flows against a ripe mod crop and leaves it standing", level.getBlockState(wet).getBlock() instanceof CropPlant
                && level.getFluidState(wet.west()).isSource());
        check("the same water washes vanilla wheat away", !level.getBlockState(wheat).is(Blocks.WHEAT)
                && loose(wheat, 6).stream().anyMatch(s -> s.is(Items.WHEAT)));
        check("a piston cannot harvest a crop", level.getBlockState(pistonCrop).getBlock() instanceof CropPlant
                && !level.getBlockState(pistonCrop.west()).getValue(PistonBaseBlock.EXTENDED));
        check("a piston harvests a grown mushroom and leaves the bed", !(level.getBlockState(pistonShroom).getBlock() instanceof MushroomPlant)
                && loose(pistonShroom, 6).stream().anyMatch(s -> s.is(Content.item("shiitake")))
                && level.getBlockState(pistonShroom.below()).is(Content.block("mushroom_bed")));
    }

    /** Breeding and composting take a minute each. */
    private static void slow() {
        check("a bench fed and emptied by hoppers breeds on its own", total(chainOut) == 2 && has(chain, "chili_seeds") == 2
                && has(chain, "pepper_seeds") == 2);
        check("a bin fed and emptied by hoppers composts and takes the next batch: " + has(binOut, "compost") + " compost, "
                + ((CompostBlockEntity) level.getBlockEntity(binAt)).count() + " waiting", has(binOut, "compost") == 2
                && ((CompostBlockEntity) level.getBlockEntity(binAt)).count() == 8);
    }

    private static void check(String name, boolean ok) {
        SelfTest.check(name, ok);
    }
}
