package com.itmecasey.heirloomfields.forge;

import com.itmecasey.heirloomfields.FieldsMod;
import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.WildSeeds;
import com.itmecasey.heirloomfields.client.FieldsClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entry point. Everything goes through Barely Core in the shared code. */
@Mod(ModInfo.ID)
public final class ForgeHeirloomFields {
    public ForgeHeirloomFields() {
        FieldsMod.init();
        WildSeeds.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            FieldsClient.init();
        }
    }
}
