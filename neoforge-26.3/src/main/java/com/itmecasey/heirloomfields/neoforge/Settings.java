package com.itmecasey.heirloomfields.neoforge;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.heirloomfields.ModInfo;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Every number of the mod, editable in the config screen. Days are game days (24000 ticks). */
public final class Settings {
    public static Supplier<Integer> newFertility, drainPerHarvest, compostRestore, fertilizerRestore, poorBelow, richFrom, verySlowBelow, cappedGrade;
    public static Supplier<Double> slowFactor, verySlowFactor;
    public static Supplier<Integer> minLight, maxClimb;
    public static Supplier<Double> drySoilFactor, uplandRiceFactor, trellisYield;
    public static Supplier<Double> yieldPerStar, speedPerStar, hardinessPerStar, starUpChance, starDownChance;
    public static Supplier<Boolean> climateMatters, greenhouse, seasonsEnabled;
    public static Supplier<Double> wrongClimateYield, wrongClimateGrowth;
    public static Supplier<Integer> greenhouseReach;
    private static final Map<String, Supplier<Double>> SEASONS = new HashMap<>();
    public static Supplier<Double> breedSeconds, hybridChance;
    public static Supplier<Integer> bredSeeds;
    public static Supplier<Double> giantChance;
    public static Supplier<Integer> giantMinFertility;
    public static Supplier<Double> mushroomDays;
    public static Supplier<Integer> mushroomMaxLight;
    public static Supplier<Integer> compostItems, compostOutput;
    public static Supplier<Double> compostSeconds;
    public static Supplier<Integer> millStrokes, threshStrokes, grindStrokes;
    public static Supplier<Integer> scytheRadius, scytheUses, waterUses, waterRadius, pouchRadius, channelRange, channelReach, scarecrowRadius;
    public static Supplier<Double> waterBoostChance;
    public static Supplier<Boolean> arcEffects;
    private static final Map<String, Supplier<Double>> DAYS = new HashMap<>();
    private static final Map<String, Supplier<Double>> MIN = new HashMap<>();
    private static final Map<String, Supplier<Double>> MAX = new HashMap<>();
    public static final String[] SEASON_NAMES = {"spring", "summer", "autumn", "winter"};

    private Settings() {
    }

