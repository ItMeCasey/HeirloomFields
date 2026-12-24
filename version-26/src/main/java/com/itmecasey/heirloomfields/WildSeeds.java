package com.itmecasey.heirloomfields;

import com.itmecasey.barelycore.api.loot.BarelyCoreLoot;
import net.minecraft.resources.Identifier;

/**
 * Wild seeds from grass and village houses on the loaders without a data file that adds drops to another loot table
 * (Fabric and Forge). NeoForge does the same with data/heirloomfields/loot_modifiers. The odds, biomes and seeds are in
 * the loot tables gameplay/grass_break and gameplay/village_seeds, so data packs and KubeJS change them there.
 */
public final class WildSeeds {
    private WildSeeds() {
    }

    public static void register() {
        for (String grass : new String[] {"short_grass", "tall_grass"}) {
            BarelyCoreLoot.addTable(Identifier.withDefaultNamespace("blocks/" + grass), own("gameplay/grass_break"));
        }
        for (String house : new String[] {"plains", "taiga", "savanna", "snowy", "desert"}) {
            BarelyCoreLoot.addTable(Identifier.withDefaultNamespace("chests/village/village_" + house + "_house"),
                    own("gameplay/village_seeds"));
        }
    }

    private static Identifier own(String path) {
        return Identifier.fromNamespaceAndPath(ModInfo.ID, path);
    }
}
