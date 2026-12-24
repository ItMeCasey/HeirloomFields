package com.itmecasey.heirloomfields.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomfields.FieldsContent;
import com.itmecasey.heirloomfields.ModInfo;

/** The client half on every loader. */
public final class FieldsClient {
    private FieldsClient() {
    }

    public static void init() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.screen(() -> FieldsContent.BENCH_MENU.type(), BenchScreen::new);
        BarelyCoreClient.blockEntityRenderer(() -> FieldsContent.BENCH.get(), HeldItemsRenderer::new);
        BarelyCoreClient.blockEntityRenderer(() -> FieldsContent.STATION.get(), HeldItemsRenderer::new);
        BarelyCoreClient.blockEntityRenderer(() -> FieldsContent.COMPOST.get(), HeldItemsRenderer::new);
        BarelyCoreClient.blockEntityRenderer(() -> FieldsContent.SEED_CASE.get(), HeldItemsRenderer::new);
        // the dev check of the Jade tooltips, only in builds made with -PdevTools
        if (System.getenv("HEIRLOOM_JADE") != null) {
            try {
                Class.forName("com.itmecasey.heirloomfields.dev.JadeTour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOM_JADE is set but the check is not in this build", e);
            }
        }
    }
}
