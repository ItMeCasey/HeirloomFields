package com.itmecasey.heirloomfields;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.heirloomfields.compat.Pages;
import com.itmecasey.heirloomfields.compat.Scripting;
import net.minecraft.world.level.block.CropBlock;

/** The mod on every loader; each loader's entry point calls this once. Everything goes through Barely Core. */
public final class FieldsMod {
    private FieldsMod() {
    }

    public static void init() {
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
        dev("BenchTour", "HEIRLOOMFIELDS_TOUR");
        dev("HoldTour", "HEIRLOOMFIELDS_HOLD");
        dev("CompatTour", "HEIRLOOMFIELDS_COMPAT");
        dev("ShapeTour", "HEIRLOOMFIELDS_SHAPES");
        dev("SelfTest", "MOD_SELFTEST");
    }

    /** Starts a dev check when its variable is set; only builds made with -PdevTools have the classes. */
    static void dev(String name, String flag) {
        if (System.getenv(flag) == null) {
            return;
        }
        try {
            Class.forName("com.itmecasey.heirloomfields.dev." + name).getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(flag + " is set but the dev class is not in this build (run with -PdevTools)", e);
        }
    }
}
