package com.oculifelis.prismaticanomaly.client;

import com.oculifelis.prismaticanomaly.config.Feature;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.particle.PrismaticGlowParticle;
import com.oculifelis.prismaticanomaly.client.particle.RainbowSparkParticle;
import com.oculifelis.prismaticanomaly.client.renderer.TheThousandFacetsRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.FacetEntityRenderers;
import com.oculifelis.prismaticanomaly.client.renderer.SolarisPrismBeamRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.SwordMeridianRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.BlackSunApertureRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.SpectralGyreRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.HardlightColossusRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.GalleryMirrorRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.RefractionLoomRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.SpireBloomRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.CometDiveRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.FieldOfEyesRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.SanctumSigilRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.AstralBladeRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.HyperfoldManifestationRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.HyperfoldBossRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.IridescentTendrilsRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticAfterburnRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.ChromaticCrucibleRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.BlinkAfterimageRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.TheChoirOfTheRiftRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.ChoirSlashRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticSpellEffectRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticBossDeathBurstRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticRiftRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.ChromaticArcstormRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.ChromaticMendingRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.LumenWispRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.PrismweaverAcolyteRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.RefractedSentinelRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.RefractionAegisRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.KaleidoscopeDomainRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.RefractionPrismRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.GravityCarouselRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticSuperclusterRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.PrismCrushRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticWhipStyles;
import com.oculifelis.prismaticanomaly.client.renderer.ShatteredSelfRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.RefractionArcRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.RiftJavelinRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.StarlightCanopyRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.StarshardRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.SupernovaRiftRenderer;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.TesseractCatalystRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.FoldedCoreRenderer;
import com.oculifelis.prismaticanomaly.client.renderer.SpectrumLongbowRenderer;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import com.oculifelis.prismaticanomaly.client.renderer.AuroraBrazierRenderer;
import com.oculifelis.prismaticanomaly.registry.ModBlockEntities;

