package com.oculifelis.prismaticanomaly.entity.boss;

import com.oculifelis.prismaticanomaly.config.PrismaticServerConfig;

/** Which boss is dying, so the death can pick that boss's own beats, length, sounds and burst. */
public enum BossDeathStyle {
    CHOIR("choir"),
    HYPERFOLD("hyperfold"),
    FACETS("facets");

    private final String id;

    BossDeathStyle(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** The tick the boss vanishes, the burst spawns and rewards are released. */
    public int endTick() {
        return switch (this) {
            case CHOIR -> choirBlackSunStart() + PrismaticServerConfig.CHOIR_BLACK_SUN_TICKS.get();
            case HYPERFOLD -> hyperfoldLineStart() + PrismaticServerConfig.HYPERFOLD_LINE_HOLD_TICKS.get();
            case FACETS -> PrismaticBossEntity.blastTick();
        };
    }

    /** How long the burst left behind at the end tick stays before it removes itself. */
    public int burstLifetime() {
        return switch (this) {
            case CHOIR -> PrismaticServerConfig.CHOIR_RUNE_WAVE_TICKS.get();
            case HYPERFOLD -> PrismaticServerConfig.HYPERFOLD_RING_FALL_TICKS.get();
            case FACETS -> PrismaticServerConfig.BOSS_AFTERMATH_TICKS.get();
        };
    }

    public static int choirBlackSunStart() { return PrismaticServerConfig.CHOIR_TIGHTEN_TICKS.get(); }
    public static int hyperfoldEdgeOnStart() { return PrismaticServerConfig.HYPERFOLD_SLICE_TICKS.get(); }
    public static int hyperfoldLineStart() { return hyperfoldEdgeOnStart() + PrismaticServerConfig.HYPERFOLD_EDGE_ON_TICKS.get(); }

    public static BossDeathStyle byIndex(int index) {
        BossDeathStyle[] values = values();
        return index >= 0 && index < values.length ? values[index] : CHOIR;
    }
}
