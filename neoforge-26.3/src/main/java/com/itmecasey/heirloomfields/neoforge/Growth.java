package com.itmecasey.heirloomfields.neoforge;

import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

/** How fast things grow, and whether the climate suits them. */
public final class Growth {
    /** Random ticks one block gets in a game day at the default tick speed. */
    private static final double TICKS_PER_DAY = 24000.0 * 3 / 4096;
    /** A seasons mod, a script or another mod sets this: the season of a level (spring, summer, autumn, winter), or null. */
    private static Function<ServerLevel, String> seasons;
    private static String scriptSeason;

    private Growth() {
    }

    public static void setSeasonProvider(Function<ServerLevel, String> provider) {
        seasons = provider;
    }

    public static void setSeason(String season) {
        scriptSeason = season;
    }

    public static String season(ServerLevel level) {
        return scriptSeason != null ? scriptSeason : seasons != null ? seasons.apply(level) : null;
    }

    public static boolean likesClimate(Species species, LevelReader level, BlockPos pos) {
        if (!Settings.climateMatters.get()) {
            return true;
        }
        // rounded, so a biome at exactly 0.8 counts as 0.8
        double temperature = Math.round(level.getBiome(pos).value().getBaseTemperature() * 100) / 100.0;
        return temperature >= Settings.min(species) && temperature <= Settings.max(species) || greenhouse(level, pos);
    }

    private static boolean greenhouse(LevelReader level, BlockPos pos) {
        if (!Settings.greenhouse.get()) {
            return false;
        }
        for (int i = 1; i <= Settings.greenhouseReach.get(); i++) {
            if (level.getBlockState(pos.above(i)).is(Content.block("greenhouse_glass"))) {
                return true;
            }
        }
        return false;
    }

    /** How much of the wrong climate penalty still applies to a plant with this hardiness. */
    public static double penalty(Traits traits) {
        return Math.max(0, 1 - Settings.hardinessPerStar.get() * (traits.hardiness() - 1));
    }

    private static double soil(int fertility) {
        return fertility < Settings.verySlowBelow.get() ? Settings.verySlowFactor.get()
                : fertility < Settings.poorBelow.get() ? Settings.slowFactor.get() : 1;
    }

    /** The chance that one random tick moves a crop on a stage; three stages make it ripe. */
    public static double chance(ServerLevel level, BlockPos pos, CropPlant.Kind kind, Species species, Traits traits) {
        BlockPos under = Soil.under(level, pos);
        BlockState soil = level.getBlockState(under);
        double slower = soil(Soil.fertility(level, under));
        if (kind != CropPlant.Kind.PADDY) {
            if (soil.hasProperty(FarmlandBlock.MOISTURE) && soil.getValue(FarmlandBlock.MOISTURE) == 0) {
                slower *= Settings.drySoilFactor.get();
            }
            if (species.paddy()) {
                slower *= Settings.uplandRiceFactor.get();
            }
        }
        if (!likesClimate(species, level, pos)) {
            slower *= 1 + (Settings.wrongClimateGrowth.get() - 1) * penalty(traits);
        }
        slower *= 1 - Settings.speedPerStar.get() * (traits.speed() - 1);
        double chance = 3 / (Settings.days(species) * TICKS_PER_DAY * slower);
        String season = Settings.seasonsEnabled.get() ? season(level) : null;
        return season == null ? chance : chance * Settings.season(season);
    }

    public static double mushroomChance() {
        return 2 / (Settings.mushroomDays.get() * TICKS_PER_DAY);
    }
}
