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
    }
}
