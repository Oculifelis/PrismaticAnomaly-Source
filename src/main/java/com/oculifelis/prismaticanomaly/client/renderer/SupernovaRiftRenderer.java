package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.circle.SpellCircleRenderer;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import com.oculifelis.prismaticanomaly.entity.spell.SupernovaRiftEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class SupernovaRiftRenderer extends EntityRenderer<SupernovaRiftEntity> {
    private static final String SUPERNOVA = "prismatic_anomaly:supernova_sky";

    public SupernovaRiftRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SupernovaRiftEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        float radius = entity.getRadius();
        int segs = PrismaticClientConfig.LIGHTNING_SEGMENTS.get() + 2;
        int seedBase = entity.tickCount / 2;
        driveSky(t);

        // Rhythmic seismic beats as all 7 sky circles lock in!
        if (entity.tickCount == 4 || entity.tickCount == 12 || entity.tickCount == 20 || entity.tickCount == 28
                || entity.tickCount == 36 || entity.tickCount == 44 || entity.tickCount == 52) {
            PrismaticCameraShake.trigger(0.85F, 9);
            int beatCol = PrismaticFxHelper.rainbowRgb(entity.tickCount * 0.02F);
            PrismaticScreenFx.triggerFlash(beatCol, 0.22F, 0.08F);
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.NEON_VIOLET, 0.55F + (entity.tickCount * 0.005F), 0.994F);
        } else if (entity.tickCount == SupernovaRiftEntity.SILENCE_TICK) {
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.ABYSSAL_VOID, 0.88F, 0.992F);
        } else if (entity.tickCount == SupernovaRiftEntity.DETONATE_TICK) {
            PrismaticCameraShake.trigger(3.8F, 45);
            PrismaticScreenFx.triggerFlash(0xFFFFFF, 0.90F, 0.30F);
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.FESTIVAL_MAGENTA, 0.90F, 0.995F);
        }

        if (t < SupernovaRiftEntity.SILENCE_TICK) {
            // --- PHASES 1 & 2: 7-TIER ASCENDING SKY CIRCLES & ARTIFICIAL STAR CONVERGENCE ---
            float converge = PrismaticFxHelper.clamp01((t - SupernovaRiftEntity.CONVERGE_TICK) / (float) (SupernovaRiftEntity.SILENCE_TICK - SupernovaRiftEntity.CONVERGE_TICK));
            float squeeze = 1.0F - PrismaticFxHelper.easeInExpo(converge) * 0.72F;

            // Ground terrain-conforming scorch heating up beneath the sky circles
            PrismaticFxHelper.renderTerrainConformingDisk(entity.level(), entity.position(), poseStack, buffer,
                    radius * (0.45F + 0.85F * Math.min(1.0F, t / 40.0F)), PrismaticPalette.NEON_VIOLET, 0.85F, true);

            // 7 Massive Ascending Concentric Sky Magic Circles up to Y+54!
            float[] heights = {2.5F, 10.0F, 18.0F, 26.5F, 35.5F, 44.5F, 54.0F};
            float[] radii = {radius * 0.65F, radius * 0.95F, radius * 1.25F, radius * 1.50F, radius * 1.75F, radius * 2.05F, radius * 2.35F};
            int[] startTicks = {2, 10, 18, 26, 34, 42, 50};

            for (int i = 0; i < 7; i++) {
                if (t < startTicks[i]) continue;
                float pop = PrismaticFxHelper.easeOutBack((t - startTicks[i]) / 7.0F);
                float y = heights[i] * (1.0F - converge * 0.72F) + converge * 10.5F;
                float rr = radii[i] * pop * squeeze;
                int col = PrismaticFxHelper.rainbowRgb(i * 0.145F + t * 0.02F);

                poseStack.pushPose();
                poseStack.translate(0.0, y, 0.0);
                poseStack.mulPose(Axis.YP.rotationDegrees(t * (2.5F + i * 1.5F) * (i % 2 == 0 ? 1.0F : -1.0F)));
                PrismaticFxHelper.renderRing(poseStack, buffer, rr * 0.78F, rr, 48, col, 0.95F * Math.min(1.0F, pop));
                // enormous smooth spell rings from the catalogue, cycled tier by tier, unfolding from the center out
                float open = PrismaticFxHelper.clamp01((t - startTicks[i]) / 12.0F);
                float grand = radii[i] * 1.3F * squeeze * (0.85F + 0.15F * pop);
                SpellCircleRenderer.drawRing(poseStack, buffer, SUPERNOVA, i, grand, t, col, Math.min(1.0F, pop), open);
                poseStack.popPose();

                // Converging vertical lightning arcs feeding the artificial star core!
                double ang = t * 0.10 + i * 0.90;
                float lx = (float) Math.cos(ang) * rr * 0.65F;
                float lz = (float) Math.sin(ang) * rr * 0.65F;
                PrismaticFxHelper.renderLightningBolt(poseStack, buffer, lx, y, lz, 0, 14.0F * (1.0F - converge * 0.35F), 0,
                        segs, 0.85F, 0.12F, seedBase + i * 17, col, 0.85F);
            }

            // Blazing 3D Geodesic Artificial Star forming & swelling at Y+14!
            if (t > 2.0F) {
                float starGrow = PrismaticFxHelper.clamp01((t - 2.0F) / (SupernovaRiftEntity.SILENCE_TICK - 2.0F));
                float starR = (0.8F + starGrow * 3.8F) * (1.0F - converge * 0.35F);
                poseStack.pushPose();
                poseStack.translate(0.0, 14.0F * (1.0F - converge * 0.45F), 0.0);
                poseStack.mulPose(Axis.YP.rotationDegrees(t * 9.0F));
                PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, starR, 10, 18, PrismaticFxHelper.rainbowRgb(t * 0.04F), 0.82F);
                PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, starR * 0.55F, 7, 14, 0xFFFFFF, 0.98F);
                poseStack.popPose();
            }

            // Tightening charging beam connecting ground to sky
            PrismaticFxHelper.renderShaderCylinder(poseStack, buffer, 64.0F, 0.35F + converge * 2.2F, PrismaticFxHelper.rainbowRgb(t * 0.05F), 0.72F + 0.28F * converge, t * 14.0F);

        } else if (t < SupernovaRiftEntity.DETONATE_TICK) {
            // --- PHASE 3: THE SPLIT-SECOND IMPACT SILENCE (Pinpoint Singularity Collapse!) ---
            float p = (t - SupernovaRiftEntity.SILENCE_TICK) / (float) (SupernovaRiftEntity.DETONATE_TICK - SupernovaRiftEntity.SILENCE_TICK);
            float pinR = Math.max(0.25F, 2.99F * (1.0F - p));
            poseStack.pushPose();
            poseStack.translate(0.0, 7.7F * (1.0F - p * 0.7F), 0.0);
            PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, pinR, 8, 16, 0xFFFFFF, 1.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, pinR * 2.8F, 0.14F, 24, 6, PrismaticPalette.ASTRAL_GOLD, 0.95F);
            poseStack.popPose();

        } else if (t < SupernovaRiftEntity.AFTERMATH_TICK) {
            renderBlast(entity, t, radius, segs, seedBase, poseStack, buffer);
        } else {
            // A short smoke-dark fade of the cloud cap; nothing else stays behind.
            float cool = PrismaticFxHelper.clamp01(1.0F - (t - SupernovaRiftEntity.AFTERMATH_TICK) / (float) (SupernovaRiftEntity.END_TICK - SupernovaRiftEntity.AFTERMATH_TICK));
            poseStack.pushPose();
            poseStack.translate(0.0, 2.0F + radius * 1.4F, 0.0);
            PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, radius * 0.9F, 10, 20, 0x7A2A40, 0.35F * cool * cool);
            poseStack.popPose();
        }
    }

    /** The sky follows the cast the whole way: darkening while the star gathers, burning white then orange at the blast. */
    private static void driveSky(float t) {
        if (t < SupernovaRiftEntity.SILENCE_TICK) {
            float charge = PrismaticFxHelper.clamp01(t / SupernovaRiftEntity.SILENCE_TICK);
            int col = t < SupernovaRiftEntity.CONVERGE_TICK ? PrismaticPalette.NEON_VIOLET : PrismaticPalette.ABYSSAL_VOID;
            PrismaticSkyAtmosphere.pulseSky(col, 0.45F + 0.45F * charge, 0.97F);
        } else if (t < SupernovaRiftEntity.DETONATE_TICK) {
            PrismaticSkyAtmosphere.pulseSky(0x05010C, 0.92F, 0.97F);
        } else if (t < SupernovaRiftEntity.AFTERMATH_TICK) {
            float post = (t - SupernovaRiftEntity.DETONATE_TICK) / (float) (SupernovaRiftEntity.AFTERMATH_TICK - SupernovaRiftEntity.DETONATE_TICK);
            int col = post < 0.12F ? 0xFFF4E0 : post < 0.45F ? 0xFF7A2A : PrismaticPalette.FESTIVAL_MAGENTA;
            PrismaticSkyAtmosphere.pulseSky(col, 0.9F * (1.0F - post * 0.6F), 0.97F);
        }
    }

    /** Five seconds of explosion: a white flash, a pillar of light, then a fireball that rises into a mushroom cloud. */
    private static void renderBlast(SupernovaRiftEntity entity, float t, float radius, int segs, int seedBase, PoseStack poseStack, MultiBufferSource buffer) {
        float post = (t - SupernovaRiftEntity.DETONATE_TICK) / (float) (SupernovaRiftEntity.AFTERMATH_TICK - SupernovaRiftEntity.DETONATE_TICK);
        float fade = 1.0F - PrismaticFxHelper.clamp01((post - 0.6F) / 0.4F);

        if (entity.tickCount % 10 == 0 && post < 0.8F) {
            PrismaticCameraShake.trigger(2.4F * (1.0F - post), 12);
        }

        // Pillar of light for the first second, shrinking to nothing.
        float pillar = 1.0F - PrismaticFxHelper.clamp01(post / 0.22F);
        if (pillar > 0.0F) {
            float pr = radius * 0.55F * pillar + 0.5F;
            PrismaticFxHelper.renderShaderCylinder(poseStack, buffer, 120.0F, pr, 0xFFFFFF, pillar, t * 20.0F);
            PrismaticFxHelper.renderShaderCylinder(poseStack, buffer, 120.0F, pr * 1.6F, PrismaticPalette.FESTIVAL_MAGENTA, 0.8F * pillar, -t * 12.0F);
        }

        // Fireball: swells fast, then climbs and flattens into the cloud cap.
        float swell = PrismaticFxHelper.easeOutCubic(post / 0.25F);
        float climb = PrismaticFxHelper.easeOutCubic(PrismaticFxHelper.clamp01((post - 0.15F) / 0.85F));
        float fireR = radius * (0.35F + 0.75F * swell);
        float fireY = 1.5F + climb * radius * 1.4F;
        int hot = post < 0.15F ? 0xFFFFFF : post < 0.4F ? 0xFFD27A : 0xFF6A2A;
        poseStack.pushPose();
        poseStack.translate(0.0, fireY, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 3.0F));
        poseStack.scale(1.0F, 1.0F - climb * 0.35F, 1.0F);
        PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, fireR, 12, 24, hot, 0.85F * fade);
        PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, fireR * 1.18F, 12, 24, PrismaticFxHelper.rainbowRgb(t * 0.03F), 0.4F * fade);
        PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, fireR * 0.6F, 8, 16, 0xFFFFFF, 0.9F * fade);
        poseStack.popPose();

        // Stem joining ground to the cap, and the condensation ring around it.
        if (climb > 0.05F) {
            PrismaticFxHelper.renderTaperedBeamCylinder(poseStack, buffer, fireY, radius * 0.42F, radius * 0.26F, 0xFF8A3A, 0.7F * fade, t * 6.0F);
            PrismaticFxHelper.renderTaperedBeamCylinder(poseStack, buffer, fireY, radius * 0.2F, radius * 0.12F, 0xFFF0C0, 0.85F * fade, -t * 9.0F);
            poseStack.pushPose();
            poseStack.translate(0.0, fireY * 0.55F, 0.0);
            float collar = radius * (0.5F + climb * 0.9F);
            PrismaticFxHelper.renderRing(poseStack, buffer, collar * 0.82F, collar, 48, 0xFFE8D0, 0.6F * fade);
            poseStack.popPose();
        }

        // Ground shockwaves, three in a row.
        for (int w = 0; w < 3; w++) {
            float wp = PrismaticFxHelper.clamp01((post - w * 0.12F) / 0.5F);
            if (wp <= 0.0F || wp >= 1.0F) continue;
            float wr = PrismaticFxHelper.easeOutCubic(wp) * radius * 3.2F;
            int wc = w == 0 ? 0xFFFFFF : w == 1 ? PrismaticPalette.ASTRAL_GOLD : PrismaticPalette.FESTIVAL_MAGENTA;
            poseStack.pushPose();
            poseStack.translate(0.0, 0.4 + w * 0.3, 0.0);
            PrismaticFxHelper.renderRing(poseStack, buffer, wr, wr + 3.5F, 56, wc, 1.0F - wp);
            poseStack.popPose();
        }

        // Lightning crawling out of the fireball for the first half.
        if (post < 0.5F) {
            float la = 1.0F - post * 2.0F;
            for (int i = 0; i < 10; i++) {
                double ang = (i * Math.PI / 5.0) + t * 0.07;
                float tx = (float) Math.cos(ang) * radius * 1.3F;
                float tz = (float) Math.sin(ang) * radius * 1.3F;
                PrismaticFxHelper.renderLightningBolt(poseStack, buffer, 0, fireY, 0, tx, 0.3F, tz,
                        segs, 1.25F, 0.14F, seedBase + i * 23, PrismaticFxHelper.rainbowRgb(i * 0.1F + t * 0.06F), 0.9F * la);
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SupernovaRiftEntity entity) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
