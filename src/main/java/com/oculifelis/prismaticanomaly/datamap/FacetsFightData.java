package com.oculifelis.prismaticanomaly.datamap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * The Thousand Facets fight numbers, nested under {@code "facets"} in the boss stats data map.
 * Every field is optional and falls back to the values below.
 */
public record FacetsFightData(
        float heartDamageMultiplier,
        float heartOpenDamageMultiplier,
        int heartOpenTicks,
        int phaseOneHeartWindowTicks,
        int heartWindowEveryAttacks,
        int heartHitCooldownTicks,
        Resistance phaseResistance,
        Spray shardSpray,
        Orbit orbitGrind,
        Wall glassWall,
        Fist facetFist,
        Wave shardWave,
        Pound groundPound,
        Rain shardRain,
        Sweep sweep,
        Forms forms
) {
    /**
     * The three forms and the changes between them: how long the crystals take to fall from the sky into the storm
     * (phase 2) and how long the storm takes to pull together into the giant (phase 3), and the storm and giant reach.
     */
    public record Forms(int callTicks, int formTicks, float stormOrbitRadius, float stormFistRadius, float giantPoundReach,
                        float giantPoundRadius, float stormHeartOpenHeight) {
        static final Forms DEFAULT = new Forms(110, 90, 7.0F, 3.5F, 5.0F, 3.5F, 3.0F);
        static final Codec<Forms> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 1200).optionalFieldOf("call_ticks", DEFAULT.callTicks).forGetter(Forms::callTicks),
                Codec.intRange(1, 1200).optionalFieldOf("form_ticks", DEFAULT.formTicks).forGetter(Forms::formTicks),
                Codec.floatRange(0.5F, 32).optionalFieldOf("storm_orbit_radius", DEFAULT.stormOrbitRadius).forGetter(Forms::stormOrbitRadius),
                Codec.floatRange(0.5F, 16).optionalFieldOf("storm_fist_radius", DEFAULT.stormFistRadius).forGetter(Forms::stormFistRadius),
                Codec.floatRange(0, 16).optionalFieldOf("giant_pound_reach", DEFAULT.giantPoundReach).forGetter(Forms::giantPoundReach),
                Codec.floatRange(0.5F, 16).optionalFieldOf("giant_pound_radius", DEFAULT.giantPoundRadius).forGetter(Forms::giantPoundRadius),
                Codec.floatRange(1, 12).optionalFieldOf("storm_heart_open_height", DEFAULT.stormHeartOpenHeight).forGetter(Forms::stormHeartOpenHeight)
        ).apply(i, Forms::new));
    }

    public record Resistance(List<Float> startFraction, float maxResistance, float curve) {
        static final Resistance DEFAULT = new Resistance(List.of(0.80F, 0.50F), 0.9F, 2.0F);
        static final Codec<Resistance> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0, 1).listOf().optionalFieldOf("start_fraction", DEFAULT.startFraction).forGetter(Resistance::startFraction),
                Codec.floatRange(0, 1).optionalFieldOf("max_resistance", DEFAULT.maxResistance).forGetter(Resistance::maxResistance),
                Codec.floatRange(0.1F, 10).optionalFieldOf("curve", DEFAULT.curve).forGetter(Resistance::curve)
        ).apply(i, Resistance::new));

        /** Health fraction where resistance starts building in the given phase (1 or 2). */
        public float start(int phase, float fallback) {
            int index = phase - 1;
            return index >= 0 && index < startFraction.size() ? startFraction.get(index) : fallback;
        }
    }

    public record Spray(int count, float damage, float spreadDegrees) {
        static final Spray DEFAULT = new Spray(7, 6, 30);
        static final Codec<Spray> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 40).optionalFieldOf("count", DEFAULT.count).forGetter(Spray::count),
                Codec.floatRange(0, 1000).optionalFieldOf("damage", DEFAULT.damage).forGetter(Spray::damage),
                Codec.floatRange(0, 180).optionalFieldOf("spread_degrees", DEFAULT.spreadDegrees).forGetter(Spray::spreadDegrees)
        ).apply(i, Spray::new));
    }

    public record Orbit(float radius, float damage, int intervalTicks, int durationTicks) {
        static final Orbit DEFAULT = new Orbit(4.0F, 4, 10, 60);
        static final Codec<Orbit> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0.5F, 32).optionalFieldOf("radius", DEFAULT.radius).forGetter(Orbit::radius),
                Codec.floatRange(0, 1000).optionalFieldOf("damage", DEFAULT.damage).forGetter(Orbit::damage),
                Codec.intRange(1, 200).optionalFieldOf("interval_ticks", DEFAULT.intervalTicks).forGetter(Orbit::intervalTicks),
                Codec.intRange(1, 600).optionalFieldOf("duration_ticks", DEFAULT.durationTicks).forGetter(Orbit::durationTicks)
        ).apply(i, Orbit::new));
    }

    public record Wall(int length, float height, int durationTicks) {
        static final Wall DEFAULT = new Wall(9, 3, 100);
        static final Codec<Wall> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 40).optionalFieldOf("length", DEFAULT.length).forGetter(Wall::length),
                Codec.floatRange(0.5F, 12).optionalFieldOf("height", DEFAULT.height).forGetter(Wall::height),
                Codec.intRange(1, 1200).optionalFieldOf("duration_ticks", DEFAULT.durationTicks).forGetter(Wall::durationTicks)
        ).apply(i, Wall::new));
    }

    public record Fist(float damage, int windupTicks, float radius) {
        static final Fist DEFAULT = new Fist(16, 20, 2.5F);
        static final Codec<Fist> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0, 1000).optionalFieldOf("damage", DEFAULT.damage).forGetter(Fist::damage),
                Codec.intRange(1, 200).optionalFieldOf("windup_ticks", DEFAULT.windupTicks).forGetter(Fist::windupTicks),
                Codec.floatRange(0.5F, 16).optionalFieldOf("radius", DEFAULT.radius).forGetter(Fist::radius)
        ).apply(i, Fist::new));
    }

    public record Wave(float damage, float length, float speed) {
        static final Wave DEFAULT = new Wave(12, 18, 0.6F);
        static final Codec<Wave> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0, 1000).optionalFieldOf("damage", DEFAULT.damage).forGetter(Wave::damage),
                Codec.floatRange(1, 64).optionalFieldOf("length", DEFAULT.length).forGetter(Wave::length),
                Codec.floatRange(0.05F, 4).optionalFieldOf("speed", DEFAULT.speed).forGetter(Wave::speed)
        ).apply(i, Wave::new));
    }

    public record Pound(float damage, float ringDamage, float ringRadius, float ringSpeed) {
        static final Pound DEFAULT = new Pound(18, 10, 10, 0.5F);
        static final Codec<Pound> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0, 1000).optionalFieldOf("damage", DEFAULT.damage).forGetter(Pound::damage),
                Codec.floatRange(0, 1000).optionalFieldOf("ring_damage", DEFAULT.ringDamage).forGetter(Pound::ringDamage),
                Codec.floatRange(1, 48).optionalFieldOf("ring_radius", DEFAULT.ringRadius).forGetter(Pound::ringRadius),
                Codec.floatRange(0.05F, 4).optionalFieldOf("ring_speed", DEFAULT.ringSpeed).forGetter(Pound::ringSpeed)
        ).apply(i, Pound::new));
    }

    public record Rain(int count, float damage, float radius, int warnTicks) {
        static final Rain DEFAULT = new Rain(24, 8, 12, 20);
        static final Codec<Rain> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 120).optionalFieldOf("count", DEFAULT.count).forGetter(Rain::count),
                Codec.floatRange(0, 1000).optionalFieldOf("damage", DEFAULT.damage).forGetter(Rain::damage),
                Codec.floatRange(1, 48).optionalFieldOf("radius", DEFAULT.radius).forGetter(Rain::radius),
                Codec.intRange(1, 200).optionalFieldOf("warn_ticks", DEFAULT.warnTicks).forGetter(Rain::warnTicks)
        ).apply(i, Rain::new));
    }

    public record Sweep(float damage, float arcDegrees, float reach, int windupTicks) {
        static final Sweep DEFAULT = new Sweep(20, 200, 7, 25);
        static final Codec<Sweep> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0, 1000).optionalFieldOf("damage", DEFAULT.damage).forGetter(Sweep::damage),
                Codec.floatRange(10, 360).optionalFieldOf("arc_degrees", DEFAULT.arcDegrees).forGetter(Sweep::arcDegrees),
                Codec.floatRange(1, 24).optionalFieldOf("reach", DEFAULT.reach).forGetter(Sweep::reach),
                Codec.intRange(1, 200).optionalFieldOf("windup_ticks", DEFAULT.windupTicks).forGetter(Sweep::windupTicks)
        ).apply(i, Sweep::new));
    }

    public static final FacetsFightData DEFAULT = new FacetsFightData(1.0F, 1.5F, 60, 50, 3, 10,
            Resistance.DEFAULT, Spray.DEFAULT, Orbit.DEFAULT, Wall.DEFAULT, Fist.DEFAULT, Wave.DEFAULT,
            Pound.DEFAULT, Rain.DEFAULT, Sweep.DEFAULT, Forms.DEFAULT);

    public static final Codec<FacetsFightData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.floatRange(0, 10).optionalFieldOf("heart_damage_multiplier", DEFAULT.heartDamageMultiplier).forGetter(FacetsFightData::heartDamageMultiplier),
            Codec.floatRange(0, 10).optionalFieldOf("heart_open_damage_multiplier", DEFAULT.heartOpenDamageMultiplier).forGetter(FacetsFightData::heartOpenDamageMultiplier),
            Codec.intRange(1, 1200).optionalFieldOf("heart_open_ticks", DEFAULT.heartOpenTicks).forGetter(FacetsFightData::heartOpenTicks),
            Codec.intRange(1, 1200).optionalFieldOf("phase_one_heart_window_ticks", DEFAULT.phaseOneHeartWindowTicks).forGetter(FacetsFightData::phaseOneHeartWindowTicks),
            Codec.intRange(1, 20).optionalFieldOf("heart_window_every_attacks", DEFAULT.heartWindowEveryAttacks).forGetter(FacetsFightData::heartWindowEveryAttacks),
            Codec.intRange(0, 200).optionalFieldOf("heart_hit_cooldown_ticks", DEFAULT.heartHitCooldownTicks).forGetter(FacetsFightData::heartHitCooldownTicks),
            Resistance.CODEC.optionalFieldOf("phase_resistance", DEFAULT.phaseResistance).forGetter(FacetsFightData::phaseResistance),
            Spray.CODEC.optionalFieldOf("shard_spray", DEFAULT.shardSpray).forGetter(FacetsFightData::shardSpray),
            Orbit.CODEC.optionalFieldOf("orbit_grind", DEFAULT.orbitGrind).forGetter(FacetsFightData::orbitGrind),
            Wall.CODEC.optionalFieldOf("glass_wall", DEFAULT.glassWall).forGetter(FacetsFightData::glassWall),
            Fist.CODEC.optionalFieldOf("facet_fist", DEFAULT.facetFist).forGetter(FacetsFightData::facetFist),
            Wave.CODEC.optionalFieldOf("shard_wave", DEFAULT.shardWave).forGetter(FacetsFightData::shardWave),
            Pound.CODEC.optionalFieldOf("ground_pound", DEFAULT.groundPound).forGetter(FacetsFightData::groundPound),
            Rain.CODEC.optionalFieldOf("shard_rain", DEFAULT.shardRain).forGetter(FacetsFightData::shardRain),
            Sweep.CODEC.optionalFieldOf("sweep", DEFAULT.sweep).forGetter(FacetsFightData::sweep),
            Forms.CODEC.optionalFieldOf("forms", DEFAULT.forms).forGetter(FacetsFightData::forms)
    ).apply(i, FacetsFightData::new));
}
