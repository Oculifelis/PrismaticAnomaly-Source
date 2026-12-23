package com.oculifelis.prismaticanomaly;

import com.mojang.logging.LogUtils;
import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.config.FeatureCondition;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import com.oculifelis.prismaticanomaly.config.PrismaticCommonConfig;
import com.oculifelis.prismaticanomaly.item.PrismaticWhips;
import com.oculifelis.prismaticanomaly.config.PrismaticServerConfig;
import com.oculifelis.prismaticanomaly.datamap.PrismaticDataMaps;
import com.oculifelis.prismaticanomaly.entity.boss.TheChoirOfTheRiftEntity;
import com.oculifelis.prismaticanomaly.entity.boss.HyperfoldBossEntity;
import com.oculifelis.prismaticanomaly.entity.mob.CrestRaptorEntity;
import com.oculifelis.prismaticanomaly.entity.mob.LanternApeEntity;
import com.oculifelis.prismaticanomaly.entity.mob.LumenWispEntity;
import com.oculifelis.prismaticanomaly.entity.mob.PrismStagEntity;
import com.oculifelis.prismaticanomaly.entity.mob.PrismweaverAcolyteEntity;
import com.oculifelis.prismaticanomaly.entity.mob.RefractedSentinelEntity;
import com.oculifelis.prismaticanomaly.registry.LegacyIds;
import com.oculifelis.prismaticanomaly.registry.ModBlockEntities;
import com.oculifelis.prismaticanomaly.registry.ModPotions;
import com.oculifelis.prismaticanomaly.registry.ModArmorMaterials;
import com.oculifelis.prismaticanomaly.registry.ModAttributes;
import com.oculifelis.prismaticanomaly.registry.ModBlocks;
import com.oculifelis.prismaticanomaly.registry.ModCreativeTabs;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModLootModifiers;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSchools;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import org.slf4j.Logger;

@Mod(PrismaticAnomalyMod.MOD_ID)
public class PrismaticAnomalyMod {
    public static final String MOD_ID = "prismatic_anomaly";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PrismaticAnomalyMod(IEventBus modEventBus, ModContainer modContainer) {
        // read first: the feature switches decide what the registries below hold
        modContainer.registerConfig(ModConfig.Type.STARTUP, PrismaticCommonConfig.SPEC, "prismatic_anomaly-common.toml");
        FeatureCondition.register(modEventBus);
        ModAttributes.register(modEventBus);
        ModSounds.register(modEventBus);
        ModParticles.register(modEventBus);
        ModEffects.register(modEventBus);
        ModPotions.register(modEventBus);
        ModArmorMaterials.register(modEventBus);
        ModEntities.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        if (Feature.WEAPONS.on()) {
            PrismaticWhips.register();
            com.oculifelis.prismaticanomaly.item.FacetGear.register(modEventBus);
        }
        ModSchools.register(modEventBus);
        ModSpells.register(modEventBus);
        com.oculifelis.prismaticanomaly.spell.tertiary.TertiaryTuning.init();
        com.oculifelis.prismaticanomaly.spell.KillBurstTuning.init();
        ModLootModifiers.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        LegacyIds.register();
        if (Feature.RIFT_CREATURES.on()) com.oculifelis.prismaticanomaly.rift.PrismaticRift.init();

        modEventBus.addListener(com.oculifelis.prismaticanomaly.network.PrismaticNetwork::register);
        modEventBus.addListener(this::onEntityAttributeCreation);
        modEventBus.addListener(this::onEntityAttributeModification);
        modEventBus.addListener(this::onRegisterSpawnPlacements);
        modEventBus.addListener(this::onRegisterDataMaps);

        modContainer.registerConfig(ModConfig.Type.SERVER, PrismaticServerConfig.SPEC, "prismatic_anomaly-server.toml");
        modContainer.registerConfig(ModConfig.Type.CLIENT, PrismaticClientConfig.SPEC, "prismatic_anomaly-client.toml");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(ModEntities.CHROMATIC_ECHO.get(), com.oculifelis.prismaticanomaly.entity.spell.ChromaticEchoEntity.createAttributes().build());
        if (Feature.BOSSES.on()) {
            event.put(ModEntities.THE_CHOIR_OF_THE_RIFT.get(), TheChoirOfTheRiftEntity.createAttributes().build());
            event.put(ModEntities.THE_HYPERFOLD.get(), HyperfoldBossEntity.createAttributes().build());
            event.put(ModEntities.THE_THOUSAND_FACETS.get(), com.oculifelis.prismaticanomaly.entity.boss.TheThousandFacetsEntity.createAttributes().build());
        }
        if (Feature.RIFT_CREATURES.on()) {
            event.put(ModEntities.PRISMWEAVER_ACOLYTE.get(), PrismweaverAcolyteEntity.createAttributes().build());
            event.put(ModEntities.REFRACTED_SENTINEL.get(), RefractedSentinelEntity.createAttributes().build());
            event.put(ModEntities.LUMEN_WISP.get(), LumenWispEntity.createAttributes().build());
            event.put(ModEntities.LENS_CANTOR.get(), com.oculifelis.prismaticanomaly.entity.mob.LensCantorEntity.createAttributes().build());
            event.put(ModEntities.RIFT_TOUCHED_ACOLYTE.get(), com.oculifelis.prismaticanomaly.entity.mob.RiftTouchedAcolyteEntity.createAttributes().build());
        }
        if (Feature.BEASTS.on()) {
            event.put(ModEntities.PRISM_STAG.get(), PrismStagEntity.createAttributes().build());
            event.put(ModEntities.LANTERN_APE.get(), LanternApeEntity.createAttributes().build());
            event.put(ModEntities.LANTERN_CHEST_APE.get(), com.oculifelis.prismaticanomaly.entity.mob.LanternChestApeEntity.createAttributes().build());
            event.put(ModEntities.CREST_RAPTOR.get(), CrestRaptorEntity.createAttributes().build());
        }
    }

    /**
     * Where each creature may spawn. Biome and dark-structure spawns follow the monster rules; the spire and observatory
     * guards (sentinel and beasts) spawn in any light, but always standing on solid ground, never in mid-air.
     */
    private void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        if (Feature.RIFT_CREATURES.on()) {
            event.register(ModEntities.LUMEN_WISP.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(ModEntities.PRISMWEAVER_ACOLYTE.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(ModEntities.LENS_CANTOR.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(ModEntities.RIFT_TOUCHED_ACOLYTE.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(ModEntities.REFRACTED_SENTINEL.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
        if (Feature.BEASTS.on()) {
            event.register(ModEntities.PRISM_STAG.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(ModEntities.LANTERN_APE.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(ModEntities.LANTERN_CHEST_APE.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(ModEntities.CREST_RAPTOR.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private void onEntityAttributeModification(EntityAttributeModificationEvent event) {
        event.getTypes().forEach(type -> {
            event.add(type, ModAttributes.PRISMATIC_SPELL_POWER);
            event.add(type, ModAttributes.PRISMATIC_MAGIC_RESISTANCE);
        });
    }

    private void onRegisterDataMaps(RegisterDataMapTypesEvent event) {
        event.register(PrismaticDataMaps.BOSS_STATS);
        event.register(PrismaticDataMaps.GEAR);
        event.register(PrismaticDataMaps.ECHO_LOCKET);
        event.register(PrismaticDataMaps.FACETS_HEART);
        event.register(PrismaticDataMaps.HARDLIGHT_BAND);
        event.register(PrismaticDataMaps.ACOLYTE_VARIANTS);
    }
}
