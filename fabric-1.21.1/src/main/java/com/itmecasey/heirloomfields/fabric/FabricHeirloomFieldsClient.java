package com.itmecasey.heirloomfields.fabric;

import com.itmecasey.heirloomfields.client.FieldsClient;
import net.fabricmc.api.ClientModInitializer;

/** Fabric entry point for the client, which runs after the main one. */
public final class FabricHeirloomFieldsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SeeThrough.register();
        FieldsClient.init();
    }
}
