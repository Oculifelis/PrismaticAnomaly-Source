package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.model.TheChoirOfTheRiftModel;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.boss.TheChoirOfTheRiftEntity;
import com.oculifelis.prismaticanomaly.entity.boss.BossDeathStyle;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.Color;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * The seraph's effects ride its bones: a pulsing bloom on the eye, a ring of light along the halo, a faint glow round
 * the wheel, and sparks shed from the wing tips and tail. In the last phase lightning crackles round the eye.
 *
 * <p>When it is summoned a rift tears open first: a hairline slit splits the air, widens into layered spectral rims
 * round a swirling void, the seraph grows out of it, and the rift seals behind it. The fight's night sky is
 * {@link com.oculifelis.prismaticanomaly.client.PrismaticRiftSky}, not a per-frame tint.
 */
public class TheChoirOfTheRiftRenderer extends GeoEntityRenderer<TheChoirOfTheRiftEntity> {
    private static final String[] TRACKED = {"fx_core", "halo", "halo_wheel", "tail3",
            "wing_u_l_tip", "wing_u_r_tip", "wing_m_l_tip", "wing_m_r_tip", "wing_l_l_tip", "wing_l_r_tip"};
    private static final String[] SPARK_BONES = {"wing_u_l_tip", "wing_u_r_tip", "wing_m_l_tip", "wing_m_r_tip",
            "wing_l_l_tip", "wing_l_r_tip", "tail3"};

    private static final ResourceLocation WHITE = PrismaticAnomalyMod.id("textures/fx/white.png");

    private final Map<TheChoirOfTheRiftEntity, Integer> lastSparkTick = new WeakHashMap<>();
    private final Map<TheChoirOfTheRiftEntity, Vec3> eyeCache = new WeakHashMap<>();

    public TheChoirOfTheRiftRenderer(EntityRendererProvider.Context context) {
        super(context, new TheChoirOfTheRiftModel());
        this.addRenderLayer(new FadingGlow(this));
        this.shadowRadius = 1.4F;
    }

    @Override
    protected float getDeathMaxRotation(TheChoirOfTheRiftEntity entity) {
        return 0;
    }

    @Override
    public int getPackedOverlay(TheChoirOfTheRiftEntity entity, float u, float partialTick) {
        return entity.isDeadOrDying() ? OverlayTexture.NO_OVERLAY : super.getPackedOverlay(entity, u, partialTick);
    }

    private Optional<GeoBone> bone(String name) {
        return getGeoModel().getBone(name);
    }

    private static float span(float p, float from, float to) {
        return PrismaticFxHelper.clamp01((p - from) / (to - from));
    }

