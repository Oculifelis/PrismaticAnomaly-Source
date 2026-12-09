package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.fundamentum.data.DataTable;
import com.fundamentum.data.DataTables;
import com.google.gson.JsonObject;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;

/**
 * Numbers for the fourth-ring spells, read from {@code data/<namespace>/prismatic_anomaly/tertiary_spells/<spell>.json}.
 * Each file is keyed by its file name, so a datapack in any namespace can patch a spell field by field. Every value has
 * a built-in fallback, so a missing file or field keeps the spell working.
 */
public final class TertiaryTuning {
    public static final DataTable<JsonObject> TABLE = DataTables
            .registerJson(PrismaticAnomalyMod.id("tertiary_spells"), "prismatic_anomaly/tertiary_spells")
            .keyByName()
            .synced();

    private TertiaryTuning() {}

    /** Loads the class so the table is registered while the mod is constructed. */
    public static void init() {}

    public static double number(String spell, String field, double fallback) {
        return TABLE.number(PrismaticAnomalyMod.id(spell), field, fallback);
    }

    public static float f(String spell, String field, double fallback) {
        return (float) number(spell, field, fallback);
    }

    public static int i(String spell, String field, int fallback) {
        return (int) Math.round(number(spell, field, fallback));
    }
}
