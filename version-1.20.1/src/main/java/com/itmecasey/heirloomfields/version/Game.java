package com.itmecasey.heirloomfields.version;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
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

    /** A seed pouch starts empty; on this version what is in it lives in the item's tag. */
    public static net.minecraft.world.item.Item.Properties pouchProperties(net.minecraft.world.item.Item.Properties properties) {
        return properties;
    }

    /** Whether chickens have their food written into them, not read from a tag. */
    public static final boolean CHICKENS_NEED_SEEDS = true;

    /** Whether the vanilla composter takes it. */
    public static boolean compostable(ItemStack stack) {
        return ComposterBlock.COMPOSTABLES.containsKey(stack.getItem());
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

    public static FluidState water() {
        return Fluids.WATER.getSource(false);
    }

    public static List<ItemStack> drops(BlockState state, ServerLevel level, BlockPos pos, BlockEntity entity) {
        return Block.getDrops(state, level, pos, entity);
    }
}
