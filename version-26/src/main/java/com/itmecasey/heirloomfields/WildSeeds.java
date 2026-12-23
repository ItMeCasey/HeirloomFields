package com.itmecasey.heirloomfields;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Wild seeds from broken grass where the loader has no data file that adds drops to another loot table (Fabric and Forge).
 * NeoForge does the same with data/heirloomfields/loot_modifiers. The odds and biomes are in the loot table
 * gameplay/grass_break, so data packs and KubeJS change them there.
 */
public final class WildSeeds {
    private static final ResourceKey<LootTable> TABLE = ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath(ModInfo.ID, "gameplay/grass_break"));

    private WildSeeds() {
    }

    public static void register() {
        BarelyCoreEvents.blockBreakLate((level, player, pos, state) -> {
            if (level instanceof ServerLevel server && !player.isCreative()
                    && (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS))) {
                LootParams params = new LootParams.Builder(server)
                        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                        .withParameter(LootContextParams.TOOL, player.getMainHandItem())
                        .withParameter(LootContextParams.BLOCK_STATE, state)
                        .create(LootContextParamSets.BLOCK);
                server.getServer().reloadableRegistries().getLootTable(TABLE).getRandomItems(params)
                        .forEach(stack -> Block.popResource(server, pos, stack));
            }
            return false;
        });
    }
}
