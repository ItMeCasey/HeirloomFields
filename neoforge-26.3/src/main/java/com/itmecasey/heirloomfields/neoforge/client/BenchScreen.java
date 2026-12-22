package com.itmecasey.heirloomfields.neoforge.client;

import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.ProgressArrow;
import com.itmecasey.heirloomfields.neoforge.BenchMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class BenchScreen extends CoreContainerScreen<BenchMenu> {
    private ProgressArrow arrow;

    public BenchScreen(BenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    protected void initWidgets() {
        arrow = addRenderableWidget(new ProgressArrow(panelLeft() + 94, panelTop() + BenchMenu.SLOT_Y, 24, 16, 0));
    }

    @Override
    protected void updateWidgets() {
        arrow.update(menu.progress(), 1000);
    }
}
