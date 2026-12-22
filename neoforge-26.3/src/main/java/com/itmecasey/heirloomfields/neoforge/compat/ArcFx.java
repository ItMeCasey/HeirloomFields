package com.itmecasey.heirloomfields.neoforge.compat;

import com.itmecasey.arceffects.api.Anchor;
import com.itmecasey.arceffects.api.ArcEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Arc Effects. Only loaded, and only called, when it is installed. */
public final class ArcFx {
    private ArcFx() {
    }

    public static void sparkle(ServerLevel level, Vec3 at, int color) {
        try {
            ArcEffects.preset("orbs").color(color).from(Anchor.at(at)).to(Anchor.at(at.add(0, 1, 0))).life(15).light(0).silent().play(level);
        } catch (RuntimeException | LinkageError e) {
            System.out.println("Heirloom Fields: Arc Effects would not play: " + e);
        }
    }
}
