package com.itmecasey.heirloomfields;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.phys.Vec3;

/** Whether the loot drops in a biome of a tag, which this version's location check cannot ask. */
public record BiomeTagCondition(TagKey<Biome> tag) implements LootItemCondition {
    private static Supplier<LootItemConditionType> type;

    static void register() {
        type = BarelyCoreRegistrations.register(ModInfo.ID, Registries.LOOT_CONDITION_TYPE, "biome_tag",
                name -> new LootItemConditionType(new Serializer<BiomeTagCondition>() {
                    @Override
                    public void serialize(JsonObject json, BiomeTagCondition value, JsonSerializationContext context) {
                        json.addProperty("tag", value.tag.location().toString());
                    }

                    @Override
                    public BiomeTagCondition deserialize(JsonObject json, JsonDeserializationContext context) {
                        return new BiomeTagCondition(TagKey.create(Registries.BIOME, com.itmecasey.heirloomfields.version.Ids.of(GsonHelper.getAsString(json, "tag"))));
                    }
                }));
    }

    @Override
    public LootItemConditionType getType() {
        return type.get();
    }

    @Override
    public boolean test(LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        return origin != null && context.getLevel().getBiome(BlockPos.containing(origin)).is(tag);
    }
}