    @Override
    public void render(TheChoirOfTheRiftEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.isDeadOrDying()) {
            renderDeath(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
            return;
        }
        float t = entity.tickCount + partialTick;
        float summon = entity.summonProgress(partialTick);
        float emerge = 1.0F;
        if (summon < 1.0F) {
            emerge = renderSummonRift(entity, t, summon, poseStack, buffer);
            if (emerge <= 0.02F) {
                return;
            }
            // grows out of the rift's middle rather than off the ground
            float cy = entity.getBbHeight() * 0.5F;
            poseStack.pushPose();
            poseStack.translate(0.0F, cy * (1.0F - emerge), 0.0F);
            poseStack.scale(emerge, emerge, emerge);
        }
        for (String name : TRACKED) {
            bone(name).ifPresent(b -> b.setTrackingMatrices(true));
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);

        int phase = entity.getPhase();

        // the eye: a bloom that breathes, brighter as the fight goes on
        float pulse = 0.75F + 0.25F * (float) Math.sin(t * (Math.PI * 2.0 / 40.0) * (phase == 3 ? 2.0 : 1.0));
        // a cast gathers light in the eye while the wings draw back, then it flares as the spell leaves
        float castAge = entity.castAge(partialTick);
        float release = TheChoirOfTheRiftEntity.CAST_RELEASE;
        float charge = castAge < 0 ? 0 : castAge < release ? (castAge / release) * (castAge / release) : 0;
        float flash = castAge < release ? 0 : Math.max(0, 1 - (castAge - release) / 9F);
        bone("fx_core").ifPresent(b -> {
            Vector3d p = b.getLocalPosition();
            poseStack.pushPose();
            poseStack.translate(p.x, p.y, p.z);
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            float grow = 1 + 0.7F * charge + 1.6F * flash;
            PrismaticFxHelper.renderGlowBillboard(poseStack, buffer, 0.75F * grow, PrismaticPalette.FESTIVAL_MAGENTA,
                    Math.min(1, 0.55F * pulse * (0.8F + 0.2F * phase) + 0.35F * charge + 0.45F * flash));
            PrismaticFxHelper.renderGlowBillboard(poseStack, buffer, 0.30F * grow, PrismaticPalette.ELECTRIC_CYAN, Math.min(1, 0.60F * pulse + 0.3F * charge));
            if (charge > 0 || flash > 0) {
                PrismaticFxHelper.renderGlowBillboard(poseStack, buffer, 0.22F + 0.5F * charge + 1.1F * flash, 0xFFFFFF, 0.5F * charge + 0.8F * flash);
            }
            poseStack.popPose();

            if (phase == 3) {
                int seed = entity.tickCount / 2;
                for (int i = 0; i < 4; i++) {
                    double a0 = t * 0.12 + i * (Math.PI / 2.0);
                    double a1 = a0 + 1.1;
                    PrismaticFxHelper.renderLightningBolt(poseStack, buffer,
                            (float) (p.x + Math.cos(a0) * 0.7), (float) (p.y + Math.sin(a0) * 0.7), (float) p.z,
                            (float) (p.x + Math.cos(a1) * 1.6), (float) (p.y + Math.sin(a1) * 1.6), (float) p.z,
                            5, 0.35F, 0.06F, seed + i * 19, PrismaticFxHelper.rainbowRgb(t * 0.05F + i * 0.25F), 0.85F);
                }
            }
        });

        // the halo: a ring of light lying in the halo's own plane
        bone("halo").ifPresent(b -> {
            poseStack.pushPose();
            poseStack.last().pose().mul(new Matrix4f(b.getLocalSpaceMatrix()));
            int col = phase == 3 ? PrismaticFxHelper.rainbowRgb(t * 0.02F) : PrismaticPalette.ASTRAL_GOLD;
            PrismaticFxHelper.renderRing(poseStack, buffer, PrismaticRenderTypes.softAdditiveGlow(PrismaticShaders.GLOW_RING_TEXTURE), 0.40F, 0.66F, col, 0.75F);
            poseStack.popPose();
        });

        // the wheel behind it: a faint cyan glow
        bone("halo_wheel").ifPresent(b -> {
            poseStack.pushPose();
            poseStack.last().pose().mul(new Matrix4f(b.getLocalSpaceMatrix()));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            PrismaticFxHelper.renderRing(poseStack, buffer, PrismaticRenderTypes.softAdditiveGlow(PrismaticShaders.GLOW_RING_TEXTURE), 0.85F, 1.12F, PrismaticPalette.ELECTRIC_CYAN, 0.30F + 0.1F * phase);
            poseStack.popPose();
        });

        if (summon >= 1.0F) {
            spawnSparks(entity, phase);
        } else {
            poseStack.popPose();
        }
    }

