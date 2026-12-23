package com.itmecasey.heirloomfields.version;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;

/** Farmland, whose constructor differs between Minecraft versions. */
public class FarmlandBase extends FarmlandBlock {
    protected FarmlandBase(Block base, Properties properties) {
        super(base, properties);
    }
}
