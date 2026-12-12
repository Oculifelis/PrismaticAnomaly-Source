package com.oculifelis.prismaticanomaly.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * {@code {"type": "prismatic_anomaly:feature", "feature": "bosses"}}: true while that group is on in
 * prismatic_anomaly-common.toml. Recipes, loot, advancements, spawns and data map entries of a group carry it.
 * Data read by other mods' loaders that take no conditions (Fundamentum boss bags, weapons, wings, the night event)
 * and the guide pages live in small built-in packs under {@code packs/}, added only while their group is on.
 */
public record FeatureCondition(Feature feature) implements ICondition {
    private static final Codec<Feature> FEATURE_CODEC = Codec.STRING.comapFlatMap(
            key -> {
                Feature f = Feature.byKey(key);
                return f == null ? DataResult.error(() -> "Unknown Prismatic Anomaly feature group: " + key) : DataResult.success(f);
            },
            Feature::key);

    public static final MapCodec<FeatureCondition> CODEC = FEATURE_CODEC.fieldOf("feature").xmap(FeatureCondition::new, FeatureCondition::feature);

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, PrismaticAnomalyMod.MOD_ID);

    static {
        CONDITIONS.register("feature", () -> CODEC);
    }

    @Override
    public boolean test(IContext context) {
        return this.feature.on();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }

    public static void register(IEventBus modBus) {
        CONDITIONS.register(modBus);
        modBus.addListener(FeatureCondition::addPacks);
    }

    /**
     * Built-in packs that only exist while their groups are on: packs/data_<name>/ for server data and
     * packs/assets_<name>/ for client resources (guide pages) in the jar.
     */
    private static void addPacks(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA) {
            pack(event, "data_bosses", Feature.BOSSES.on());
            pack(event, "data_weapons", Feature.WEAPONS.on());
            pack(event, "data_accessories", Feature.ACCESSORIES.on());
            pack(event, "data_rift_creatures", Feature.RIFT_CREATURES.on());
            // structure spawn lists name the mobs directly and take no conditions: these copies leave out the mobs of
            // groups that are off
            boolean rift = Feature.RIFT_CREATURES.on(), beasts = Feature.BEASTS.on();
            pack(event, "data_spawns_no_rift_creatures", !rift && beasts);
            pack(event, "data_spawns_no_beasts", rift && !beasts);
            pack(event, "data_spawns_none", !rift && !beasts);
        } else {
            pack(event, "assets_rift_creatures", Feature.RIFT_CREATURES.on());
            pack(event, "assets_weapons_and_bosses", Feature.WEAPONS.on() && Feature.BOSSES.on());
        }
    }

    private static void pack(AddPackFindersEvent event, String dir, boolean on) {
        if (!on) return;
        event.addPackFinders(PrismaticAnomalyMod.id("packs/" + dir), event.getPackType(),
                Component.literal("Prismatic Anomaly " + dir.substring(dir.indexOf('_') + 1).replace('_', ' ')),
                PackSource.BUILT_IN, true, Pack.Position.TOP);
    }
}