    static void register() {
        var b = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.SYNCED, ModInfo.ID + "-server.toml");
        b.push("soil");
        newFertility = b.comment("Fertility of new farmland").define("newFertility", 70, 0, 100);
        drainPerHarvest = b.comment("Fertility each harvest takes").define("drainPerHarvest", 10, 0, 100);
        compostRestore = b.comment("Fertility one compost gives back").define("compostRestore", 30, 0, 100);
        fertilizerRestore = b.comment("Fertility one fertilizer gives back").define("fertilizerRestore", 50, 0, 100);
        poorBelow = b.comment("Below this, soil is poor and crops grow slower").define("poorBelow", 40, 0, 100);
        slowFactor = b.comment("How much longer growth takes on poor soil").define("slowFactor", 1.25, 1.0, 10.0);
        verySlowBelow = b.comment("Below this, soil is exhausted").define("verySlowBelow", 15, 0, 100);
        verySlowFactor = b.comment("How much longer growth takes on exhausted soil").define("verySlowFactor", 1.5, 1.0, 10.0);
        cappedGrade = b.comment("Best grade a harvest from exhausted soil can have").define("cappedGrade", 2, 1, 5);
        richFrom = b.comment("From this fertility soil is rich").define("richFrom", 80, 0, 101);
        b.pop();
        b.push("growth");
        minLight = b.comment("Light a crop needs to grow").define("minLight", 9, 0, 15);
        drySoilFactor = b.comment("How much longer growth takes on dry farmland").define("drySoilFactor", 2.0, 1.0, 10.0);
        uplandRiceFactor = b.comment("How much longer rice takes on farmland than in a paddy").define("uplandRiceFactor", 1.5, 1.0, 10.0);
        maxClimb = b.comment("How many trellises high a climber grows").define("maxClimb", 3, 1, 8);
        trellisYield = b.comment("Extra produce from a climber on a trellis").define("trellisYield", 1.0, 0.0, 16.0);
        b.pop();
        b.push("traits");
        yieldPerStar = b.comment("Extra produce for each yield star above the first, rounded down").define("yieldPerStar", 0.5, 0.0, 8.0);
        speedPerStar = b.comment("How much faster each speed star above the first makes growth").define("speedPerStar", 0.1, 0.0, 0.24);
        hardinessPerStar = b.comment("Share of the wrong climate penalty each hardiness star above the first removes").define("hardinessPerStar", 0.25, 0.0, 0.25);
        starUpChance = b.comment("Chance a bred seed's trait is a star better").define("starUpChance", 0.15, 0.0, 1.0);
        starDownChance = b.comment("Chance a bred seed's trait is a star worse").define("starDownChance", 0.1, 0.0, 1.0);
        b.pop();
        b.push("climate");
        climateMatters = b.comment("Whether a crop in the wrong climate does worse").define("climateMatters", true);
        wrongClimateYield = b.comment("Share of the produce a crop gives in the wrong climate").define("wrongClimateYield", 0.5, 0.0, 1.0);
        wrongClimateGrowth = b.comment("How much longer growth takes in the wrong climate").define("wrongClimateGrowth", 1.0, 1.0, 10.0);
        greenhouse = b.comment("Greenhouse glass above a crop makes its climate right").define("greenhouse", true);
        greenhouseReach = b.comment("How high above a crop greenhouse glass still counts").define("greenhouseReach", 16, 1, 64);
        b.pop();
        b.push("seasons");
        seasonsEnabled = b.comment("Apply season multipliers when something tells the mod the season").define("seasonsEnabled", true);
        for (String season : SEASON_NAMES) {
            SEASONS.put(season, b.comment("Growth speed in " + season).define(season, season.equals("winter") ? 0.5 : 1.0, 0.0, 10.0));
        }
        b.pop();
        b.push("breeding");
        breedSeconds = b.comment("Seconds the breeding bench takes").define("breedSeconds", 60.0, 0.05, 3600.0);
        hybridChance = b.comment("Chance of a hybrid when the two seeds allow one").define("hybridChance", 0.1, 0.0, 1.0);
        bredSeeds = b.comment("Seeds one breeding gives").define("bredSeeds", 2, 1, 16);
        b.pop();
        b.push("giant");
        giantChance = b.comment("Chance a ripe 2 by 2 patch turns giant on a random tick").define("giantChance", 0.02, 0.0, 1.0);
        giantMinFertility = b.comment("Fertility all four soils need").define("giantMinFertility", 70, 0, 100);
        b.pop();
        b.push("mushrooms");
        mushroomDays = b.comment("Days a mushroom takes to grow").define("mushroomDays", 1.5, 0.01, 100.0);
        mushroomMaxLight = b.comment("Brightest light mushrooms grow in").define("mushroomMaxLight", 12, 0, 15);
        b.pop();
        b.push("compost");
        compostItems = b.comment("Items that fill the compost bin").define("compostItems", 8, 1, 64);
        compostSeconds = b.comment("Seconds a full bin takes").define("compostSeconds", 60.0, 0.05, 3600.0);
        compostOutput = b.comment("Compost from one full bin").define("compostOutput", 2, 1, 64);
        b.pop();
        b.push("stations");
        millStrokes = b.comment("Turns of the hand mill for one item").define("millStrokes", 4, 1, 100);
        threshStrokes = b.comment("Strikes on the threshing block for one item").define("threshStrokes", 3, 1, 100);
        grindStrokes = b.comment("Grinds of the mortar for one item").define("grindStrokes", 4, 1, 100);
        b.pop();
        b.push("tools");
        scytheRadius = b.comment("How far around the clicked crop the scythe reaches").define("scytheRadius", 1, 0, 4);
        scytheUses = b.comment("Crops a scythe cuts before it breaks, 0 for never").define("scytheUses", 500, 0, 100000);
        waterUses = b.comment("Waterings from one full can").define("waterUses", 16, 1, 1000);
        waterRadius = b.comment("How far around the clicked block the can waters").define("waterRadius", 1, 0, 4);
        waterBoostChance = b.comment("Chance watering advances a crop one stage").define("waterBoostChance", 0.1, 0.0, 1.0);
        pouchRadius = b.comment("How far around the clicked block the seed pouch plants").define("pouchRadius", 1, 0, 4);
        channelRange = b.comment("How many channels water runs from its source").define("channelRange", 16, 1, 32);
        channelReach = b.comment("How far from a wet channel farmland stays wet").define("channelReach", 4, 1, 8);
        scarecrowRadius = b.comment("How far a scarecrow keeps farmland from being trampled, 0 for off").define("scarecrowRadius", 8, 0, 16);
        b.pop();
        b.push("effects");
        arcEffects = b.comment("Use Arc Effects for this mod's effects when it is installed").define("arcEffects", true);
        b.pop();
        b.push("crops");
        for (Species s : Species.ALL.values()) {
            b.push(s.id());
            DAYS.put(s.id(), b.comment("Game days from seed to ripe").define("days", s.days(), 0.01, 100.0));
            MIN.put(s.id(), b.comment("Coldest biome temperature it likes").define("minTemperature", s.minTemperature(), -1.0, 3.0));
            MAX.put(s.id(), b.comment("Hottest biome temperature it likes").define("maxTemperature", s.maxTemperature(), -1.0, 3.0));
            b.pop();
        }
        b.pop();
        b.register();
    }

    public static double days(Species s) {
        return DAYS.get(s.id()).get();
    }

    public static double min(Species s) {
        return MIN.get(s.id()).get();
    }

    public static double max(Species s) {
        return MAX.get(s.id()).get();
    }

    public static double season(String name) {
        Supplier<Double> value = SEASONS.get(name);
        return value == null ? 1 : value.get();
    }

    static int ticks(double seconds) {
        return Math.max(1, (int) Math.round(seconds * 20));
    }
}
