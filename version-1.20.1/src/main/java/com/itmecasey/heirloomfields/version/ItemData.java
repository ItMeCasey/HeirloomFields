package com.itmecasey.heirloomfields.version;

import com.itmecasey.heirloomfields.Traits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** What this mod keeps on an item. Item tags here. */
public final class ItemData {
    private static final String TRAITS = "heirloomfields:traits";
    private static final String GRADE = "heirloomfields:grade";
    private static final String USES = "heirloomfields:uses";
    /** The name the game's own bundles use, so it reads like one. */
    private static final String POUCH = "Items";

    private ItemData() {
    }

    public static Traits traits(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(TRAITS) ? Traits.PLAIN
                : Traits.CODEC.parse(NbtOps.INSTANCE, tag.get(TRAITS)).result().orElse(Traits.PLAIN);
    }

    public static void traits(ItemStack stack, Traits traits) {
        Traits.CODEC.encodeStart(NbtOps.INSTANCE, traits).result().ifPresent(made -> stack.getOrCreateTag().put(TRAITS, made));
    }

    public static int grade(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(GRADE) ? 1 : tag.getInt(GRADE);
    }

    public static void grade(ItemStack stack, int grade) {
        stack.getOrCreateTag().putInt(GRADE, grade);
    }

    public static int uses(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(USES);
    }

    public static void uses(ItemStack stack, int uses) {
        stack.getOrCreateTag().putInt(USES, uses);
    }

    public static void lore(ItemStack stack, List<Component> lines) {
        ListTag lore = new ListTag();
        lines.forEach(line -> lore.add(StringTag.valueOf(Component.Serializer.toJson(line))));
        stack.getOrCreateTagElement("display").put("Lore", lore);
    }

    /** The seeds in a pouch, as copies. */
    public static List<ItemStack> pouch(ItemStack stack) {
        List<ItemStack> out = new ArrayList<>();
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.getList(POUCH, Tag.TAG_COMPOUND).forEach(one -> out.add(ItemStack.of((CompoundTag) one)));
        }
        return out;
    }

    public static void pouch(ItemStack stack, List<ItemStack> seeds) {
        ListTag list = new ListTag();
        seeds.forEach(seed -> list.add(seed.save(new CompoundTag())));
        stack.getOrCreateTag().put(POUCH, list);
    }
}
