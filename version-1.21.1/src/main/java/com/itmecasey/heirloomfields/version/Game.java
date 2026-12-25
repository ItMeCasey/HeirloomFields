package com.itmecasey.heirloomfields.version;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** What differs between Minecraft versions. */
public final class Game {
    private Game() {
    }

    /** A seed pouch starts empty. */
    public static net.minecraft.world.item.Item.Properties pouchProperties(net.minecraft.world.item.Item.Properties properties) {
        return properties.component(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    }

    /** Whether chickens have their food written into them, not read from a tag. */
    public static final boolean CHICKENS_NEED_SEEDS = false;

    /** Whether the vanilla composter takes it. */
    @SuppressWarnings("deprecation") // NeoForge marks the map and never reaches it; Forge and Fabric need it
    public static boolean compostable(ItemStack stack) {
        // NeoForge's composter reads a data map, which only its own method sees
        if (VALUE != null) {
            try {
                return (float) VALUE.invokeExact(stack) > 0;
            } catch (Throwable e) {
                throw new IllegalStateException(e);
            }
        }
        return ComposterBlock.COMPOSTABLES.containsKey(stack.getItem());
    }

    private static final java.lang.invoke.MethodHandle VALUE = value();

    /**
     * NeoForge's addition to the composter, or null elsewhere. Only that one method is looked up: listing them all makes a
     * dedicated Forge server load client classes their signatures name, and crash.
     */
    private static java.lang.invoke.MethodHandle value() {
        try {
            return java.lang.invoke.MethodHandles.publicLookup().findStatic(ComposterBlock.class, "getValue",
                    java.lang.invoke.MethodType.methodType(float.class, ItemStack.class));
        } catch (NoSuchMethodException | IllegalAccessException e) {
            return null;
        }
    }

    public static BlockBehaviour.Properties sound(BlockBehaviour.Properties properties, String kind) {
        return switch (kind) {
            case "crop" -> properties.sound(SoundType.CROP);
            case "gravel" -> properties.sound(SoundType.GRAVEL);
            case "wood" -> properties.sound(SoundType.WOOD);
            case "rooted_dirt" -> properties.sound(SoundType.ROOTED_DIRT);
            case "stone" -> properties.sound(SoundType.STONE);
            case "glass" -> properties.sound(SoundType.GLASS);
            default -> throw new IllegalArgumentException(kind);
        };
    }

    /** Whether the block suffocates and blocks the view. */
    public static BlockBehaviour.Properties solid(BlockBehaviour.Properties properties, boolean solid) {
        return properties.isSuffocating((s, l, p) -> solid).isViewBlocking((s, l, p) -> solid);
    }

    public static void rotate(PoseStack pose, Axis axis, float degrees) {
        pose.mulPose(axis.rotationDegrees(degrees));
    }

    public static Stream<ItemStack> items(BundleContents contents) {
        return contents.itemCopyStream();
    }

    public static FluidState water() {
        return Fluids.WATER.getSource(false);
    }

    public static List<ItemStack> drops(BlockState state, ServerLevel level, BlockPos pos, BlockEntity entity) {
        return Block.getDrops(state, level, pos, entity);
    }
}
