package com.oculifelis.prismaticanomaly.datamap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Orbit of the Heart of a Thousand Facets necklace: shard count, radius, damage and hit interval. */
public record FacetsHeartData(int shardCount, float orbitRadius, float damage, int hitIntervalTicks) {
    public static final FacetsHeartData DEFAULT = new FacetsHeartData(6, 1.8F, 4.0F, 20);

    public static final Codec<FacetsHeartData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, 24).optionalFieldOf("shard_count", DEFAULT.shardCount()).forGetter(FacetsHeartData::shardCount),
            Codec.floatRange(0.5F, 8).optionalFieldOf("orbit_radius", DEFAULT.orbitRadius()).forGetter(FacetsHeartData::orbitRadius),
            Codec.floatRange(0, 100).optionalFieldOf("damage", DEFAULT.damage()).forGetter(FacetsHeartData::damage),
            Codec.intRange(1, 1200).optionalFieldOf("hit_interval_ticks", DEFAULT.hitIntervalTicks()).forGetter(FacetsHeartData::hitIntervalTicks)
    ).apply(instance, FacetsHeartData::new));
}
