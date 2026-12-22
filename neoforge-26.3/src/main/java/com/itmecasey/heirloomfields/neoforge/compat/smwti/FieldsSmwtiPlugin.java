package com.itmecasey.heirloomfields.neoforge.compat.smwti;

import com.itmecasey.heirloomfields.neoforge.CompostBlockEntity;
import com.itmecasey.heirloomfields.neoforge.CropBlockEntity;
import com.itmecasey.heirloomfields.neoforge.CropPlant;
import com.itmecasey.heirloomfields.neoforge.Settings;
import com.itmecasey.heirloomfields.neoforge.Soil;
import com.itmecasey.heirloomfields.neoforge.StationBlockEntity;
import com.itmecasey.heirloomfields.neoforge.Traits;
import com.itmecasey.smwti.api.CommonRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;
import net.minecraft.network.chat.Component;

/** Show Me What This Is finds this by its annotation, so nothing here loads without it. */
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
            } else if (entity instanceof StationBlockEntity station && !station.input().isEmpty()) {
                tooltip.item(station.input(), station.input().getHoverName());
            } else if (entity instanceof CompostBlockEntity bin) {
                tooltip.bar(Component.translatable("gui.heirloomfields.composting"),
                        Math.min(1.0, (double) bin.count() / Settings.compostItems.get()), 0x8BC34A);
            }
        });
    }
}
