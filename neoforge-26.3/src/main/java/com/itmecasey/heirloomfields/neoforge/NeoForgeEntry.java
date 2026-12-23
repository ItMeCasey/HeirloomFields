package com.itmecasey.heirloomfields.neoforge;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.neoforge.compat.Pages;
import com.itmecasey.heirloomfields.neoforge.compat.Scripting;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.fml.common.Mod;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        Settings.register();
        Sounds.register();
        Content.register();
        FieldsContent.register();
        // vanilla crops on our soil take their share of it too
        BarelyCoreEvents.blockBreakLate((level, player, pos, state) -> {
            if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                Soil.harvested(level, pos.below());
            }
            return false;
        });
        Pages.register();
        Scripting.install();
        if (System.getenv("HEIRLOOMFIELDS_TOUR") != null) {
            dev("BenchTour", "HEIRLOOMFIELDS_TOUR");
        }
        if (System.getenv("HEIRLOOMFIELDS_HOLD") != null) {
            dev("HoldTour", "HEIRLOOMFIELDS_HOLD");
        }
        if (System.getenv("HEIRLOOMFIELDS_COMPAT") != null) {
            dev("CompatTour", "HEIRLOOMFIELDS_COMPAT");
        }
        if (System.getenv("HEIRLOOMFIELDS_SHAPES") != null) {
            dev("ShapeTour", "HEIRLOOMFIELDS_SHAPES");
        }
        if (System.getenv("MOD_SELFTEST") != null) {
            dev("SelfTest", "MOD_SELFTEST");
        }
    }

    private static void dev(String name, String flag) {
        try {
            Class.forName("com.itmecasey.heirloomfields.neoforge.dev." + name).getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(flag + " is set but the dev class is not in this build (run with -PdevTools)", e);
        }
    }
}
