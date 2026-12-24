package com.itmecasey.heirloomfields.compat;

import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.heirloomfields.ModInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Every recipe viewer card, sent when a player joins and after data packs reload. */
public record PagesPayload(List<Pages.Page> pages) implements BarelyCorePayload {
    public static final PayloadType<PagesPayload> TYPE = new PayloadType<>(com.itmecasey.heirloomfields.version.Ids.of(ModInfo.ID, "pages"));

    public static final PayloadCodec<PagesPayload> CODEC = PayloadCodec.of(
            (buf, payload) -> buf.writeCollection(payload.pages(), PagesPayload::write),
            buf -> new PagesPayload(buf.readCollection(ArrayList::new, PagesPayload::read)));

    private static void write(FriendlyByteBuf buf, Pages.Page page) {
        buf.writeVarInt(page.category().ordinal());
        buf.writeResourceLocation(page.id());
        buf.writeCollection(page.inputs(), (b, stacks) -> b.writeCollection(stacks, (c, stack) -> c.writeItem(stack)));
        buf.writeCollection(page.outputs(), (b, stack) -> b.writeItem(stack));
    }

    private static Pages.Page read(FriendlyByteBuf buf) {
        Pages.Category category = Pages.Category.values()[buf.readVarInt()];
        ResourceLocation id = buf.readResourceLocation();
        List<List<ItemStack>> inputs = buf.readCollection(ArrayList::new,
                b -> b.readCollection(ArrayList::new, FriendlyByteBuf::readItem));
        return new Pages.Page(category, id, inputs, buf.readCollection(ArrayList::new, FriendlyByteBuf::readItem));
    }

    @Override
    public PayloadType<PagesPayload> type() {
        return TYPE;
    }
}
