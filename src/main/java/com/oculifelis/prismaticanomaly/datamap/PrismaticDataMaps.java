package com.oculifelis.prismaticanomaly.datamap;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

public final class PrismaticDataMaps {
    public static final DataMapType<EntityType<?>, BossStatsData> BOSS_STATS = DataMapType.builder(
            PrismaticAnomalyMod.id("boss_stats"),
            Registries.ENTITY_TYPE,
            BossStatsData.CODEC
    ).synced(BossStatsData.CODEC, false).build();

    public static final DataMapType<Item, PrismaticGearData> GEAR = DataMapType.builder(
            PrismaticAnomalyMod.id("prismatic_gear"), Registries.ITEM, PrismaticGearData.CODEC
    ).build();

    public static final DataMapType<Item, EchoLocketData> ECHO_LOCKET = DataMapType.builder(
            PrismaticAnomalyMod.id("echo_locket"), Registries.ITEM, EchoLocketData.CODEC).build();

    public static final DataMapType<Item, FacetsHeartData> FACETS_HEART = DataMapType.builder(
            PrismaticAnomalyMod.id("facets_heart"), Registries.ITEM, FacetsHeartData.CODEC).synced(FacetsHeartData.CODEC, false).build();
    public static final DataMapType<Item, HardlightBandData> HARDLIGHT_BAND = DataMapType.builder(
            PrismaticAnomalyMod.id("hardlight_band"), Registries.ITEM, HardlightBandData.CODEC).build();

    public static final DataMapType<EntityType<?>, AcolyteVariantsData> ACOLYTE_VARIANTS = DataMapType.builder(
            PrismaticAnomalyMod.id("acolyte_variants"), Registries.ENTITY_TYPE, AcolyteVariantsData.CODEC).build();

    private PrismaticDataMaps() {}
}
