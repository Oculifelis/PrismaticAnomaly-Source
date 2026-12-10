package com.oculifelis.prismaticanomaly.spell;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;

/**
 * Numbers and on/off switches for the Chromatic Arcstorm kill burst, read from
 * {@code data/<namespace>/prismatic_anomaly/spell_tuning/arcstorm_kill_burst.json}. Synced, so the client reads the same
 * durations. Every value has a built-in fallback, so a missing file or field keeps the burst working.
 */
public final class KillBurstTuning {
    public static final DataTable<JsonObject> TABLE = DataTables
            .registerJson(PrismaticAnomalyMod.id("spell_tuning"), "prismatic_anomaly/spell_tuning")
            .keyByName()
            .synced();
    private static final String KEY = "arcstorm_kill_burst";

    private KillBurstTuning() {}

    /** Loads the class so the table is registered while the mod is constructed. */
    public static void init() {}

    public static double number(String field, double fallback) {
        return TABLE.number(PrismaticAnomalyMod.id(KEY), field, fallback);
    }

    public static int ticks(String field, int fallback) {
        return Math.max(1, (int) Math.round(number(field, fallback)));
    }

    public static boolean on(String field) {
        JsonObject entry = TABLE.raw(PrismaticAnomalyMod.id(KEY));
        JsonElement value = entry == null ? null : entry.get(field);
        return value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean() || value.getAsBoolean();
    }

    public static boolean sparkFlash() { return on("spark_pop_flash"); }
    public static boolean sparks() { return on("spark_pop_sparks"); }
    public static int sparkCount() { return Math.max(0, Math.min(32, (int) Math.round(number("spark_count", 8)))); }
    public static int flashTicks() { return ticks("flash_ticks", 10); }
    public static int sparkTicks() { return ticks("spark_ticks", 12); }
    public static boolean facet() { return on("forked_arc_facet"); }
    public static boolean fork() { return on("forked_arc_fork"); }
    public static int facetTicks() { return ticks("facet_ticks", 6); }
    public static double forkRange() { return Math.max(0.0, number("fork_range", 4.0)); }
    public static float forkDamage() { return (float) Math.max(0.0, number("fork_damage", 2.0)); }
    public static int forkTicks() { return ticks("fork_ticks", 3); }
    public static int forkHitTicks() { return ticks("fork_hit_ticks", 3); }
}
