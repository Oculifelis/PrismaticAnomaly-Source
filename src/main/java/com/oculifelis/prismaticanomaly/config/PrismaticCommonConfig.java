package com.oculifelis.prismaticanomaly.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * prismatic_anomaly-common.toml: one on/off switch per feature group. It is a startup config, read before anything is
 * registered, so a group that is off registers nothing at all. Numbers, loot, spawns and recipes are datapack JSON and
 * have no switch here.
 */
public final class PrismaticCommonConfig {
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment(
                "Feature groups. Set a group to false to remove it from the game: its items, blocks, mobs and spells are",
                "not registered, and its recipes, loot, spawns, advancements and guide pages are left out.",
                "Read once at startup, so restart the game after a change. A server and every player joining it must use",
                "the same switches. Turning a group off in an existing world deletes its blocks, items and mobs there.",
                "Everything else (numbers, loot, spawns, recipes) lives in datapack JSON, not in this file.")
                .push("features");
        for (Feature feature : Feature.values()) {
            feature.value = builder.comment(feature.comment).define(feature.key, true);
        }
        builder.pop();
        SPEC = builder.build();
    }

    private PrismaticCommonConfig() {}
}