    /**
     * The eclipse. The eye goes dark under a tightening halo while the glow drains out, then a black sun opens there,
     * the body shrinks into it and light falls in until it cracks with gold.
     */
    private void renderDeath(TheChoirOfTheRiftEntity entity, float yaw, float partialTick, PoseStack pose,
                             MultiBufferSource buffers, int packedLight) {
        float age = entity.deathTime + partialTick;
        int sun = BossDeathStyle.choirBlackSunStart();
        int end = BossDeathStyle.CHOIR.endTick();
        float tighten = PrismaticFxHelper.clamp01(age / sun);
        float sunAge = Math.max(0, age - sun);
        float shrink = PrismaticFxHelper.clamp01(sunAge / ((end - sun) / 3F));
        float bodyScale = 1 - shrink * shrink;
        Vec3 core = entity.deathCore().subtract(entity.getPosition(partialTick));

        if (bodyScale > 0.01F) {
            pose.pushPose();
            pose.translate(core.x, core.y, core.z);
            pose.scale(bodyScale, bodyScale, bodyScale);
            pose.translate(-core.x, -core.y, -core.z);
            for (String name : TRACKED) bone(name).ifPresent(bone -> bone.setTrackingMatrices(true));
            super.render(entity, yaw, partialTick, pose, buffers, packedLight);

            float bloom = 1 - tighten;
            bone("fx_core").ifPresent(b -> {
                Vector3d p = b.getLocalPosition();
                if (age < sun) eyeCache.put(entity, new Vec3(p.x, p.y, p.z));
                pose.pushPose();
                pose.translate(p.x, p.y, p.z);
                pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
                if (bloom > 0.01F) {
                    PrismaticFxHelper.renderGlowBillboard(pose, buffers, 0.75F, PrismaticPalette.FESTIVAL_MAGENTA, 0.55F * bloom);
                    PrismaticFxHelper.renderGlowBillboard(pose, buffers, 0.30F, PrismaticPalette.ELECTRIC_CYAN, 0.60F * bloom);
                }
                pose.popPose();
                if (age < sun) {
                    pose.pushPose();
                    pose.translate(p.x, p.y, p.z);
                    pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
                    pose.translate(0, 0, -0.35);
                    PrismaticLightGeometry.disc(pose, buffers.getBuffer(PrismaticRenderTypes.translucentGlow(WHITE)),
                            ChoirEclipseFx.eyeDisc(tighten), 32, ChoirEclipseFx.SUN_BLACK, 0.92F * tighten);
                    pose.translate(0, 0, -0.05);
                    ChoirEclipseFx.gather(pose, buffers, entity.getId(), age, tighten);
                    pose.popPose();
                }
            });

            float ring = 0.75F * (1 - shrink);
            if (ring > 0.01F) {
                bone("halo").ifPresent(b -> {
                    pose.pushPose();
                    pose.last().pose().mul(new Matrix4f(b.getLocalSpaceMatrix()));
                    PrismaticFxHelper.renderRing(pose, buffers, PrismaticRenderTypes.softAdditiveGlow(PrismaticShaders.GLOW_RING_TEXTURE),
                            0.40F, 0.66F, PrismaticPalette.ASTRAL_GOLD, ring);
                    pose.popPose();
                });
            }
            pose.popPose();
        }

        if (age >= sun) {
            Vec3 eye = eyeCache.getOrDefault(entity, core);
            Vec3 at = eye.lerp(core, PrismaticFxHelper.easeOutCubic(sunAge / 8F));
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            ChoirEclipseFx.blackSun(pose, buffers, entity.getId(), age, sunAge, end - sun);
            pose.popPose();
        }
    }

    /** While dying the body darkens toward violet-black as the halo tightens. */
    @Override
    public Color getRenderColor(TheChoirOfTheRiftEntity entity, float partialTick, int packedLight) {
        if (!entity.isDeadOrDying()) return super.getRenderColor(entity, partialTick, packedLight);
        float dark = PrismaticFxHelper.clamp01((entity.deathTime + partialTick) / BossDeathStyle.choirBlackSunStart());
        return Color.ofOpaque(lerpRgb(0xFFFFFF, 0x1E0F2E, dark));
    }

    private static int lerpRgb(int from, int to, float t) {
        int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
        int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return r << 16 | g << 8 | b;
    }

