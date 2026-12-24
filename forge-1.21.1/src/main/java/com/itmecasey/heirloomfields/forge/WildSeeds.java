package com.itmecasey.heirloomfields.forge;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
// core-bypass: Barely Core cannot add to a loot table on this version
import net.minecraftforge.event.LootTableLoadEvent;

/**
 * Wild seeds from grass and village houses. The odds, biomes and seeds are in the loot tables gameplay/grass_break and
 * gameplay/village_seeds, so data packs and KubeJS change them there.
 */
final class WildSeeds {
    private WildSeeds() {
    }

    // core-bypass: see the import
    static void add(LootTableLoadEvent event) {
        LootPool.Builder pool = pool(event.getName());
        if (pool != null) {
            event.getTable().addPool(pool.build());
        }
    }

    /** A pool that rolls our table into the given one, or null for a table we leave alone. */
    private static LootPool.Builder pool(ResourceLocation id) {
        String own = !id.getNamespace().equals("minecraft") ? null
                : id.getPath().equals("blocks/short_grass") || id.getPath().equals("blocks/tall_grass") ? "gameplay/grass_break"
                : id.getPath().matches("chests/village/village_(plains|taiga|savanna|snowy|desert)_house") ? "gameplay/village_seeds"
                : null;
        return own == null ? null : LootPool.lootPool().add(NestedLootTable.lootTableReference(
                ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("heirloomfields", own))));
    }
}
