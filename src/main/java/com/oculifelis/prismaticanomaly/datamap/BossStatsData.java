package com.oculifelis.prismaticanomaly.datamap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

public record BossStatsData(
        double maxHealth,
        double armor,
        double armorToughness,
        double attackDamage,
        double spellPowerMultiplier,
        float phaseTwoThreshold,
        float phaseThreeThreshold,
        int baseCastIntervalTicks,
        double bodyDamageMultiplier,
        int heartHitsPerPhase,
        Optional<FacetsFightData> facets
) {
    public static final BossStatsData DEFAULT = new BossStatsData(
            650.0, 14.0, 6.0, 12.0, 1.35, 0.70F, 0.35F, 55, 1.0, 0, Optional.empty()
    );

    public static final Codec<BossStatsData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("max_health", DEFAULT.maxHealth).forGetter(BossStatsData::maxHealth),
            Codec.DOUBLE.optionalFieldOf("armor", DEFAULT.armor).forGetter(BossStatsData::armor),
            Codec.DOUBLE.optionalFieldOf("armor_toughness", DEFAULT.armorToughness).forGetter(BossStatsData::armorToughness),
            Codec.DOUBLE.optionalFieldOf("attack_damage", DEFAULT.attackDamage).forGetter(BossStatsData::attackDamage),
            Codec.DOUBLE.optionalFieldOf("spell_power_multiplier", DEFAULT.spellPowerMultiplier).forGetter(BossStatsData::spellPowerMultiplier),
            Codec.FLOAT.optionalFieldOf("phase_two_threshold", DEFAULT.phaseTwoThreshold).forGetter(BossStatsData::phaseTwoThreshold),
            Codec.FLOAT.optionalFieldOf("phase_three_threshold", DEFAULT.phaseThreeThreshold).forGetter(BossStatsData::phaseThreeThreshold),
            Codec.INT.optionalFieldOf("base_cast_interval_ticks", DEFAULT.baseCastIntervalTicks).forGetter(BossStatsData::baseCastIntervalTicks),
            Codec.doubleRange(0.0, 10.0).optionalFieldOf("body_damage_multiplier", DEFAULT.bodyDamageMultiplier).forGetter(BossStatsData::bodyDamageMultiplier),
            Codec.intRange(0, 100).optionalFieldOf("heart_hits_per_phase", DEFAULT.heartHitsPerPhase).forGetter(BossStatsData::heartHitsPerPhase),
            FacetsFightData.CODEC.optionalFieldOf("facets").forGetter(BossStatsData::facets)
    ).apply(instance, BossStatsData::new));

    /** The Thousand Facets numbers, or their defaults when the entry has no {@code facets} object. */
    public FacetsFightData facetsOrDefault() {
        return facets.orElse(FacetsFightData.DEFAULT);
    }
}
