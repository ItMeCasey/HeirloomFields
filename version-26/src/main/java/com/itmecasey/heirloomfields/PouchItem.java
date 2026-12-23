package com.itmecasey.heirloomfields;

import com.itmecasey.heirloomfields.version.Game;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.context.UseOnContext;

/** A bundle that only takes seeds, keeps their traits, and plants a patch from what it holds. */
public final class PouchItem extends BundleItem {
    public PouchItem(Properties properties) {
        super(properties.component(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY));
    }

    private static boolean fits(ItemStack stack) {
        return stack.isEmpty() || stack.getItem() instanceof SeedItem;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack self, Slot slot, ClickAction action, Player player) {
        return fits(slot.getItem()) && super.overrideStackedOnOther(self, slot, action, player);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction action, Player player,
            SlotAccess carried) {
        return fits(other) && super.overrideOtherStackedOnMe(self, other, slot, action, player, carried);
    }

    /** Plants around {@code center} from the pouch's seeds; returns how many went in. */
    public static int plant(net.minecraft.world.level.Level level, BlockPos center, ItemStack pouch) {
        BundleContents contents = pouch.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
        List<ItemStack> seeds = new ArrayList<>(Game.items(contents).toList());
        int radius = Settings.pouchRadius.get();
        int planted = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            seeds.removeIf(ItemStack::isEmpty);
            if (seeds.isEmpty()) {
                break;
            }
            ItemStack stack = seeds.get(0);
            if (stack.getItem() instanceof SeedItem seed && Planting.plant(level, pos.immutable(), seed.species, Traits.of(stack))) {
                stack.shrink(1);
                planted++;
            }
        }
        if (planted > 0 && !level.isClientSide()) {
            seeds.removeIf(ItemStack::isEmpty);
            pouch.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(seeds.stream().map(ItemStackTemplate::fromNonEmptyStack).toList()));
        }
        return planted;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = SeedItem.target(context);
        return pos != null && plant(context.getLevel(), pos, context.getItemInHand()) > 0 ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
