package com.itmecasey.heirloomfields.neoforge;

import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import com.itmecasey.heirloomfields.ModInfo;
import com.mojang.serialization.Codec;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Block entities, item components, recipe types and the bench's menu. */
public final class FieldsContent {
    public static Supplier<DataComponentType<Traits>> TRAITS;
    public static Supplier<DataComponentType<Integer>> GRADE;
    public static Supplier<DataComponentType<Integer>> USES;
    public static Supplier<BlockEntityType<CropBlockEntity>> CROP;
    public static Supplier<BlockEntityType<SoilBlockEntity>> SOIL;
    public static Supplier<BlockEntityType<StationBlockEntity>> STATION;
    public static Supplier<BlockEntityType<CompostBlockEntity>> COMPOST;
    public static Supplier<BlockEntityType<SeedCaseBlockEntity>> SEED_CASE;
    public static Supplier<BlockEntityType<BenchBlockEntity>> BENCH;
    public static Supplier<BlockEntityType<BenchSideBlockEntity>> BENCH_SIDE;
    public static BarelyCoreMenu<BenchMenu, BlockPos> BENCH_MENU;
    public static final ProcessingRecipe.Kind MILLING = new ProcessingRecipe.Kind("milling", "hand_mill");
    public static final ProcessingRecipe.Kind THRESHING = new ProcessingRecipe.Kind("threshing", "threshing_block");
    public static final ProcessingRecipe.Kind GRINDING = new ProcessingRecipe.Kind("grinding", "mortar");
    public static final ProcessingRecipe.Kind[] KINDS = {MILLING, THRESHING, GRINDING};
    public static RecipeType<BreedingRecipe> BREEDING;

    private FieldsContent() {
    }

    static void register() {
        TRAITS = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "traits",
                name -> DataComponentType.<Traits>builder().persistent(Traits.CODEC).networkSynchronized(Traits.STREAM_CODEC).build());
        GRADE = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "grade",
                name -> DataComponentType.<Integer>builder().persistent(Codec.intRange(1, 5)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        USES = BarelyCoreRegistrations.register(ModInfo.ID, Registries.DATA_COMPONENT_TYPE, "uses",
                name -> DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 100000)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        CROP = entity("crop", CropBlockEntity::new, b -> b instanceof CropPlant);
        SOIL = entity("soil", SoilBlockEntity::new, b -> b instanceof SoilBlock);
        STATION = entity("station", StationBlockEntity::new, b -> b instanceof StationBlock);
        COMPOST = entity("compost", CompostBlockEntity::new, b -> b instanceof CompostBlock);
        SEED_CASE = entity("seed_case", SeedCaseBlockEntity::new, b -> b instanceof SeedCaseBlock);
        BENCH = entity("bench", BenchBlockEntity::new, b -> b instanceof BenchBlock);
        BENCH_SIDE = entity("bench_side", BenchSideBlockEntity::new, b -> b instanceof BenchBlock);
        // what pipes of other mods see; a lookup without a side gets nothing, since it would skip the face rules
        BarelyCoreStorages.exposeItems(BENCH, (bench, side) -> side == null ? null : bench);
        BarelyCoreStorages.exposeItems(BENCH_SIDE, (half, side) -> side == null ? null : half.foot());
        BarelyCoreStorages.exposeItems(STATION, (station, side) -> side == null ? null : station);
        BarelyCoreStorages.exposeItems(COMPOST, (bin, side) -> side == null ? null : bin);
        BarelyCoreStorages.exposeItems(SEED_CASE, (box, side) -> side == null ? null : box);
        for (ProcessingRecipe.Kind kind : KINDS) {
            BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_TYPE, kind.id, name -> kind.type);
            BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_SERIALIZER, kind.id, name -> kind.serializer);
        }
        BREEDING = new RecipeType<BreedingRecipe>() {
            @Override
            public String toString() {
                return ModInfo.ID + ":breeding";
            }
        };
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_TYPE, "breeding", name -> BREEDING);
        BarelyCoreRegistrations.<RecipeSerializer<?>, RecipeSerializer<?>>register(ModInfo.ID, Registries.RECIPE_SERIALIZER, "breeding",
                name -> BreedingRecipe.SERIALIZER);
        BENCH_MENU = BarelyCoreMenu.register(ModInfo.ID, "breeding_bench", BlockPos.STREAM_CODEC,
                (id, inventory, pos) -> new BenchMenu(id, inventory));
    }

    private static <T extends BlockEntity> Supplier<BlockEntityType<T>> entity(String id, BiFunction<BlockPos, BlockState, T> factory,
            Predicate<Block> blocks) {
        return BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK_ENTITY_TYPE, id,
                name -> BarelyCoreRegistrations.blockEntityType(factory,
                        Content.BLOCKS.stream().map(Supplier::get).filter(blocks).toArray(Block[]::new)));
    }
}
