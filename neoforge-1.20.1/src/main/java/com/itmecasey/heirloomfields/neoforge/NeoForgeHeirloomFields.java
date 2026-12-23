package com.itmecasey.heirloomfields.neoforge;

import com.itmecasey.heirloomfields.FieldsMod;
import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.WildSeeds;
import com.itmecasey.heirloomfields.client.FieldsClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** NeoForge entry point. NeoForge for 1.20.1 keeps the Forge package names. */
@Mod(ModInfo.ID)
public final class NeoForgeHeirloomFields {
    public NeoForgeHeirloomFields() {
        FieldsMod.init();
        // NeoForge 47 cannot add a loot table to another from a data file
        WildSeeds.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            FieldsClient.init();
        }
    }
}
