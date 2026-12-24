package com.itmecasey.heirloomfields.fabric;

// core-bypass: Barely Core has no villager trades
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** The wandering trader sells the seeds that grow nowhere wild. */
final class FabricTraders {
    private static final String[] SEEDS = {"black_pepper", "cotton", "ginger", "hops", "pineapple", "quinoa", "saffron", "tea", "turmeric", "vanilla"};

    private FabricTraders() {
    }

    // core-bypass: Barely Core has no villager trades
    static void register() {
        TradeOfferHelper.registerWanderingTraderOffers(2, offers -> {
            for (String seed : SEEDS) {
                offers.add((trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(
                        BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("heirloomfields", seed + "_seeds")), 3), 6, 1, 0.05F));
            }
        });
    }
}
