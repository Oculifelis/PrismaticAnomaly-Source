package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import com.oculifelis.prismaticanomaly.entity.spell.KaleidoscopeDomainEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class KaleidoscopeDomainRenderer extends EntityRenderer<KaleidoscopeDomainEntity> {
    public KaleidoscopeDomainRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(KaleidoscopeDomainEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        float r = entity.getRadius();
        float buildup = PrismaticFxHelper.easeOutCubic(t / (float) KaleidoscopeDomainEntity.FIRE_TICK);

        if (entity.tickCount == 1) {
            PrismaticCameraShake.trigger(0.75F, 10);
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.ELECTRIC_CYAN, 0.52F, 0.992F);
        } else if (entity.tickCount == KaleidoscopeDomainEntity.WEB_TICK) {
            PrismaticCameraShake.trigger(1.0F, 10);
            PrismaticScreenFx.triggerFlash(PrismaticPalette.ELECTRIC_CYAN, 0.22F, 0.08F);
        } else if (entity.tickCount == KaleidoscopeDomainEntity.FIRE_TICK) {
            PrismaticCameraShake.trigger(1.5F, 14);
            PrismaticScreenFx.triggerFlash(PrismaticPalette.ELECTRIC_CYAN, 0.38F, 0.14F);
        } else if (entity.tickCount == KaleidoscopeDomainEntity.SHATTER_TICK) {
            PrismaticCameraShake.trigger(2.9F, 26);
            PrismaticScreenFx.triggerFlash(0xFFFFFF, 0.78F, 0.25F);
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.FESTIVAL_MAGENTA, 0.78F, 0.994F);
        }

        // 1. Terrain-Conforming Kaleidoscope Ground Seal
        PrismaticFxHelper.renderTerrainConformingDisk(
                entity.level(), entity.position(), poseStack, buffer,
                r * (0.35F + 0.75F * buildup), PrismaticPalette.ELECTRIC_CYAN, 0.85F * buildup, true
        );

        if (t < KaleidoscopeDomainEntity.SHATTER_TICK) {
            int mirrors = 6;
            float spinOffset = t * 0.014F;
            float[] mxArr = new float[mirrors], mzArr = new float[mirrors];

            for (int i = 0; i < mirrors; i++) {
                float pop = PrismaticFxHelper.easeOutBack((t - i * 6.0F) / 9.0F);
                double ang = (i * Math.PI * 2.0 / mirrors) + spinOffset;
                float mx = (float) Math.cos(ang) * r * 0.92F;
                float mz = (float) Math.sin(ang) * r * 0.92F;
                mxArr[i] = mx; mzArr[i] = mz;
                if (pop <= 0.01F) continue;
                float my = 3.2F * pop;
                int mCol = PrismaticFxHelper.rainbowRgb(i / (float) mirrors + t * 0.025F);

                poseStack.pushPose();
                poseStack.translate(mx, my, mz);
                poseStack.mulPose(Axis.YP.rotationDegrees((float) (-ang * 180.0 / Math.PI) + 90.0F));
                poseStack.pushPose();
                poseStack.scale(1.0F, 1.0F, 0.25F);
                PrismaticFxHelper.renderHexPrism(poseStack, buffer, 0.85F * pop, 2.25F * pop, mCol, 0.94F);
                poseStack.popPose();
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 1.45F * pop, 0.085F * pop, 20, 5, PrismaticPalette.ASTRAL_GOLD, 0.90F);
                poseStack.popPose();

                // Synchronized converging rainbow laser beams firing from all 6 mirrors into the central focus!
                if (t >= KaleidoscopeDomainEntity.FIRE_TICK) {
                    poseStack.pushPose();
                    poseStack.translate(mx, my, mz);
                    poseStack.mulPose(Axis.YP.rotationDegrees((float) (-ang * 180.0 / Math.PI) - 90.0F));
                    poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                    PrismaticFxHelper.renderShaderCylinder(poseStack, buffer, r * 0.92F, 0.36F, mCol, 0.92F, t * 18.0F);
                    PrismaticFxHelper.renderShaderCylinder(poseStack, buffer, r * 0.92F, 0.14F, 0xFFFFFF, 1.0F, -t * 24.0F);
                    poseStack.popPose();
                }
            }

            // Stage 1B (Ticks 36..105): Perimeter Hexagonal Prism Beam-Web linking adjacent mirrors!
            if (t >= KaleidoscopeDomainEntity.WEB_TICK) {
                float webAlpha = Math.min(1.0F, (t - KaleidoscopeDomainEntity.WEB_TICK) / 10.0F);
                for (int i = 0; i < mirrors; i++) {
                    int next = (i + 1) % mirrors;
                    PrismaticFxHelper.renderLightningBolt(poseStack, buffer,
                            mxArr[i], 3.2F, mzArr[i], mxArr[next], 3.2F, mzArr[next],
                            6, 0.18F, 0.07F, entity.tickCount / 2 + i * 11, PrismaticFxHelper.rainbowRgb(i / 6.0F + t * 0.03F), 0.85F * webAlpha);
                }
            }

            // Central Super-Charged Focal Prism Sphere
            float coreScale = t >= KaleidoscopeDomainEntity.FIRE_TICK ? (1.25F + 0.30F * (float) Math.sin(t * 0.65F)) : (0.65F * buildup);
            poseStack.pushPose();
            poseStack.translate(0.0, 3.2F, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 16.0F));
            PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, coreScale * 1.15F, 10, 16, PrismaticFxHelper.rainbowRgb(t * 0.05F), 0.88F);
            PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, coreScale * 0.55F, 6, 12, 0xFFFFFF, 0.98F);
            poseStack.popPose();
        } else {
            // Shatter Shockwave + Slow 37-Tick Lingering Floating Glass Aftermath!
            float post = (t - KaleidoscopeDomainEntity.SHATTER_TICK) / (float) (KaleidoscopeDomainEntity.END_TICK - KaleidoscopeDomainEntity.SHATTER_TICK);
            float fade = Math.max(0.0F, 1.0F - post);
            if (post < 0.45F) {
                float sp = post / 0.45F;
                PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, sp * r * 1.65F + 1.0F, 10, 18, PrismaticPalette.ELECTRIC_CYAN, (1.0F - sp) * 0.48F);
            }
            poseStack.pushPose();
            poseStack.translate(0.0, 0.8F, 0.0);
            PrismaticFxHelper.renderRing(poseStack, buffer, post * (r * 2.0F), post * (r * 2.0F) + 3.2F, 48, PrismaticPalette.ELECTRIC_CYAN, fade);
            poseStack.translate(0.0, 2.0F, 0.0);
            PrismaticFxHelper.renderRing(poseStack, buffer, post * (r * 1.5F), post * (r * 1.5F) + 2.4F, 40, PrismaticPalette.FESTIVAL_MAGENTA, fade * 0.85F);
            poseStack.popPose();
        }
    }

    /** The Cataclysm's ring, with an alpha-scaled blend for the boss blast. */
    static void renderDeathShockwave(PoseStack pose, MultiBufferSource buffers, float floor, float radius, float fade) {
        pose.pushPose();
        pose.translate(0, floor, 0);
        var type = PrismaticRenderTypes.softAdditiveGlow(PrismaticShaders.GLOW_RING_TEXTURE);
        PrismaticFxHelper.renderRing(pose, buffers, type, radius * 0.92F, radius, PrismaticPalette.ELECTRIC_CYAN, fade * 0.76F);
        PrismaticFxHelper.renderRing(pose, buffers, type, radius * 0.78F, radius * 0.82F, PrismaticPalette.FESTIVAL_MAGENTA, fade * 0.65F);
        for (int i = 0; i < 7; i++) {
            PrismaticLightGeometry.halo(pose, PrismaticLightGeometry.light(buffers), radius * (0.83 + i * 0.021),
                    0.047 + radius * 0.009, i * 0.029, 64, PrismaticLightGeometry.SPECTRUM[i], fade * 0.65F);
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(KaleidoscopeDomainEntity entity) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
