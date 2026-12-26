package com.itmecasey.heirloomfields;

import com.itmecasey.heirloomfields.version.ItemData;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** A seed's four traits, 1 to 5 stars each. Harvests carry the flavor stars as their grade. */
public record Traits(int yield, int speed, int flavor, int hardiness) {
    public Traits {
        yield = Math.clamp(yield, 1, 5);
        speed = Math.clamp(speed, 1, 5);
        flavor = Math.clamp(flavor, 1, 5);
        hardiness = Math.clamp(hardiness, 1, 5);
    }

    public static final Traits PLAIN = new Traits(1, 1, 1, 1);
    public static final Codec<Traits> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 5).fieldOf("yield").forGetter(Traits::yield),
            Codec.intRange(1, 5).fieldOf("speed").forGetter(Traits::speed),
            Codec.intRange(1, 5).fieldOf("flavor").forGetter(Traits::flavor),
            Codec.intRange(1, 5).fieldOf("hardiness").forGetter(Traits::hardiness)).apply(i, Traits::new));
    public static final StreamCodec<ByteBuf, Traits> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Traits::yield, ByteBufCodecs.VAR_INT, Traits::speed, ByteBufCodecs.VAR_INT, Traits::flavor,
            ByteBufCodecs.VAR_INT, Traits::hardiness, Traits::new);

    /** A seed of two parents: each trait from one of them, sometimes a star better or worse. */
    public Traits cross(Traits other, RandomSource random) {
        return new Traits(inherit(yield, other.yield, random), inherit(speed, other.speed, random),
                inherit(flavor, other.flavor, random), inherit(hardiness, other.hardiness, random));
    }

    private static int inherit(int a, int b, RandomSource random) {
        int stars = random.nextBoolean() ? a : b;
        double roll = random.nextDouble();
        double up = Settings.starUpChance.get();
        if (roll < up) {
            stars++;
        } else if (roll < up + Settings.starDownChance.get()) {
            stars--;
        }
        return Math.clamp(stars, 1, 5);
    }

    private static Component line(String name, int stars) {
        return Component.translatable("trait.heirloomfields." + name, "\u2605".repeat(stars) + "\u2606".repeat(5 - stars))
                .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY));
    }

    public List<Component> lines() {
        return List.of(line("yield", yield), line("speed", speed), line("flavor", flavor), line("hardiness", hardiness));
    }

    public static Traits of(ItemStack stack) {
        return ItemData.traits(stack);
    }

    /** Marks a seed with these traits. A one star seed stays plain, so wild ones stack. */
    public ItemStack seed(ItemStack stack) {
        if (!equals(PLAIN)) {
            ItemData.traits(stack, this);
            ItemData.lore(stack, lines());
        }
        return stack;
    }

    public static int gradeOf(ItemStack stack) {
        return ItemData.grade(stack);
    }

    /** Marks an ingredient with its grade, which cooking counts. */
    public static ItemStack graded(ItemStack stack, int grade) {
        if (grade > 1) {
            ItemData.grade(stack, Math.min(5, grade));
            ItemData.lore(stack, List.of(line("grade", Math.min(5, grade))));
        }
        return stack;
    }
}
