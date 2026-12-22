package com.itmecasey.heirloomfields.neoforge.compat;

import com.itmecasey.heirloomfields.neoforge.CropPlant;
import com.itmecasey.heirloomfields.neoforge.FieldsEvents;
import com.itmecasey.heirloomfields.neoforge.Growth;
import com.itmecasey.heirloomfields.neoforge.Soil;
import com.itmecasey.heirloomfields.neoforge.Species;
import com.itmecasey.heirloomfields.neoforge.Traits;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The {@code HeirloomFields} global scripts get. Each script type has its own, so a reload drops only its listeners. */
public final class FieldsApi {
    private final String owner;

    public FieldsApi(String owner) {
        this.owner = owner;
    }

    /** Listens to "harvest", "bred" or "processed". */
    public boolean on(String event, Consumer<FieldsEvents.Event> listener) {
        return FieldsEvents.on(owner, event, listener);
    }

    /** Fertility of the farmland at this block, or -1 when it is not farmland. */
    public int fertility(Level level, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        return Soil.isFarmland(level.getBlockState(pos)) ? Soil.fertility(level, pos) : -1;
    }

    public boolean setFertility(Level level, int x, int y, int z, int value) {
        return Soil.set(level, new BlockPos(x, y, z), value);
    }

    /** The crop growing at this block, or null. */
    public String crop(Level level, int x, int y, int z) {
        return level.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof CropPlant plant ? plant.species.id() : null;
    }

    /** 0 to 3 for a crop, otherwise -1. */
    public int stage(Level level, int x, int y, int z) {
        BlockState state = level.getBlockState(new BlockPos(x, y, z));
        return state.getBlock() instanceof CropPlant ? state.getValue(CropPlant.STAGE) : -1;
    }

    public List<String> species() {
        return List.copyOf(Species.ALL.keySet());
    }

    /** An ingredient's grade, 1 to 5. */
    public int grade(ItemStack stack) {
        return Traits.gradeOf(stack);
    }

    /** A seed's traits as [yield, speed, flavor, hardiness]. */
    public int[] traits(ItemStack stack) {
        Traits t = Traits.of(stack);
        return new int[] {t.yield(), t.speed(), t.flavor(), t.hardiness()};
    }

    public ItemStack setTraits(ItemStack stack, int yield, int speed, int flavor, int hardiness) {
        return new Traits(clamp(yield), clamp(speed), clamp(flavor), clamp(hardiness)).seed(stack);
    }

    private static int clamp(int stars) {
        return Math.clamp(stars, 1, 5);
    }

    /** The season crops grow by: spring, summer, autumn, winter, or null for none. */
    public void setSeason(String season) {
        Growth.setSeason(season);
    }

    public String season(ServerLevel level) {
        return Growth.season(level);
    }
}
