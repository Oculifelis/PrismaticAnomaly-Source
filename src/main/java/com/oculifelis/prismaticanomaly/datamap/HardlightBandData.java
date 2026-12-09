package com.oculifelis.prismaticanomaly.datamap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Hardlight Band settings: the skin it raises when the wearer is hit, how long that skin lasts, and the ring's cooldown. */
public record HardlightBandData(int amplifier, int durationTicks, int cooldownTicks) {
    public static final HardlightBandData DEFAULT = new HardlightBandData(0, 100, 400);

    public static final Codec<HardlightBandData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 4).optionalFieldOf("amplifier", DEFAULT.amplifier()).forGetter(HardlightBandData::amplifier),
            Codec.intRange(1, 72000).optionalFieldOf("duration_ticks", DEFAULT.durationTicks()).forGetter(HardlightBandData::durationTicks),
            Codec.intRange(0, 72000).optionalFieldOf("cooldown_ticks", DEFAULT.cooldownTicks()).forGetter(HardlightBandData::cooldownTicks)
    ).apply(instance, HardlightBandData::new));
}