import java.io.IOException;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PrismaticClientEvents {
    /** The Spectrum Longbow draws through the same pull frames as the vanilla bow. */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (Feature.WEAPONS.on()) event.enqueueWork(() -> {
            ItemProperties.register(ModItems.SPECTRUM_LONGBOW.get(), ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) ->
                    entity == null || entity.getUseItem() != stack ? 0.0F : (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20.0F);
            ItemProperties.register(ModItems.SPECTRUM_LONGBOW.get(), ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) ->
                    entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
        });
    }
    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), PrismaticAnomalyMod.id("prismatic_rift"), DefaultVertexFormat.POSITION_TEX_COLOR),
                PrismaticShaders::setRiftShader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), PrismaticAnomalyMod.id("prismatic_beam"), DefaultVertexFormat.POSITION_TEX_COLOR),
                PrismaticShaders::setBeamShader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), PrismaticAnomalyMod.id("prismatic_singularity"), DefaultVertexFormat.POSITION_TEX_COLOR),
                PrismaticShaders::setSingularityShader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), PrismaticAnomalyMod.id("prismatic_afterburn"), DefaultVertexFormat.POSITION_TEX_COLOR),
                PrismaticShaders::setAfterburnShader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), PrismaticAnomalyMod.id("prismatic_hyperfold"), DefaultVertexFormat.POSITION_TEX_COLOR),
                PrismaticShaders::setHyperfoldShader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), PrismaticAnomalyMod.id("prismatic_bow_string"), DefaultVertexFormat.POSITION_TEX_COLOR),
                PrismaticShaders::setBowStringShader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), PrismaticAnomalyMod.id("prismatic_sky"), DefaultVertexFormat.POSITION),
                PrismaticRiftSky::setShader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), PrismaticAnomalyMod.id("prismatic_facets_sky"), DefaultVertexFormat.POSITION),
                FacetsSky::setShader
        );
    }

    /** The rift night sky and the boss bars read their looks from client resources, so resource packs can retune them. */
    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) PrismaticRiftSky::reload);
        event.registerReloadListener((ResourceManagerReloadListener) FacetsSky::reload);
        event.registerReloadListener((ResourceManagerReloadListener) com.oculifelis.prismaticanomaly.client.model.KitModel::clear);
        event.registerReloadListener((ResourceManagerReloadListener) com.oculifelis.prismaticanomaly.client.gui.PrismaticBossBars::load);
        event.registerReloadListener((ResourceManagerReloadListener) com.oculifelis.prismaticanomaly.client.circle.SpellCircleCatalogue::load);
    }

    /** The Tesseract Catalyst is drawn in code as a turning four-dimensional cube; the Folded Sphere turns its shells; the Spectrum Longbow draws its string. */
    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        if (Feature.ACCESSORIES.on()) event.registerItem(new IClientItemExtensions() {
            private TesseractCatalystRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new TesseractCatalystRenderer();
                }
                return renderer;
            }
        }, ModItems.TESSERACT_CATALYST.get());
        if (Feature.WEAPONS.on()) event.registerItem(new SpearArmPose(), ModItems.REFRACTED_SPEAR.get());
        event.registerItem(new IClientItemExtensions() {
            private FoldedCoreRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new FoldedCoreRenderer();
                }
                return renderer;
            }
        }, ModItems.FOLDED_CORE.get());
        if (Feature.WEAPONS.on()) event.registerItem(new IClientItemExtensions() {
            private SpectrumLongbowRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new SpectrumLongbowRenderer();
                }
                return renderer;
            }

            /** While drawn, the off arm reaches for the string's nock instead of vanilla's fixed bow pose. */
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                if (entity.isUsingItem() && entity.getUsedItemHand() == hand && entity.getUseItemRemainingTicks() > 0) {
                    return LongbowArmPose.get();
                }
                return null;
            }
        }, ModItems.SPECTRUM_LONGBOW.get());
    }

    /** The Spectrum Longbow keeps its json limbs and pull overrides but renders through its own renderer, which adds the string. */
    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        event.getModels().computeIfPresent(SpectrumLongbowRenderer.MODEL, (id, model) -> new SpectrumLongbowRenderer.Model(model));
    }

    /** The Folded Sphere's heart and two shells are baked as separate models so its renderer can turn the shells. */
    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(FoldedCoreRenderer.HEART);
        event.register(FoldedCoreRenderer.OUTER);
        event.register(FoldedCoreRenderer.INNER);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        if (Feature.WEAPONS.on()) PrismaticWhipStyles.register();
        entity(event, ModEntities.THE_CHOIR_OF_THE_RIFT, TheChoirOfTheRiftRenderer::new);
        entity(event, ModEntities.PRISMATIC_SPELL_EFFECT, PrismaticSpellEffectRenderer::new);
        entity(event, ModEntities.PRISMATIC_BOSS_DEATH_BURST, PrismaticBossDeathBurstRenderer::new);
        entity(event, ModEntities.STARSHARD, StarshardRenderer::new);
        entity(event, ModEntities.RIFT_JAVELIN, RiftJavelinRenderer::new);
        entity(event, ModEntities.CHROMATIC_CRUCIBLE, ChromaticCrucibleRenderer::new);
        entity(event, ModEntities.GRAVITY_CAROUSEL, GravityCarouselRenderer::new);
        entity(event, ModEntities.PRISMATIC_SUPERCLUSTER, PrismaticSuperclusterRenderer::new);
        entity(event, ModEntities.PRISM_CRUSH, PrismCrushRenderer::new);
        entity(event, ModEntities.SHATTERED_SELF, ShatteredSelfRenderer::new);
        entity(event, ModEntities.CHOIR_SLASH, ChoirSlashRenderer::new);
        entity(event, ModEntities.SOLARIS_PRISM_BEAM, SolarisPrismBeamRenderer::new);
        entity(event, ModEntities.STARLIGHT_CANOPY, StarlightCanopyRenderer::new);
        entity(event, ModEntities.BLINK_AFTERIMAGE, BlinkAfterimageRenderer::new);
        entity(event, ModEntities.PRISMWEAVER_ACOLYTE, PrismweaverAcolyteRenderer::new);
        entity(event, ModEntities.REFRACTED_SENTINEL, RefractedSentinelRenderer::new);
        entity(event, ModEntities.LUMEN_WISP, LumenWispRenderer::new);
        entity(event, ModEntities.LENS_CANTOR, com.oculifelis.prismaticanomaly.client.renderer.LensCantorRenderer::new);
        entity(event, ModEntities.RIFT_TOUCHED_ACOLYTE, com.oculifelis.prismaticanomaly.client.renderer.RiftTouchedAcolyteRenderer::new);
        entity(event, ModEntities.PRISM_STAG, com.oculifelis.prismaticanomaly.client.renderer.PrismStagRenderer::new);
        entity(event, ModEntities.LANTERN_APE, com.oculifelis.prismaticanomaly.client.renderer.LanternApeRenderer::new);
        entity(event, ModEntities.LANTERN_CHEST_APE, com.oculifelis.prismaticanomaly.client.renderer.LanternChestApeRenderer::new);
        entity(event, ModEntities.CREST_RAPTOR, com.oculifelis.prismaticanomaly.client.renderer.CrestRaptorRenderer::new);
        entity(event, ModEntities.CHROMATIC_MENDING, ChromaticMendingRenderer::new);
        entity(event, ModEntities.REFRACTION_AEGIS, RefractionAegisRenderer::new);
        entity(event, ModEntities.THE_HYPERFOLD, HyperfoldBossRenderer::new);
        entity(event, ModEntities.HYPERFOLD_MANIFESTATION, HyperfoldManifestationRenderer::new);
        entity(event, ModEntities.CHROMATIC_ECHO, com.oculifelis.prismaticanomaly.client.renderer.ChromaticEchoRenderer::new);
        entity(event, ModEntities.REFRACTION_PRISM, RefractionPrismRenderer::new);
        entity(event, ModEntities.KALEIDOSCOPE_DOMAIN, KaleidoscopeDomainRenderer::new);
        entity(event, ModEntities.CHROMATIC_ARCSTORM, ChromaticArcstormRenderer::new);
        entity(event, ModEntities.IRIDESCENT_TENDRILS, IridescentTendrilsRenderer::new);
        entity(event, ModEntities.PRISMATIC_AFTERBURN, PrismaticAfterburnRenderer::new);
        entity(event, ModEntities.ASTRAL_BLADE, AstralBladeRenderer::new);
        entity(event, ModEntities.REFRACTION_ARC, RefractionArcRenderer::new);
        entity(event, ModEntities.ARC_FORK, com.oculifelis.prismaticanomaly.client.renderer.ArcForkRenderer::new);
        entity(event, ModEntities.SUPERNOVA_RIFT, SupernovaRiftRenderer::new);
        entity(event, ModEntities.PRISMATIC_RIFT, PrismaticRiftRenderer::new);
        entity(event, ModEntities.SWORD_MERIDIAN, SwordMeridianRenderer::new);
        entity(event, ModEntities.BLACK_SUN_APERTURE, BlackSunApertureRenderer::new);
        entity(event, ModEntities.SPECTRAL_GYRE, SpectralGyreRenderer::new);
        entity(event, ModEntities.HARDLIGHT_COLOSSUS, HardlightColossusRenderer::new);
        entity(event, ModEntities.GALLERY_MIRROR, GalleryMirrorRenderer::new);
        entity(event, ModEntities.REFRACTION_LOOM, RefractionLoomRenderer::new);
        entity(event, ModEntities.SPIRE_BLOOM, SpireBloomRenderer::new);
        entity(event, ModEntities.COMET_DIVE, CometDiveRenderer::new);
        entity(event, ModEntities.FIELD_OF_EYES, FieldOfEyesRenderer::new);
        entity(event, ModEntities.THE_THOUSAND_FACETS, TheThousandFacetsRenderer::new);
        entity(event, ModEntities.FACET_SHARD, FacetEntityRenderers.Shard::new);
        entity(event, ModEntities.FACET_GLASS_WALL, FacetEntityRenderers.Wall::new);
        entity(event, ModEntities.FACET_SHARD_WAVE, FacetEntityRenderers.Wave::new);
        entity(event, ModEntities.FACET_SHOCKWAVE, FacetEntityRenderers.Shockwave::new);
        entity(event, ModEntities.FACET_SHARDS_THROWN,
                context -> new com.fundamentum.thrown.ThrownWeaponRenderer<>(context, "tumble", 42F));
        entity(event, ModEntities.SANCTUM_SIGIL, SanctumSigilRenderer::new);
        if (Feature.MACHINES.on()) event.registerBlockEntityRenderer(ModBlockEntities.AURORA_BRAZIER.get(), AuroraBrazierRenderer::new);
    }

    /** Entities of a switched-off feature group are never registered, so they get no renderer either. */
    private static <T extends Entity> void entity(EntityRenderersEvent.RegisterRenderers event,
            DeferredHolder<EntityType<?>, EntityType<T>> type, EntityRendererProvider<T> provider) {
        if (type.isBound()) event.registerEntityRenderer(type.get(), provider);
    }

    @SubscribeEvent
    public static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.STAR_SPARK.get(), PrismaticGlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.NEON_RUNE.get(), PrismaticGlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.PRISMATIC_EYE.get(), PrismaticGlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.VOID_WISP.get(), PrismaticGlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.RAINBOW_SPARK.get(), RainbowSparkParticle.Provider::new);
        event.registerSpriteSet(ModParticles.LASH_RUNE.get(), com.oculifelis.prismaticanomaly.client.particle.LashRuneParticle.Provider::new);
        event.registerSpriteSet(ModParticles.ARC_KILL_FLASH.get(), s -> new com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Provider(s, com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Kind.FLASH));
        event.registerSpriteSet(ModParticles.ARC_KILL_SPARK.get(), s -> new com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Provider(s, com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Kind.SPARK));
        event.registerSpriteSet(ModParticles.ARC_KILL_FACET.get(), s -> new com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Provider(s, com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Kind.FACET));
        event.registerSpriteSet(ModParticles.ARC_FORK_HIT.get(), s -> new com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Provider(s, com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Kind.HIT));
    }

    private PrismaticClientEvents() {}
}
