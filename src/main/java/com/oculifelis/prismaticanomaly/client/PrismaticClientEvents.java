package com.oculifelis.prismaticanomaly.client;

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
import com.oculifelis.prismaticanomaly.client.renderer.WardenBeastRenderer;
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
        event.enqueueWork(() -> {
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
    }

    /** The rift night sky and the boss bars read their looks from client resources, so resource packs can retune them. */
    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) PrismaticRiftSky::reload);
        event.registerReloadListener((ResourceManagerReloadListener) com.oculifelis.prismaticanomaly.client.gui.PrismaticBossBars::load);
        event.registerReloadListener((ResourceManagerReloadListener) com.oculifelis.prismaticanomaly.client.circle.SpellCircleCatalogue::load);
    }

    /** The Tesseract Catalyst is drawn in code as a turning four-dimensional cube; the Folded Sphere turns its shells; the Spectrum Longbow draws its string. */
    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private TesseractCatalystRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new TesseractCatalystRenderer();
                }
                return renderer;
            }
        }, ModItems.TESSERACT_CATALYST.get());
        event.registerItem(new SpearArmPose(), ModItems.REFRACTED_SPEAR.get());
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
        event.registerItem(new IClientItemExtensions() {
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
        PrismaticWhipStyles.register();
        event.registerEntityRenderer(ModEntities.THE_CHOIR_OF_THE_RIFT.get(), TheChoirOfTheRiftRenderer::new);
        event.registerEntityRenderer(ModEntities.PRISMATIC_SPELL_EFFECT.get(), PrismaticSpellEffectRenderer::new);
        event.registerEntityRenderer(ModEntities.PRISMATIC_BOSS_DEATH_BURST.get(), PrismaticBossDeathBurstRenderer::new);
        event.registerEntityRenderer(ModEntities.STARSHARD.get(), StarshardRenderer::new);
        event.registerEntityRenderer(ModEntities.RIFT_JAVELIN.get(), RiftJavelinRenderer::new);
        event.registerEntityRenderer(ModEntities.CHROMATIC_CRUCIBLE.get(), ChromaticCrucibleRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAVITY_CAROUSEL.get(), GravityCarouselRenderer::new);
        event.registerEntityRenderer(ModEntities.PRISMATIC_SUPERCLUSTER.get(), PrismaticSuperclusterRenderer::new);
        event.registerEntityRenderer(ModEntities.PRISM_CRUSH.get(), PrismCrushRenderer::new);
        event.registerEntityRenderer(ModEntities.SHATTERED_SELF.get(), ShatteredSelfRenderer::new);
        event.registerEntityRenderer(ModEntities.CHOIR_SLASH.get(), ChoirSlashRenderer::new);
        event.registerEntityRenderer(ModEntities.SOLARIS_PRISM_BEAM.get(), SolarisPrismBeamRenderer::new);
        event.registerEntityRenderer(ModEntities.STARLIGHT_CANOPY.get(), StarlightCanopyRenderer::new);
        event.registerEntityRenderer(ModEntities.BLINK_AFTERIMAGE.get(), BlinkAfterimageRenderer::new);
        event.registerEntityRenderer(ModEntities.PRISMWEAVER_ACOLYTE.get(), PrismweaverAcolyteRenderer::new);
        event.registerEntityRenderer(ModEntities.REFRACTED_SENTINEL.get(), RefractedSentinelRenderer::new);
        event.registerEntityRenderer(ModEntities.LUMEN_WISP.get(), LumenWispRenderer::new);
        event.registerEntityRenderer(ModEntities.PRISM_STAG.get(), ctx -> new WardenBeastRenderer<>(ctx, 0.6F));
        event.registerEntityRenderer(ModEntities.LANTERN_APE.get(), ctx -> new WardenBeastRenderer<>(ctx, 0.7F));
        event.registerEntityRenderer(ModEntities.CREST_RAPTOR.get(), ctx -> new WardenBeastRenderer<>(ctx, 0.5F));
        event.registerEntityRenderer(ModEntities.CHROMATIC_MENDING.get(), ChromaticMendingRenderer::new);
        event.registerEntityRenderer(ModEntities.REFRACTION_AEGIS.get(), RefractionAegisRenderer::new);
        event.registerEntityRenderer(ModEntities.THE_HYPERFOLD.get(), HyperfoldBossRenderer::new);
        event.registerEntityRenderer(ModEntities.HYPERFOLD_MANIFESTATION.get(), HyperfoldManifestationRenderer::new);
        event.registerEntityRenderer(ModEntities.CHROMATIC_ECHO.get(), com.oculifelis.prismaticanomaly.client.renderer.ChromaticEchoRenderer::new);
        event.registerEntityRenderer(ModEntities.REFRACTION_PRISM.get(), RefractionPrismRenderer::new);
        event.registerEntityRenderer(ModEntities.KALEIDOSCOPE_DOMAIN.get(), KaleidoscopeDomainRenderer::new);
        event.registerEntityRenderer(ModEntities.CHROMATIC_ARCSTORM.get(), ChromaticArcstormRenderer::new);
        event.registerEntityRenderer(ModEntities.IRIDESCENT_TENDRILS.get(), IridescentTendrilsRenderer::new);
        event.registerEntityRenderer(ModEntities.PRISMATIC_AFTERBURN.get(), PrismaticAfterburnRenderer::new);
        event.registerEntityRenderer(ModEntities.ASTRAL_BLADE.get(), AstralBladeRenderer::new);
        event.registerEntityRenderer(ModEntities.REFRACTION_ARC.get(), RefractionArcRenderer::new);
        event.registerEntityRenderer(ModEntities.ARC_FORK.get(), com.oculifelis.prismaticanomaly.client.renderer.ArcForkRenderer::new);
        event.registerEntityRenderer(ModEntities.SUPERNOVA_RIFT.get(), SupernovaRiftRenderer::new);
        event.registerEntityRenderer(ModEntities.PRISMATIC_RIFT.get(), PrismaticRiftRenderer::new);
        event.registerEntityRenderer(ModEntities.SWORD_MERIDIAN.get(), SwordMeridianRenderer::new);
        event.registerEntityRenderer(ModEntities.BLACK_SUN_APERTURE.get(), BlackSunApertureRenderer::new);
        event.registerEntityRenderer(ModEntities.SPECTRAL_GYRE.get(), SpectralGyreRenderer::new);
        event.registerEntityRenderer(ModEntities.HARDLIGHT_COLOSSUS.get(), HardlightColossusRenderer::new);
        event.registerEntityRenderer(ModEntities.GALLERY_MIRROR.get(), GalleryMirrorRenderer::new);
        event.registerEntityRenderer(ModEntities.REFRACTION_LOOM.get(), RefractionLoomRenderer::new);
        event.registerEntityRenderer(ModEntities.SPIRE_BLOOM.get(), SpireBloomRenderer::new);
        event.registerEntityRenderer(ModEntities.COMET_DIVE.get(), CometDiveRenderer::new);
        event.registerEntityRenderer(ModEntities.FIELD_OF_EYES.get(), FieldOfEyesRenderer::new);
        event.registerEntityRenderer(ModEntities.THE_THOUSAND_FACETS.get(), TheThousandFacetsRenderer::new);
        event.registerEntityRenderer(ModEntities.FACET_SHARD.get(), FacetEntityRenderers.Shard::new);
        event.registerEntityRenderer(ModEntities.FACET_GLASS_WALL.get(), FacetEntityRenderers.Wall::new);
        event.registerEntityRenderer(ModEntities.FACET_SHARD_WAVE.get(), FacetEntityRenderers.Wave::new);
        event.registerEntityRenderer(ModEntities.FACET_SHOCKWAVE.get(), FacetEntityRenderers.Shockwave::new);
        event.registerEntityRenderer(ModEntities.FACET_SHARDS_THROWN.get(),
                context -> new com.fundamentum.thrown.ThrownWeaponRenderer<>(context, "tumble", 42F));
        event.registerEntityRenderer(ModEntities.SANCTUM_SIGIL.get(), SanctumSigilRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.AURORA_BRAZIER.get(), AuroraBrazierRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.STAR_SPARK.get(), PrismaticGlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.NEON_RUNE.get(), PrismaticGlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.PRISMATIC_EYE.get(), PrismaticGlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.VOID_WISP.get(), PrismaticGlowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.RAINBOW_SPARK.get(), RainbowSparkParticle.Provider::new);
        event.registerSpriteSet(ModParticles.ARC_KILL_FLASH.get(), s -> new com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Provider(s, com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Kind.FLASH));
        event.registerSpriteSet(ModParticles.ARC_KILL_SPARK.get(), s -> new com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Provider(s, com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Kind.SPARK));
        event.registerSpriteSet(ModParticles.ARC_KILL_FACET.get(), s -> new com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Provider(s, com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Kind.FACET));
        event.registerSpriteSet(ModParticles.ARC_FORK_HIT.get(), s -> new com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Provider(s, com.oculifelis.prismaticanomaly.client.particle.KillBurstParticle.Kind.HIT));
    }

    private PrismaticClientEvents() {}
}
