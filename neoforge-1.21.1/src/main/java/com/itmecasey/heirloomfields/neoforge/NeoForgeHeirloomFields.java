package com.itmecasey.heirloomfields.neoforge;

import com.itmecasey.heirloomfields.FieldsMod;
import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.client.FieldsClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
// core-bypass: Barely Core has no villager trades
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge entry point. Everything goes through Barely Core in the shared code. */
@Mod(ModInfo.ID)
public final class NeoForgeHeirloomFields {
    public NeoForgeHeirloomFields() {
        FieldsMod.init();
        // core-bypass: see the import
        NeoForge.EVENT_BUS.addListener(Traders::add);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            FieldsClient.init();
        }
    }
}
