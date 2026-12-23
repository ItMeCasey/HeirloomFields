package com.itmecasey.heirloomfields.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomfields.ModInfo;
import com.itmecasey.heirloomfields.neoforge.client.BenchScreen;
import com.itmecasey.heirloomfields.neoforge.client.HeldItemsRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {
    public NeoForgeClientEntry() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.screen(() -> FieldsContent.BENCH_MENU.type(), BenchScreen::new);
        BarelyCoreClient.blockEntityRenderer(() -> FieldsContent.BENCH.get(), HeldItemsRenderer::new);
        BarelyCoreClient.blockEntityRenderer(() -> FieldsContent.STATION.get(), HeldItemsRenderer::new);
        BarelyCoreClient.blockEntityRenderer(() -> FieldsContent.COMPOST.get(), HeldItemsRenderer::new);
        BarelyCoreClient.blockEntityRenderer(() -> FieldsContent.SEED_CASE.get(), HeldItemsRenderer::new);
        // the dev check of the Jade tooltips, only in builds made with -PdevTools
        if (System.getenv("HEIRLOOM_JADE") != null) {
            try {
                Class.forName("com.itmecasey.heirloomfields.neoforge.dev.JadeTour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOM_JADE is set but the check is not in this build", e);
            }
        }
    }
}
