package com.itmecasey.heirloomfields.fabric;

import com.itmecasey.heirloomfields.FieldsMod;
import com.itmecasey.heirloomfields.InventoryBlockEntity;
import net.fabricmc.api.ModInitializer;

/** Fabric entry point for both sides. Everything goes through Barely Core in the shared code. */
public final class FabricHeirloomFields implements ModInitializer {
    @Override
    public void onInitialize() {
        InventoryBlockEntity.transactions = true;
        FieldsMod.init();
        WildSeeds.register();
        FabricTraders.register();
    }
}
