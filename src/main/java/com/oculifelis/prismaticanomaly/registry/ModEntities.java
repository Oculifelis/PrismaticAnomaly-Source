package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.entity.spell.tertiary.*;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.entity.HyperfoldGeometry;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossDeathBurstEntity;
import com.oculifelis.prismaticanomaly.entity.boss.TheChoirOfTheRiftEntity;
import com.oculifelis.prismaticanomaly.entity.boss.HyperfoldBossEntity;
import com.oculifelis.prismaticanomaly.entity.boss.TheThousandFacetsEntity;
import com.oculifelis.prismaticanomaly.entity.spell.FacetGlassWallEntity;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShardProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShardWaveEntity;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShardsThrownEntity;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShockwaveEntity;
import com.oculifelis.prismaticanomaly.entity.mob.CrestRaptorEntity;
import com.oculifelis.prismaticanomaly.entity.mob.LanternApeEntity;
import com.oculifelis.prismaticanomaly.entity.mob.LanternChestApeEntity;
import com.oculifelis.prismaticanomaly.entity.mob.LensCantorEntity;
import com.oculifelis.prismaticanomaly.entity.mob.RiftTouchedAcolyteEntity;
import com.oculifelis.prismaticanomaly.entity.mob.LumenWispEntity;
import com.oculifelis.prismaticanomaly.entity.mob.PrismStagEntity;
import com.oculifelis.prismaticanomaly.entity.mob.PrismweaverAcolyteEntity;
import com.oculifelis.prismaticanomaly.entity.mob.RefractedSentinelEntity;
import com.oculifelis.prismaticanomaly.entity.spell.ChromaticMendingEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionAegisEntity;
import com.oculifelis.prismaticanomaly.entity.spell.HyperfoldManifestationEntity;
import com.oculifelis.prismaticanomaly.entity.spell.ChromaticEchoEntity;
import com.oculifelis.prismaticanomaly.entity.spell.ShatteredSelfEntity;
import com.oculifelis.prismaticanomaly.entity.spell.ChromaticCrucibleEntity;
import com.oculifelis.prismaticanomaly.entity.spell.GravityCarouselEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RiftJavelinProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticMoteProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.StarshardProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.SolarisPrismBeamEntity;
import com.oculifelis.prismaticanomaly.entity.spell.AstralBladeProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.IridescentTendrilsEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticAfterburnEntity;
import com.oculifelis.prismaticanomaly.entity.spell.BlinkAfterimageEntity;
import com.oculifelis.prismaticanomaly.entity.spell.ChoirSlashEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticSpellEffectEntity;
import com.oculifelis.prismaticanomaly.entity.spell.ChromaticArcstormEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticRiftEntity;
import com.oculifelis.prismaticanomaly.entity.spell.KaleidoscopeDomainEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionPrismEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticSuperclusterEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismCrushEntity;
import com.oculifelis.prismaticanomaly.entity.spell.StarlightCanopyEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionArcEntity;
import com.oculifelis.prismaticanomaly.entity.spell.SupernovaRiftEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, PrismaticAnomalyMod.MOD_ID);
    /** Entries of feature groups that are off land here. This register is never attached, so they never exist. */
    private static final DeferredRegister<EntityType<?>> OFF = DeferredRegister.create(Registries.ENTITY_TYPE, PrismaticAnomalyMod.MOD_ID);

    private static DeferredRegister<EntityType<?>> reg(Feature feature) {
        return feature.on() ? ENTITIES : OFF;
    }

    /** For types that more than one group spawns: registered while any of those groups is on. */
    private static DeferredRegister<EntityType<?>> reg(Feature first, Feature... more) {
        if (first.on()) return ENTITIES;
        for (Feature f : more) if (f.on()) return ENTITIES;
        return OFF;
    }


    public static final DeferredHolder<EntityType<?>, EntityType<PrismaticBossDeathBurstEntity>> PRISMATIC_BOSS_DEATH_BURST =
            ENTITIES.register("prismatic_boss_death_burst", () -> EntityType.Builder.<PrismaticBossDeathBurstEntity>of(PrismaticBossDeathBurstEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(10).updateInterval(20).noSave().build("prismatic_boss_death_burst"));

    public static final DeferredHolder<EntityType<?>, EntityType<PrismaticSpellEffectEntity>> PRISMATIC_SPELL_EFFECT =
            ENTITIES.register("prismatic_spell_effect", () -> EntityType.Builder.<PrismaticSpellEffectEntity>of(PrismaticSpellEffectEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).noSave().build("prismatic_spell_effect"));

    public static final DeferredHolder<EntityType<?>, EntityType<StarshardProjectile>> STARSHARD =
            ENTITIES.register("starshard", () -> EntityType.Builder.<StarshardProjectile>of(StarshardProjectile::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(64)
                    .updateInterval(2)
                    .build("starshard"));

    public static final DeferredHolder<EntityType<?>, EntityType<RiftJavelinProjectile>> RIFT_JAVELIN =
            ENTITIES.register("rift_javelin", () -> EntityType.Builder.<RiftJavelinProjectile>of(RiftJavelinProjectile::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(96)
                    .updateInterval(2)
                    .build("rift_javelin"));

    public static final DeferredHolder<EntityType<?>, EntityType<ChromaticCrucibleEntity>> CHROMATIC_CRUCIBLE =
            ENTITIES.register("chromatic_crucible", () -> EntityType.Builder.<ChromaticCrucibleEntity>of(ChromaticCrucibleEntity::new, MobCategory.MISC)
                    .sized(3.5F, 0.2F)
                    .clientTrackingRange(64)
                    .build("chromatic_crucible"));

    public static final DeferredHolder<EntityType<?>, EntityType<GravityCarouselEntity>> GRAVITY_CAROUSEL =
            ENTITIES.register("gravity_carousel", () -> EntityType.Builder.<GravityCarouselEntity>of(GravityCarouselEntity::new, MobCategory.MISC)
                    .sized(1.5F, 1.5F)
                    .clientTrackingRange(64)
                    .build("gravity_carousel"));

    public static final DeferredHolder<EntityType<?>, EntityType<PrismaticSuperclusterEntity>> PRISMATIC_SUPERCLUSTER =
            ENTITIES.register("prismatic_supercluster", () -> EntityType.Builder.<PrismaticSuperclusterEntity>of(PrismaticSuperclusterEntity::new, MobCategory.MISC)
                    .sized(4.0F, 0.5F)
                    .clientTrackingRange(64)
                    .build("prismatic_supercluster"));

    public static final DeferredHolder<EntityType<?>, EntityType<PrismCrushEntity>> PRISM_CRUSH =
            ENTITIES.register("prism_crush", () -> EntityType.Builder.<PrismCrushEntity>of(PrismCrushEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(64)
                    .build("prism_crush"));

    public static final DeferredHolder<EntityType<?>, EntityType<ChoirSlashEntity>> CHOIR_SLASH =
            ENTITIES.register("choir_slash", () -> EntityType.Builder.<ChoirSlashEntity>of(ChoirSlashEntity::new, MobCategory.MISC)
                    .sized(2.0F, 0.5F).clientTrackingRange(64).build("choir_slash"));

    public static final DeferredHolder<EntityType<?>, EntityType<SolarisPrismBeamEntity>> SOLARIS_PRISM_BEAM =
            ENTITIES.register("solaris_prism_beam", () -> EntityType.Builder.<SolarisPrismBeamEntity>of(SolarisPrismBeamEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(96).build("solaris_prism_beam"));

    public static final DeferredHolder<EntityType<?>, EntityType<StarlightCanopyEntity>> STARLIGHT_CANOPY =
            ENTITIES.register("starlight_canopy", () -> EntityType.Builder.<StarlightCanopyEntity>of(StarlightCanopyEntity::new, MobCategory.MISC)
                    .sized(4.0F, 0.5F).clientTrackingRange(96).build("starlight_canopy"));

    public static final DeferredHolder<EntityType<?>, EntityType<BlinkAfterimageEntity>> BLINK_AFTERIMAGE =
            ENTITIES.register("blink_afterimage", () -> EntityType.Builder.<BlinkAfterimageEntity>of(BlinkAfterimageEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.5F).clientTrackingRange(64).build("blink_afterimage"));

    public static final DeferredHolder<EntityType<?>, EntityType<RefractionPrismEntity>> REFRACTION_PRISM =
            ENTITIES.register("refraction_prism", () -> EntityType.Builder.<RefractionPrismEntity>of(RefractionPrismEntity::new, MobCategory.MISC)
                    .sized(0.8F, 1.2F).clientTrackingRange(128).updateInterval(1).build("refraction_prism"));

    public static final DeferredHolder<EntityType<?>, EntityType<KaleidoscopeDomainEntity>> KALEIDOSCOPE_DOMAIN =
            ENTITIES.register("kaleidoscope_domain", () -> EntityType.Builder.<KaleidoscopeDomainEntity>of(KaleidoscopeDomainEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(128).updateInterval(2).build("kaleidoscope_domain"));

    public static final DeferredHolder<EntityType<?>, EntityType<ChromaticArcstormEntity>> CHROMATIC_ARCSTORM =
            ENTITIES.register("chromatic_arcstorm", () -> EntityType.Builder.<ChromaticArcstormEntity>of(ChromaticArcstormEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(128).updateInterval(1).build("chromatic_arcstorm"));

    public static final DeferredHolder<EntityType<?>, EntityType<IridescentTendrilsEntity>> IRIDESCENT_TENDRILS =
            ENTITIES.register("iridescent_tendrils", () -> EntityType.Builder.<IridescentTendrilsEntity>of(IridescentTendrilsEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(128).updateInterval(1).build("iridescent_tendrils"));

    public static final DeferredHolder<EntityType<?>, EntityType<PrismaticAfterburnEntity>> PRISMATIC_AFTERBURN =
            ENTITIES.register("prismatic_afterburn", () -> EntityType.Builder.<PrismaticAfterburnEntity>of(PrismaticAfterburnEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.25F).clientTrackingRange(128).updateInterval(5).build("prismatic_afterburn"));

    public static final DeferredHolder<EntityType<?>, EntityType<AstralBladeProjectile>> ASTRAL_BLADE =
            ENTITIES.register("astral_blade", () -> EntityType.Builder.<AstralBladeProjectile>of(AstralBladeProjectile::new, MobCategory.MISC)
                    .sized(0.65F, 0.65F).clientTrackingRange(128).updateInterval(1).build("astral_blade"));

    public static final DeferredHolder<EntityType<?>, EntityType<RefractionArcEntity>> REFRACTION_ARC =
            ENTITIES.register("refraction_arc", () -> EntityType.Builder.<RefractionArcEntity>of(RefractionArcEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(96).build("refraction_arc"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.oculifelis.prismaticanomaly.entity.spell.ArcForkEntity>> ARC_FORK =
            ENTITIES.register("arc_fork", () -> EntityType.Builder.<com.oculifelis.prismaticanomaly.entity.spell.ArcForkEntity>of(com.oculifelis.prismaticanomaly.entity.spell.ArcForkEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(96).updateInterval(1).build("arc_fork"));

    public static final DeferredHolder<EntityType<?>, EntityType<SupernovaRiftEntity>> SUPERNOVA_RIFT =
            ENTITIES.register("supernova_rift", () -> EntityType.Builder.<SupernovaRiftEntity>of(SupernovaRiftEntity::new, MobCategory.MISC)
                    .sized(3.0F, 3.0F)
                    .clientTrackingRange(128)
                    .build("supernova_rift"));

    public static final DeferredHolder<EntityType<?>, EntityType<PrismaticRiftEntity>> PRISMATIC_RIFT =
            ENTITIES.register("prismatic_rift", () -> EntityType.Builder.<PrismaticRiftEntity>of(PrismaticRiftEntity::new, MobCategory.MISC)
                    .sized(4.0F, 1.0F).clientTrackingRange(16).updateInterval(2).fireImmune()
                    .build("prismatic_rift"));

    public static final DeferredHolder<EntityType<?>, EntityType<RefractedSentinelEntity>> REFRACTED_SENTINEL =
            reg(Feature.RIFT_CREATURES).register("refracted_sentinel", () -> EntityType.Builder.<RefractedSentinelEntity>of(RefractedSentinelEntity::new, MobCategory.MONSTER)
                    .sized(0.85F, 2.3F).clientTrackingRange(64).build("refracted_sentinel"));

    public static final DeferredHolder<EntityType<?>, EntityType<LumenWispEntity>> LUMEN_WISP =
            reg(Feature.RIFT_CREATURES).register("lumen_wisp", () -> EntityType.Builder.<LumenWispEntity>of(LumenWispEntity::new, MobCategory.MONSTER)
                    .sized(0.55F, 0.75F).clientTrackingRange(64).build("lumen_wisp"));

    public static final DeferredHolder<EntityType<?>, EntityType<PrismStagEntity>> PRISM_STAG =
            reg(Feature.BEASTS).register("prism_stag", () -> EntityType.Builder.<PrismStagEntity>of(PrismStagEntity::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.9F).clientTrackingRange(64).build("prism_stag"));

    public static final DeferredHolder<EntityType<?>, EntityType<LanternApeEntity>> LANTERN_APE =
            reg(Feature.BEASTS).register("lantern_ape", () -> EntityType.Builder.<LanternApeEntity>of(LanternApeEntity::new, MobCategory.MONSTER)
                    .sized(1.1F, 1.75F).clientTrackingRange(64).build("lantern_ape"));

    public static final DeferredHolder<EntityType<?>, EntityType<LanternChestApeEntity>> LANTERN_CHEST_APE =
            reg(Feature.BEASTS).register("lantern_chest_ape", () -> EntityType.Builder.<LanternChestApeEntity>of(LanternChestApeEntity::new, MobCategory.MONSTER)
                    .sized(1.3F, 3.5F).eyeHeight(3.0F).clientTrackingRange(64).build("lantern_chest_ape"));

    public static final DeferredHolder<EntityType<?>, EntityType<CrestRaptorEntity>> CREST_RAPTOR =
            reg(Feature.BEASTS).register("crest_raptor", () -> EntityType.Builder.<CrestRaptorEntity>of(CrestRaptorEntity::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.5F).clientTrackingRange(64).build("crest_raptor"));

    public static final DeferredHolder<EntityType<?>, EntityType<PrismweaverAcolyteEntity>> PRISMWEAVER_ACOLYTE =
            reg(Feature.RIFT_CREATURES).register("prismweaver_acolyte", () -> EntityType.Builder.<PrismweaverAcolyteEntity>of(PrismweaverAcolyteEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(64).build("prismweaver_acolyte"));

    public static final DeferredHolder<EntityType<?>, EntityType<LensCantorEntity>> LENS_CANTOR =
            reg(Feature.RIFT_CREATURES).register("lens_cantor", () -> EntityType.Builder.<LensCantorEntity>of(LensCantorEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.4F).eyeHeight(2.0F).clientTrackingRange(64).build("lens_cantor"));

    public static final DeferredHolder<EntityType<?>, EntityType<RiftTouchedAcolyteEntity>> RIFT_TOUCHED_ACOLYTE =
            reg(Feature.RIFT_CREATURES).register("rift_touched_acolyte", () -> EntityType.Builder.<RiftTouchedAcolyteEntity>of(RiftTouchedAcolyteEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.0F).clientTrackingRange(64).build("rift_touched_acolyte"));

    public static final DeferredHolder<EntityType<?>, EntityType<ChromaticMendingEntity>> CHROMATIC_MENDING =
            reg(Feature.DEFENSE_SPELLS).register("chromatic_mending", () -> EntityType.Builder.<ChromaticMendingEntity>of(ChromaticMendingEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(96).build("chromatic_mending"));

    public static final DeferredHolder<EntityType<?>, EntityType<RefractionAegisEntity>> REFRACTION_AEGIS =
            // Refracted Sentinels (rift creatures) raise the same barrier.
            reg(Feature.DEFENSE_SPELLS, Feature.RIFT_CREATURES).register("refraction_aegis", () -> EntityType.Builder.<RefractionAegisEntity>of(RefractionAegisEntity::new, MobCategory.MISC)
                    .sized(2.5F, 3.0F).clientTrackingRange(96).build("refraction_aegis"));

    public static final DeferredHolder<EntityType<?>, EntityType<HyperfoldBossEntity>> THE_HYPERFOLD =
            reg(Feature.BOSSES).register("the_hyperfold", () -> EntityType.Builder.<HyperfoldBossEntity>of(HyperfoldBossEntity::new, MobCategory.MONSTER)
                    .sized(HyperfoldGeometry.diameter(HyperfoldGeometry.BOSS_SCALE), HyperfoldGeometry.height(HyperfoldGeometry.BOSS_SCALE))
                    .clientTrackingRange(128).build("the_hyperfold"));

    public static final DeferredHolder<EntityType<?>, EntityType<HyperfoldManifestationEntity>> HYPERFOLD_MANIFESTATION =
            ENTITIES.register("hyperfold_manifestation", () -> EntityType.Builder.<HyperfoldManifestationEntity>of(HyperfoldManifestationEntity::new, MobCategory.MISC)
                    .sized(HyperfoldGeometry.diameter(HyperfoldGeometry.AVATAR_SCALE), HyperfoldGeometry.height(HyperfoldGeometry.AVATAR_SCALE))
                    .clientTrackingRange(128).updateInterval(1).build("hyperfold_manifestation"));

    public static final DeferredHolder<EntityType<?>, EntityType<ShatteredSelfEntity>> SHATTERED_SELF =
            ENTITIES.register("shattered_self", () -> EntityType.Builder.<ShatteredSelfEntity>of(ShatteredSelfEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(64).updateInterval(1).noSave().noSummon().build("shattered_self"));

    public static final DeferredHolder<EntityType<?>, EntityType<ChromaticEchoEntity>> CHROMATIC_ECHO =
            ENTITIES.register("chromatic_echo", () -> EntityType.Builder.<ChromaticEchoEntity>of(ChromaticEchoEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).clientTrackingRange(64).updateInterval(1).build("chromatic_echo"));

    public static final DeferredHolder<EntityType<?>, EntityType<TheChoirOfTheRiftEntity>> THE_CHOIR_OF_THE_RIFT =
            reg(Feature.BOSSES).register("the_choir_of_the_rift", () -> EntityType.Builder.<TheChoirOfTheRiftEntity>of(TheChoirOfTheRiftEntity::new, MobCategory.MONSTER)
                    .sized(1.8F, 3.2F)
                    .fireImmune()
                    .clientTrackingRange(96)
                    .build("the_choir_of_the_rift"));

    /** The third rift boss: a storm of glass shards around one heart gem, a giant in phase 3. The hitbox grows per phase. */
    public static final DeferredHolder<EntityType<?>, EntityType<TheThousandFacetsEntity>> THE_THOUSAND_FACETS =
            reg(Feature.BOSSES).register("the_thousand_facets", () -> EntityType.Builder.<TheThousandFacetsEntity>of(TheThousandFacetsEntity::new, MobCategory.MONSTER)
                    .sized(3.0F, 3.0F)
                    .fireImmune()
                    .clientTrackingRange(128)
                    .build("the_thousand_facets"));

    // The Thousand Facets' attacks and drops.
    public static final DeferredHolder<EntityType<?>, EntityType<FacetShardProjectile>> FACET_SHARD =
            // Also the Facet Gauntlets' finishing punch (weapons).
            reg(Feature.BOSSES, Feature.WEAPONS).register("facet_shard", () -> EntityType.Builder.<FacetShardProjectile>of(FacetShardProjectile::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(96).updateInterval(1).noSave().noSummon().build("facet_shard"));
    public static final DeferredHolder<EntityType<?>, EntityType<FacetGlassWallEntity>> FACET_GLASS_WALL =
            reg(Feature.BOSSES).register("facet_glass_wall", () -> EntityType.Builder.<FacetGlassWallEntity>of(FacetGlassWallEntity::new, MobCategory.MISC)
                    .sized(1.0F, 3.0F).clientTrackingRange(96).updateInterval(20).noSave().noSummon().build("facet_glass_wall"));
    public static final DeferredHolder<EntityType<?>, EntityType<FacetShardWaveEntity>> FACET_SHARD_WAVE =
            reg(Feature.BOSSES).register("facet_shard_wave", () -> EntityType.Builder.<FacetShardWaveEntity>of(FacetShardWaveEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(96).updateInterval(1).noSave().noSummon().build("facet_shard_wave"));
    public static final DeferredHolder<EntityType<?>, EntityType<FacetShockwaveEntity>> FACET_SHOCKWAVE =
            reg(Feature.BOSSES).register("facet_shockwave", () -> EntityType.Builder.<FacetShockwaveEntity>of(FacetShockwaveEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(96).updateInterval(1).noSave().noSummon().build("facet_shockwave"));
    public static final DeferredHolder<EntityType<?>, EntityType<FacetShardsThrownEntity>> FACET_SHARDS_THROWN =
            reg(Feature.WEAPONS).register("facet_shards", () -> EntityType.Builder.<FacetShardsThrownEntity>of(FacetShardsThrownEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(64).updateInterval(1).build("facet_shards"));

    /** Enemy-only shots (energy ball and burst bolts). */
    public static final DeferredHolder<EntityType<?>, EntityType<PrismaticMoteProjectile>> PRISMATIC_MOTE =
            ENTITIES.register("prismatic_mote", () -> EntityType.Builder.<PrismaticMoteProjectile>of(PrismaticMoteProjectile::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F).clientTrackingRange(64).updateInterval(1).build("prismatic_mote"));


    // Tertiary ring spell effects: client-tracked, never saved or summoned.
    public static final DeferredHolder<EntityType<?>, EntityType<SwordMeridianEntity>> SWORD_MERIDIAN =
            reg(Feature.TERTIARY_SPELLS).register("sword_meridian", () -> EntityType.Builder.<SwordMeridianEntity>of(SwordMeridianEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("sword_meridian"));
    public static final DeferredHolder<EntityType<?>, EntityType<BlackSunApertureEntity>> BLACK_SUN_APERTURE =
            reg(Feature.TERTIARY_SPELLS).register("black_sun_aperture", () -> EntityType.Builder.<BlackSunApertureEntity>of(BlackSunApertureEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("black_sun_aperture"));
    public static final DeferredHolder<EntityType<?>, EntityType<SpectralGyreEntity>> SPECTRAL_GYRE =
            reg(Feature.TERTIARY_SPELLS).register("spectral_gyre", () -> EntityType.Builder.<SpectralGyreEntity>of(SpectralGyreEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("spectral_gyre"));
    public static final DeferredHolder<EntityType<?>, EntityType<HardlightColossusEntity>> HARDLIGHT_COLOSSUS =
            reg(Feature.TERTIARY_SPELLS).register("hardlight_colossus", () -> EntityType.Builder.<HardlightColossusEntity>of(HardlightColossusEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("hardlight_colossus"));
    public static final DeferredHolder<EntityType<?>, EntityType<GalleryMirrorEntity>> GALLERY_MIRROR =
            reg(Feature.TERTIARY_SPELLS).register("gallery_mirror", () -> EntityType.Builder.<GalleryMirrorEntity>of(GalleryMirrorEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("gallery_mirror"));
    public static final DeferredHolder<EntityType<?>, EntityType<RefractionLoomEntity>> REFRACTION_LOOM =
            reg(Feature.TERTIARY_SPELLS).register("refraction_loom", () -> EntityType.Builder.<RefractionLoomEntity>of(RefractionLoomEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("refraction_loom"));
    public static final DeferredHolder<EntityType<?>, EntityType<SpireBloomEntity>> SPIRE_BLOOM =
            reg(Feature.TERTIARY_SPELLS).register("spire_bloom", () -> EntityType.Builder.<SpireBloomEntity>of(SpireBloomEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("spire_bloom"));
    public static final DeferredHolder<EntityType<?>, EntityType<CometDiveEntity>> COMET_DIVE =
            reg(Feature.TERTIARY_SPELLS).register("comet_dive", () -> EntityType.Builder.<CometDiveEntity>of(CometDiveEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("comet_dive"));
    public static final DeferredHolder<EntityType<?>, EntityType<FieldOfEyesEntity>> FIELD_OF_EYES =
            reg(Feature.TERTIARY_SPELLS).register("field_of_eyes", () -> EntityType.Builder.<FieldOfEyesEntity>of(FieldOfEyesEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("field_of_eyes"));
    public static final DeferredHolder<EntityType<?>, EntityType<SanctumSigilEntity>> SANCTUM_SIGIL =
            reg(Feature.DEFENSE_SPELLS).register("sanctum_sigil", () -> EntityType.Builder.<SanctumSigilEntity>of(SanctumSigilEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(128).updateInterval(1).noSave().noSummon().build("sanctum_sigil"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }

    private ModEntities() {}
}
