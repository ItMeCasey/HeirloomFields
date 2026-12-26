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

    private static final int MAX_PAGES = 8192;
    private static final int MAX_INPUTS = 4;
    private static final int MAX_ALTERNATIVES = 4096;
    private static final int MAX_OUTPUTS = 16;

    public static final PayloadCodec<PagesPayload> CODEC = PayloadCodec.of(
            (buf, payload) -> buf.writeCollection(payload.pages(), PagesPayload::write),
            buf -> new PagesPayload(readList(buf, MAX_PAGES, PagesPayload::read)));

    private static void write(FriendlyByteBuf buf, Pages.Page page) {
        buf.writeVarInt(page.category().ordinal());
        buf.writeResourceLocation(page.id());
        buf.writeCollection(page.inputs(), (b, stacks) -> b.writeCollection(stacks, (c, stack) -> c.writeItem(stack)));
        buf.writeCollection(page.outputs(), (b, stack) -> b.writeItem(stack));
    }

    private static Pages.Page read(FriendlyByteBuf buf) {
        int ordinal = buf.readVarInt();
        Pages.Category[] values = Pages.Category.values();
        if (ordinal < 0 || ordinal >= values.length) {
            throw new IllegalArgumentException("Unknown category ordinal: " + ordinal);
        }
        Pages.Category category = values[ordinal];
        ResourceLocation id = buf.readResourceLocation();
        List<List<ItemStack>> inputs = readList(buf, MAX_INPUTS,
                b -> readList(b, MAX_ALTERNATIVES, FriendlyByteBuf::readItem));
        return new Pages.Page(category, id, inputs, readList(buf, MAX_OUTPUTS, FriendlyByteBuf::readItem));
    }

    private static <T> List<T> readList(FriendlyByteBuf buf, int max, FriendlyByteBuf.Reader<T> reader) {
        int count = buf.readVarInt();
        if (count < 0 || count > max) {
            throw new IllegalArgumentException("List size out of bounds: " + count + " (max " + max + ")");
        }
        List<T> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            out.add(reader.apply(buf));
        }
        return out;
    }

    @Override
    public PayloadType<PagesPayload> type() {
        return TYPE;
    }
}
