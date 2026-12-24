package com.itmecasey.heirloomfields.forge;

import com.itmecasey.heirloomfields.FieldsMod;
import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.client.FieldsClient;
import net.minecraftforge.api.distmarker.Dist;
// core-bypass: Barely Core has no villager trades or loot table hook on this version
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entry point. Everything goes through Barely Core in the shared code. */
@Mod(ModInfo.ID)
public final class ForgeHeirloomFields {
    public ForgeHeirloomFields() {
        FieldsMod.init();
        // core-bypass: see the import
        MinecraftForge.EVENT_BUS.addListener(Traders::add);
        // core-bypass: see the import
        MinecraftForge.EVENT_BUS.addListener(WildSeeds::add);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            FieldsClient.init();
        }
    }
}
