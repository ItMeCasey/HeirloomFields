package com.itmecasey.heirloomfields.version;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;

/** Farmland, whose constructor differs between Minecraft versions. */
public class FarmlandBase extends FarmBlock {
    protected FarmlandBase(Block base, Properties properties) {
        super(properties);
    }
}
