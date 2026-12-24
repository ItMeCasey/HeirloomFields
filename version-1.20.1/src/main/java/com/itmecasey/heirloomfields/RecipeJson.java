package com.itmecasey.heirloomfields;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

/** A result as the recipe files write it. */
final class RecipeJson {
    private RecipeJson() {
    }

    static ItemStackTemplate result(JsonObject json) {
        ResourceLocation id = com.itmecasey.heirloomfields.version.Ids.of(GsonHelper.getAsString(json, json.has("id") ? "id" : "item"));
        return new ItemStackTemplate(new ItemStack(BuiltInRegistries.ITEM.getOptional(id)
                .orElseThrow(() -> new IllegalArgumentException("unknown item " + id)), GsonHelper.getAsInt(json, "count", 1)));
    }
}
