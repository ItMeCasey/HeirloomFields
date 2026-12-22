package com.itmecasey.heirloomfields.neoforge;

import com.itmecasey.heirloomfields.ModInfo;
import net.neoforged.fml.common.Mod;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        Content.register();
        if (System.getenv("HEIRLOOMFIELDS_TOUR") != null) {
            try {
                Class.forName("com.itmecasey.heirloomfields.neoforge.dev.BenchTour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOMFIELDS_TOUR is set but the tour is not in this build (run with -PdevTools)", e);
            }
        }
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.heirloomfields.neoforge.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
