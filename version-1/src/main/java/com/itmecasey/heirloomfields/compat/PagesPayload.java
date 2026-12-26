package com.itmecasey.heirloomfields.compat;

import com.itmecasey.heirloomfields.ModInfo;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
// core-bypass: the payload type is vanilla's interface; BarelyCorePayloads registers and sends it
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Every recipe viewer card, sent when a player joins and after data packs reload. */
// core-bypass: the payload type is vanilla's interface; BarelyCorePayloads registers and sends it
public record PagesPayload(List<Pages.Page> pages) implements CustomPacketPayload {
    public static final Type<PagesPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "pages"));

    private static Pages.Category category(int ordinal) {
        Pages.Category[] values = Pages.Category.values();
        if (ordinal < 0 || ordinal >= values.length) {
            throw new IllegalArgumentException("Unknown category ordinal: " + ordinal);
        }
        return values[ordinal];
    }

    private static final StreamCodec<RegistryFriendlyByteBuf, Pages.Page> PAGE = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(PagesPayload::category, Pages.Category::ordinal), Pages.Page::category,
            ResourceLocation.STREAM_CODEC, Pages.Page::id,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(4096)).apply(ByteBufCodecs.list(4)), Pages.Page::inputs,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(16)), Pages.Page::outputs,
            Pages.Page::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, PagesPayload> CODEC =
            PAGE.apply(ByteBufCodecs.list(8192)).map(PagesPayload::new, PagesPayload::pages);

    @Override
    public Type<PagesPayload> type() {
        return TYPE;
    }
}