    /** The glow layer, faded out while the Choir dies so its colours drain away. */
    private static final class FadingGlow extends AutoGlowingGeoLayer<TheChoirOfTheRiftEntity> {
        FadingGlow(TheChoirOfTheRiftRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, TheChoirOfTheRiftEntity entity, BakedGeoModel model, RenderType renderType,
                           MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
            if (!entity.isDeadOrDying()) {
                super.render(pose, entity, model, renderType, buffers, buffer, partialTick, packedLight, packedOverlay);
                return;
            }
            float tighten = PrismaticFxHelper.clamp01((entity.deathTime + partialTick) / BossDeathStyle.choirBlackSunStart());
            float fade = (float) Math.pow(1 - tighten, 1.5);
            if (fade < 0.02F) return;
            RenderType glow = getRenderType(entity, buffers);
            if (glow == null) return;
            int level = Math.round(255 * fade);
            getRenderer().reRender(model, pose, buffers, entity, glow, buffers.getBuffer(glow), partialTick,
                    LightTexture.FULL_BRIGHT, packedOverlay, Color.ofARGB(255, level, level, level).argbInt());
        }
    }

    /**
     * The summoning rift, turned to face the camera about the vertical. Returns how far the seraph has come
     * through, 0..1, for its scale.
     */
    private float renderSummonRift(TheChoirOfTheRiftEntity entity, float t, float p, PoseStack poseStack, MultiBufferSource buffer) {
        // a slit tears down the air, widens with its rims crawling, the seraph comes through, then it seals
        float length = PrismaticFxHelper.easeOutCubic(span(p, 0.0F, 0.22F));
        float open = 0.12F * PrismaticFxHelper.easeOutCubic(span(p, 0.05F, 0.35F))
                + 0.88F * PrismaticFxHelper.easeOutCubic(span(p, 0.35F, 0.70F));
        float close = PrismaticFxHelper.easeOutCubic(span(p, 0.85F, 1.0F));
        open *= 1.0F - close;
        float alpha = Math.min(1.0F, p / 0.04F) * (1.0F - close * close);
        float height = entity.getBbHeight() * 1.7F * length * (1.0F - 0.3F * close);

        poseStack.pushPose();
        poseStack.translate(0.0F, entity.getBbHeight() * 0.5F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - this.entityRenderDispatcher.camera.getYRot()));
        RiftTearFx.render(poseStack, buffer, t, height, open, 0.72F, alpha);
        // a flash at the moment the slit first splits
        float flash = 1.0F - span(p, 0.0F, 0.10F);
        if (flash > 0.0F) {
            PrismaticFxHelper.renderGlowBillboard(poseStack, buffer, entity.getBbHeight() * 0.5F * length + 0.4F,
                    0xFFFFFF, 0.55F * flash);
        }
        poseStack.popPose();
        return PrismaticFxHelper.easeOutCubic(span(p, 0.55F, 0.90F));
    }

    /** Sparks drift off the wing tips and tail, a few per tick, more in later phases. */
    private void spawnSparks(TheChoirOfTheRiftEntity entity, int phase) {
        Integer last = lastSparkTick.get(entity);
        if (last != null && last == entity.tickCount) {
            return;
        }
        lastSparkTick.put(entity, entity.tickCount);
        if (Minecraft.getInstance().isPaused()) {
            return;
        }
        var level = entity.level();
        var rand = entity.getRandom();
        int count = phase;
        for (int i = 0; i < count; i++) {
            String name = SPARK_BONES[rand.nextInt(SPARK_BONES.length)];
            bone(name).ifPresent(b -> {
                Vector3d w = b.getWorldPosition();
                level.addParticle(ModParticles.STAR_SPARK.get(),
                        w.x + (rand.nextDouble() - 0.5) * 0.4, w.y + (rand.nextDouble() - 0.5) * 0.3, w.z + (rand.nextDouble() - 0.5) * 0.4,
                        (rand.nextDouble() - 0.5) * 0.02, 0.025 + rand.nextDouble() * 0.02, (rand.nextDouble() - 0.5) * 0.02);
            });
        }
    }
}
