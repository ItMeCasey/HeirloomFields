package com.itmecasey.heirloomfields.neoforge;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
// core-bypass: Barely Core has no villager trades
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/** The wandering trader sells the seeds that grow nowhere wild. */
final class Traders {
    private static final String[] SEEDS = {"black_pepper", "cotton", "ginger", "hops", "pineapple", "quinoa", "saffron", "tea", "turmeric", "vanilla"};

    private Traders() {
    }

    // core-bypass: see the import
    static void add(WandererTradesEvent event) {
        for (String seed : SEEDS) {
            event.getRareTrades().add((trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(
                    BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("heirloomfields", seed + "_seeds")), 3), 6, 1, 0.05F));
        }
    }
}
