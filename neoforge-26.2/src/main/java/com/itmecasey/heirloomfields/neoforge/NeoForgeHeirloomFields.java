package com.itmecasey.heirloomfields.neoforge;

import com.itmecasey.heirloomfields.FieldsMod;
import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.client.FieldsClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/** NeoForge entry point. Everything goes through Barely Core in the shared code. */
@Mod(ModInfo.ID)
public final class NeoForgeHeirloomFields {
    public NeoForgeHeirloomFields() {
        FieldsMod.init();
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            FieldsClient.init();
        }
    }
}
