package com.itmecasey.heirloomfields.neoforge;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** This mod's own particles; Arc Effects takes their place when it is installed and wanted. */
public final class Effects {
    private Effects() {
    }

    public static boolean arc() {
        return Settings.arcEffects.get() && BarelyCoreMods.isLoaded("arceffects");
    }

    public static void burst(ServerLevel level, BlockPos pos, int color) {
        Vec3 at = Vec3.atCenterOf(pos);
        if (arc()) {
            com.itmecasey.heirloomfields.neoforge.compat.ArcFx.sparkle(level, at, color);
        } else {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 8, 0.3, 0.3, 0.3, 0);
        }
    }

    public static void water(ServerLevel level, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(pos);
        if (arc()) {
            com.itmecasey.heirloomfields.neoforge.compat.ArcFx.sparkle(level, at, 0x3F9FE0);
        } else {
            level.sendParticles(ParticleTypes.SPLASH, at.x, at.y - 0.3, at.z, 24, 0.8, 0.1, 0.8, 0);
        }
    }
}
