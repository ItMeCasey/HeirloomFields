package com.itmecasey.heirloomfields.neoforge.compat.smwti;

import com.itmecasey.heirloomfields.neoforge.BenchBlockEntity;
import com.itmecasey.heirloomfields.neoforge.BenchSideBlockEntity;
import com.itmecasey.heirloomfields.neoforge.CompostBlockEntity;
import com.itmecasey.heirloomfields.neoforge.CropBlockEntity;
import com.itmecasey.heirloomfields.neoforge.CropPlant;
import com.itmecasey.heirloomfields.neoforge.Settings;
import com.itmecasey.heirloomfields.neoforge.Soil;
import com.itmecasey.heirloomfields.neoforge.Traits;
import com.itmecasey.smwti.api.CommonRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.Position;
import com.itmecasey.smwti.api.SmwtiPlugin;
import com.itmecasey.smwti.api.Tooltip;
import net.minecraft.network.chat.Component;

/** Show Me What This Is finds this by its annotation, so nothing here loads without it. It lists by itself what pipes can reach. */
@SmwtiPlugin
public class FieldsSmwtiPlugin implements ISmwtiPlugin {
    @Override
    public void register(CommonRegistration registration) {
        registration.serverBlock((tooltip, level, pos, entity, detailed) -> {
            if (entity instanceof CropBlockEntity crop && level.getBlockState(pos).getBlock() instanceof CropPlant) {
                tooltip.add(Component.translatable("message.heirloomfields.fertility", Soil.fertility(level, Soil.under(level, pos))));
                if (!crop.traits().equals(Traits.PLAIN)) {
                    crop.traits().lines().forEach(tooltip::add);
                }
            } else if (Soil.isFarmland(level.getBlockState(pos))) {
                tooltip.add(Component.translatable("message.heirloomfields.fertility", Soil.fertility(level, pos)));
            } else if (entity instanceof BenchBlockEntity bench) {
                bench(tooltip, bench);
            } else if (entity instanceof BenchSideBlockEntity half && half.foot() != null) {
                bench(tooltip, half.foot());
            } else if (entity instanceof CompostBlockEntity bin && bin.count() > 0) {
                tooltip.bar(Component.translatable("gui.heirloomfields.composting"),
                        Math.min(1.0, (double) bin.count() / Settings.compostItems.get()), 0x8BC34A);
            }
        });
    }

    /** The parents, which the overlay cannot reach, and how far along they are; it lists the bred seeds by itself. */
    private static void bench(Tooltip tooltip, BenchBlockEntity bench) {
        for (int slot : new int[] {BenchBlockEntity.FIRST, BenchBlockEntity.SECOND}) {
            if (!bench.getItem(slot).isEmpty()) {
                tooltip.stack(Position.BODY, bench.getItem(slot).copy());
            }
        }
        if (bench.fraction() > 0) {
            tooltip.bar(Component.translatable("gui.heirloomfields.breeding"), bench.fraction(), 0xFFD54F);
        }
    }
}
