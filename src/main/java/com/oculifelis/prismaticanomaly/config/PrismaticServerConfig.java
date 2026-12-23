package com.oculifelis.prismaticanomaly.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PrismaticServerConfig {
    public enum UnlockMode {
        ALL,
        HIGH_TIER_ONLY,
        NONE
    }

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.EnumValue<UnlockMode> PRISMATIC_UNLOCK_MODE;
    public static final ModConfigSpec.ConfigValue<Boolean> ALLOW_ADDON_SCROLL_LOOTING;
    public static final ModConfigSpec.DoubleValue GLOBAL_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.IntValue SHATTERED_SELF_DURATION;
    public static final ModConfigSpec.DoubleValue SHATTERED_SELF_FLY_SPEED;
    public static final ModConfigSpec.DoubleValue SHATTERED_SELF_REFORM_RADIUS;

    public static final ModConfigSpec.IntValue HARDLIGHT_REGROW_DELAY;
    public static final ModConfigSpec.DoubleValue HARDLIGHT_POOL_PER_LEVEL;

    public static final ModConfigSpec.ConfigValue<Boolean> CURIO_LANDED_HITS_ONLY;

    public static final ModConfigSpec.IntValue LAST_HUE_DURATION;
    public static final ModConfigSpec.DoubleValue LAST_HUE_RADIUS;
    public static final ModConfigSpec.DoubleValue LAST_HUE_HEAL;

    public static final ModConfigSpec.IntValue BOSS_SEIZURE_TICKS;
    public static final ModConfigSpec.IntValue BOSS_BUILDUP_TICKS;
    public static final ModConfigSpec.IntValue BOSS_POINT_HOLD_TICKS;
    public static final ModConfigSpec.IntValue BOSS_AFTERMATH_TICKS;
    public static final ModConfigSpec.IntValue CHOIR_TIGHTEN_TICKS;
    public static final ModConfigSpec.IntValue CHOIR_BLACK_SUN_TICKS;
    public static final ModConfigSpec.IntValue CHOIR_RUNE_WAVE_TICKS;
    public static final ModConfigSpec.IntValue HYPERFOLD_SLICE_TICKS;
    public static final ModConfigSpec.IntValue HYPERFOLD_EDGE_ON_TICKS;
    public static final ModConfigSpec.IntValue HYPERFOLD_LINE_HOLD_TICKS;
    public static final ModConfigSpec.IntValue HYPERFOLD_RING_FALL_TICKS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("prismatic_progression");
        PRISMATIC_UNLOCK_MODE = builder
                .comment("Controls which Prismatic spells require Prismatic Manuscripts to unlock: ALL (Eldritch-style), HIGH_TIER_ONLY (Epic & Legendary only), or NONE.")
                .defineEnum("prismaticUnlockMode", UnlockMode.ALL);
        ALLOW_ADDON_SCROLL_LOOTING = builder
                .comment("If true, Prismatic Anomaly scrolls may appear in spell loot tables.")
                .define("allowAddonScrollLooting", false, PrismaticCommonConfig.ON_OFF);
        GLOBAL_DAMAGE_MULTIPLIER = builder
                .comment("Global multiplier applied to all Prismatic Anomaly spell damage values.")
                .defineInRange("globalDamageMultiplier", 1.0D, 0.1D, 10.0D);
        builder.pop();

        builder.push("shattered_self");
        SHATTERED_SELF_DURATION = builder.comment("Base time in flight at spell level one, in ticks.")
                .defineInRange("flightTicks", 60, 20, 200);
        SHATTERED_SELF_FLY_SPEED = builder.comment("Temporary flying speed while dispersed.")
                .defineInRange("flyingSpeed", 0.092, 0.04, 0.18);
        SHATTERED_SELF_REFORM_RADIUS = builder.comment("Knockback and damage radius when the shards reform.")
                .defineInRange("reformRadius", 2.6, 0.5, 8.0);
        builder.pop();

        builder.push("hardlight_skin");
        HARDLIGHT_REGROW_DELAY = builder.comment("Ticks without being hit before a broken or worn Hardlight Skin grows back to full.")
                .defineInRange("regrowDelayTicks", 160, 20, 2400);
        HARDLIGHT_POOL_PER_LEVEL = builder.comment("Damage the skin soaks per effect level (level I soaks this much, level II twice as much).")
                .defineInRange("poolPerLevel", 8.0, 1.0, 100.0);
        builder.pop();

        builder.push("curios");
        CURIO_LANDED_HITS_ONLY = builder.comment("If true, the Hardlight Band, Ocular Pendant and Tesseract Catalyst trigger only on hits that land, not on hits a shield blocked or the hurt timer ignored.")
                .define("triggerOnLandedHitsOnly", true, PrismaticCommonConfig.ON_OFF);
        builder.pop();

        builder.push("last_hue");
        LAST_HUE_DURATION = builder.comment("Last Hue duration in ticks at level 1. Each level after adds 40.")
                .defineInRange("duration", 600, 20, 3600);
        LAST_HUE_RADIUS = builder.comment("Radius in blocks when choosing allies to ward.")
                .defineInRange("radius", 10.0, 0.0, 32.0);
        LAST_HUE_HEAL = builder.comment("Fraction of maximum health after the death save.")
                .defineInRange("healFraction", 0.20, 0.01, 1.0);
        builder.pop();

        builder.push("boss_death");
        BOSS_SEIZURE_TICKS = builder.comment("Ticks of irregular movement, cracks and prismatic discharges.")
                .defineInRange("seizureTicks", 34, 12, 100);
        BOSS_BUILDUP_TICKS = builder.comment("Ticks from the start of the vortex to the final blast.")
                .defineInRange("buildupTicks", 61, 24, 160);
        BOSS_POINT_HOLD_TICKS = builder.comment("Ticks The Thousand Facets remains a single white point before the blast.")
                .defineInRange("hyperfoldPointHoldTicks", 6, 2, 12);
        BOSS_AFTERMATH_TICKS = builder.comment("Ticks the cosmetic blast and pillars remain after the boss is gone.")
                .defineInRange("aftermathTicks", 60, 30, 120);
        builder.push("choir_eclipse");
        CHOIR_TIGHTEN_TICKS = builder.comment("Ticks the Choir's halo and wings draw in around its eye.")
                .defineInRange("tightenTicks", 30, 10, 80);
        CHOIR_BLACK_SUN_TICKS = builder.comment("Ticks the Choir spends as a black sun before it cracks.")
                .defineInRange("blackSunTicks", 50, 20, 120);
        CHOIR_RUNE_WAVE_TICKS = builder.comment("Ticks the gold rune wave rolls across the ground afterwards.")
                .defineInRange("runeWaveTicks", 50, 20, 120);
        builder.pop();
        builder.push("hyperfold_slip");
        HYPERFOLD_SLICE_TICKS = builder.comment("Ticks the Hyperfold slows and trails its after-image slices.")
                .defineInRange("sliceTicks", 30, 10, 80);
        HYPERFOLD_EDGE_ON_TICKS = builder.comment("Ticks the Hyperfold flattens and turns edge-on.")
                .defineInRange("edgeOnTicks", 30, 10, 80);
        HYPERFOLD_LINE_HOLD_TICKS = builder.comment("Ticks the last white line shrinks to nothing.")
                .defineInRange("lineHoldTicks", 8, 2, 30);
        HYPERFOLD_RING_FALL_TICKS = builder.comment("Ticks the broken gold ring falls, rests and fades.")
                .defineInRange("ringFallTicks", 45, 20, 120);
        builder.pop();
        builder.pop();

        SPEC = builder.build();
    }

    private PrismaticServerConfig() {}
}
