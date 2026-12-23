package com.itmecasey.heirloomfields.neoforge.compat;

import com.itmecasey.heirloomfields.neoforge.BenchBlockEntity;
import com.itmecasey.heirloomfields.neoforge.BenchSideBlockEntity;
import com.itmecasey.heirloomfields.neoforge.CompostBlockEntity;
import com.itmecasey.heirloomfields.neoforge.CropBlockEntity;
import com.itmecasey.heirloomfields.neoforge.CropPlant;
import com.itmecasey.heirloomfields.neoforge.Settings;
import com.itmecasey.heirloomfields.neoforge.Soil;
import com.itmecasey.heirloomfields.neoforge.Traits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What an info overlay says about this mod's blocks, worked out on the server and shared by Show Me What This Is and Jade. */
public final class LookAt {
    /** One line: text, a bar when {@code fraction} is not below 0, or an item with its name. */
    public record Row(Component text, float fraction, int color, ItemStack item) {
        public static final StreamCodec<RegistryFriendlyByteBuf, List<Row>> LIST_CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC, Row::text, ByteBufCodecs.FLOAT, Row::fraction, ByteBufCodecs.INT, Row::color,
                ItemStack.OPTIONAL_STREAM_CODEC, Row::item, Row::new).apply(ByteBufCodecs.list());

        static Row text(Component text) {
            return new Row(text, -1, 0, ItemStack.EMPTY);
        }

        static Row bar(Component text, double fraction, int color) {
            return new Row(text, (float) Math.min(1.0, fraction), color, ItemStack.EMPTY);
        }

        static Row item(ItemStack stack) {
            return new Row(stack.getHoverName(), -1, 0, stack.copy());
        }
    }

    private LookAt() {
    }

    /** Whether there is anything to ask the server about. */
    public static boolean covers(BlockState state, BlockEntity entity) {
        return entity instanceof CropBlockEntity || entity instanceof BenchBlockEntity || entity instanceof BenchSideBlockEntity
                || entity instanceof CompostBlockEntity || Soil.isFarmland(state);
    }

    public static List<Row> block(Level level, BlockPos pos, BlockEntity entity) {
        List<Row> rows = new ArrayList<>();
        if (entity instanceof CropBlockEntity crop && level.getBlockState(pos).getBlock() instanceof CropPlant) {
            rows.add(fertility(level, Soil.under(level, pos)));
            if (!crop.traits().equals(Traits.PLAIN)) {
                crop.traits().lines().forEach(line -> rows.add(Row.text(line)));
            }
        } else if (Soil.isFarmland(level.getBlockState(pos))) {
            rows.add(fertility(level, pos));
        } else if (entity instanceof BenchBlockEntity bench) {
            bench(rows, bench);
        } else if (entity instanceof BenchSideBlockEntity half && half.foot() != null) {
            bench(rows, half.foot());
        } else if (entity instanceof CompostBlockEntity bin && bin.count() > 0) {
            rows.add(Row.bar(Component.translatable("gui.heirloomfields.composting"),
                    (double) bin.count() / Settings.compostItems.get(), 0x8BC34A));
        }
        return rows;
    }

    private static Row fertility(Level level, BlockPos pos) {
        return Row.text(Component.translatable("message.heirloomfields.fertility", Soil.fertility(level, pos)));
    }

    /** The parents, which an overlay cannot reach, and how far along they are; it lists the bred seeds by itself. */
    private static void bench(List<Row> rows, BenchBlockEntity bench) {
        for (int slot : new int[] {BenchBlockEntity.FIRST, BenchBlockEntity.SECOND}) {
            if (!bench.getItem(slot).isEmpty()) {
                rows.add(Row.item(bench.getItem(slot)));
            }
        }
        if (bench.fraction() > 0) {
            rows.add(Row.bar(Component.translatable("gui.heirloomfields.breeding"), bench.fraction(), 0xFFD54F));
        }
    }
}
