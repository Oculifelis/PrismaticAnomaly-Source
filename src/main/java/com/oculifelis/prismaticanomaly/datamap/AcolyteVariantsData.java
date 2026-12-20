package com.oculifelis.prismaticanomaly.datamap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Spawn weights of the looks an acolyte can take, by look id (see {@code PrismweaverAcolyteEntity.Variant}). A look
 * left out, or given weight 0, never spawns; spawn eggs and summons roll the same weights.
 */
public record AcolyteVariantsData(Map<String, Integer> weights) {
    public static final AcolyteVariantsData DEFAULT;

    static {
        Map<String, Integer> w = new LinkedHashMap<>();
        w.put("spectrum", 40);
        w.put("gemhead", 35);
        w.put("hollow", 25);
        DEFAULT = new AcolyteVariantsData(w);
    }

    public static final Codec<AcolyteVariantsData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.intRange(0, 10000)).fieldOf("weights").forGetter(AcolyteVariantsData::weights)
    ).apply(instance, AcolyteVariantsData::new));
}
