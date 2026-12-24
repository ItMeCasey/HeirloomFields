package com.itmecasey.heirloomfields.version;

import com.itmecasey.heirloomfields.FieldsContent;
import com.itmecasey.heirloomfields.Traits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemLore;

/** What this mod keeps on an item. Components here. */
public final class ItemData {
    private ItemData() {
    }

    public static Traits traits(ItemStack stack) {
        return stack.getOrDefault(FieldsContent.TRAITS.get(), Traits.PLAIN);
    }

    public static void traits(ItemStack stack, Traits traits) {
        stack.set(FieldsContent.TRAITS.get(), traits);
    }

    public static int grade(ItemStack stack) {
        return stack.getOrDefault(FieldsContent.GRADE.get(), 1);
    }

    public static void grade(ItemStack stack, int grade) {
        stack.set(FieldsContent.GRADE.get(), grade);
    }

    public static int uses(ItemStack stack) {
        return stack.getOrDefault(FieldsContent.USES.get(), 0);
    }

    public static void uses(ItemStack stack, int uses) {
        stack.set(FieldsContent.USES.get(), uses);
    }

    public static void lore(ItemStack stack, List<Component> lines) {
        stack.set(DataComponents.LORE, new ItemLore(lines));
    }

    /** The seeds in a pouch, as copies. */
    public static List<ItemStack> pouch(ItemStack stack) {
        return new ArrayList<>(Game.items(stack.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY)).toList());
    }

    public static void pouch(ItemStack stack, List<ItemStack> seeds) {
        stack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(new ArrayList<>(seeds)));
    }
}
