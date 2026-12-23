package com.oculifelis.prismaticanomaly.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PrismaticClientConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue SCREEN_FLASH_INTENSITY;
    public static final ModConfigSpec.DoubleValue CAMERA_SHAKE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue FOV_KICK_MULTIPLIER;
    public static final ModConfigSpec.IntValue LIGHTNING_SEGMENTS;
    public static final ModConfigSpec.ConfigValue<Boolean> SKY_TINT_ENABLED;
    public static final ModConfigSpec.EnumValue<WingStyle> PRISM_WINGS_STYLE;

    /** How worn Prism Wings are drawn. */
    public enum WingStyle { SHARDS, RIBBONS, LATTICE }

    public static final ModConfigSpec.ConfigValue<Boolean> BOSS_DEATH_SHAKE;
    public static final ModConfigSpec.DoubleValue BOSS_DEATH_FX_MULTIPLIER;
    public static final ModConfigSpec.IntValue BOSS_DEATH_BEAMS;
    public static final ModConfigSpec.IntValue BOSS_DEATH_VORTEX;
    public static final ModConfigSpec.IntValue BOSS_DEATH_SHARDS;
    public static final ModConfigSpec.IntValue BOSS_DEATH_SPARKS;
    public static final ModConfigSpec.IntValue CHOIR_ECLIPSE_STREAKS;
    public static final ModConfigSpec.IntValue CHOIR_RUNE_WAVE_GLYPHS;
    public static final ModConfigSpec.IntValue HYPERFOLD_SLICES;
    public static final ModConfigSpec.IntValue HYPERFOLD_RING_PIECES;
    public static final ModConfigSpec.EnumValue<ApeCoat> LANTERN_CHEST_APE_COAT;

    /** Fur colour of the Lantern-Chest Ape: VIOLET (the default) or SILVER (near-black with a silver back). */
    public enum ApeCoat { SILVER, VIOLET }

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("fx");
        SCREEN_FLASH_INTENSITY = b.comment("Multiplier for neon spell impact screen flashes (0.0 disables).")
                .defineInRange("screenFlashIntensity", 1.0D, 0.0D, 1.5D);
        CAMERA_SHAKE_MULTIPLIER = b.comment("Multiplier for spell camera shake (0.0 disables).")
                .defineInRange("cameraShakeMultiplier", 1.0D, 0.0D, 2.0D);
        FOV_KICK_MULTIPLIER = b.comment("Multiplier for dynamic FOV distortion kicks on heavy casts.")
                .defineInRange("fovKickMultiplier", 1.0D, 0.0D, 1.5D);
        LIGHTNING_SEGMENTS = b.comment("Segment detail for 3D fractal lightning arcs.")
                .defineInRange("lightningSegments", 7, 3, 14);
        SKY_TINT_ENABLED = b.comment("Allow major spells and bosses to dynamically tint the sky and horizon fog.").define("skyTintEnabled", true, PrismaticCommonConfig.ON_OFF);
        PRISM_WINGS_STYLE = b.comment("Look of worn Prism Wings: SHARDS (crystal feathers), RIBBONS (streaming light) or LATTICE (prismatic energy on a lattice of light).")
                .defineEnum("prismWingsStyle", WingStyle.LATTICE);
        b.pop();
        b.push("boss_death");
        BOSS_DEATH_SHAKE = b.comment("Gentle camera shake during nearby boss deaths.")
                .define("cameraShake", true, PrismaticCommonConfig.ON_OFF);
        BOSS_DEATH_FX_MULTIPLIER = b.comment("Multiplier for boss-death beams, vortex shards, blast shards and sparks.")
                .defineInRange("particleMultiplier", 1.0, 0.0, 2.0);
        BOSS_DEATH_BEAMS = b.defineInRange("beamCount", 18, 0, 44);
        BOSS_DEATH_VORTEX = b.defineInRange("vortexCount", 54, 0, 180);
        BOSS_DEATH_SHARDS = b.defineInRange("shardCount", 210, 0, 512);
        BOSS_DEATH_SPARKS = b.defineInRange("sparkCount", 160, 0, 512);
        CHOIR_ECLIPSE_STREAKS = b.comment("Light streaks falling into the Choir's black sun.")
                .defineInRange("eclipseStreakCount", 72, 0, 200);
        CHOIR_RUNE_WAVE_GLYPHS = b.comment("Gold rune marks in the Choir's ground wave.")
                .defineInRange("runeWaveGlyphs", 48, 0, 128);
        HYPERFOLD_SLICES = b.comment("After-image slices the Hyperfold leaves as it slips away.")
                .defineInRange("hyperfoldSliceCount", 5, 1, 8);
        HYPERFOLD_RING_PIECES = b.comment("Pieces the Hyperfold's gold ring breaks into.")
                .defineInRange("ringPieces", 12, 4, 24);
        b.pop();
        b.push("creatures");
        LANTERN_CHEST_APE_COAT = b.comment("Fur colour of the Lantern-Chest Ape: VIOLET (default) or SILVER (near-black with a silver back).")
                .defineEnum("lanternChestApeCoat", ApeCoat.VIOLET);
        b.pop();
        SPEC = b.build();
    }

    private PrismaticClientConfig() {}
}
