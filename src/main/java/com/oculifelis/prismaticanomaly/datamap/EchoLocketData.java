package com.oculifelis.prismaticanomaly.datamap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record EchoLocketData(int durationTicks, int cooldownTicks, float damageShare) {
    public static final EchoLocketData DEFAULT = new EchoLocketData(120, 600, 0.4F);

    public static final Codec<EchoLocketData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, 1200).optionalFieldOf("duration_ticks", DEFAULT.durationTicks()).forGetter(EchoLocketData::durationTicks),
            Codec.intRange(1, 72000).optionalFieldOf("cooldown_ticks", DEFAULT.cooldownTicks()).forGetter(EchoLocketData::cooldownTicks),
            Codec.floatRange(0, 2).optionalFieldOf("damage_share", DEFAULT.damageShare()).forGetter(EchoLocketData::damageShare)
    ).apply(instance, EchoLocketData::new));
}
