package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.GravityCarouselEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Gyroscope: three tilted gold, cyan and magenta rings spinning around a dark core. */
public class GravityCarouselRenderer extends EntityRenderer<GravityCarouselEntity> {
    public GravityCarouselRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(GravityCarouselEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(GravityCarouselEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        float radius = entity.getRadius();
        float grow = PrismaticFxHelper.easeOutBack(t / 14.0F);
        float spin = Math.min(1.0F, t / GravityCarouselEntity.DURATION);
        float post = PrismaticFxHelper.clamp01((t - GravityCarouselEntity.DURATION) / (GravityCarouselEntity.END_TICK - GravityCarouselEntity.DURATION));
        float fade = 1.0F - post;

        if (entity.tickCount == 1) {
            PrismaticCameraShake.trigger(0.6F, 10);
        } else if (entity.tickCount == 14) {
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.NEON_VIOLET, 0.4F, 0.98F);
        } else if (entity.tickCount == GravityCarouselEntity.DURATION) {
            PrismaticCameraShake.trigger(1.8F, 14);
            PrismaticScreenFx.triggerFlash(PrismaticPalette.ASTRAL_GOLD, 0.42F, 0.18F);
        }

        poseStack.pushPose();
        poseStack.translate(0.0, GravityCarouselEntity.CORE_HEIGHT, 0.0);

        // Dark core with a violet halo and a bright rim that tightens as the spin climbs.
        float coreR = (0.55F + 0.35F * spin) * Math.min(1.0F, grow) * (1.0F - post * 0.8F);
        GeoShapes.darkSphere(poseStack, buffer, coreR, PrismaticPalette.ABYSSAL_VOID, 0.92F * fade);
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        GeoShapes.billboard(poseStack, buffer, coreR * (2.6F + 0.4F * (float) Math.sin(t * 0.6F)), PrismaticPalette.NEON_VIOLET, 0.75F * fade);
        GeoShapes.billboard(poseStack, buffer, coreR * 1.25F, 0xFFFFFF, (0.35F + 0.4F * spin) * fade);
        if (post > 0.0F) {
            GeoShapes.billboard(poseStack, buffer, 1.0F + post * radius * 1.4F, 0xFFFFFF, (1.0F - post) * 0.8F);
        }
        poseStack.popPose();

        // Three rings, each tumbling on its own axis; beads show the spin along each ring.
        for (int ring = 0; ring < 3; ring++) {
            int col = GravityCarouselEntity.RING_COLORS[ring];
            float r = GravityCarouselEntity.ringRadius(ring, radius) * Math.min(1.0F, grow) * (1.0F + post * 0.9F);
            poseStack.pushPose();
            poseStack.mulPose(GravityCarouselEntity.ringOrientation(ring, t));
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, r, 0.11F + 0.04F * spin, 56, 6, col, 0.95F * fade);
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, r, 0.03F, 56, 4, 0xFFFFFF, 0.8F * fade);
            PrismaticFxHelper.renderRing(poseStack, buffer, r - 0.35F, r + 0.35F, 48, col, 0.35F * fade);

            float phase = GravityCarouselEntity.spinPhase(t) * (ring % 2 == 0 ? 1.4F : -1.4F);
            for (int b = 0; b < 6; b++) {
                float ang = phase + b * (float) (Math.PI / 3.0);
                poseStack.pushPose();
                poseStack.translate(Math.cos(ang) * r, 0.0, Math.sin(ang) * r);
                poseStack.mulPose(Axis.YP.rotationDegrees(t * 12.0F + b * 40.0F));
                PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.2F, 0.34F, 0.2F, b % 2 == 0 ? 0xFFFFFF : col, 0.95F * fade);
                poseStack.popPose();
            }
            poseStack.popPose();
        }
        poseStack.popPose();

        // A thin light column from ground to core and a faint ground ring, so it reads from far away.
        float column = Math.min(1.0F, grow) * fade;
        poseStack.pushPose();
        poseStack.translate(0.0, 0.05, 0.0);
        PrismaticFxHelper.renderTaperedBeamCylinder(poseStack, buffer, GravityCarouselEntity.CORE_HEIGHT, 0.35F, 0.12F, PrismaticPalette.NEON_VIOLET, 0.45F * column, t * 6.0F);
        PrismaticFxHelper.renderRing(poseStack, buffer, radius * 0.9F, radius, 48, PrismaticFxHelper.rainbowRgb(t * 0.02F), 0.35F * column);
        com.oculifelis.prismaticanomaly.client.circle.SpellCircleRenderer.drawRing(poseStack, buffer, "prismatic_anomaly:gravity_carousel", 0, radius, t, PrismaticFxHelper.rainbowRgb(t * 0.02F), 0.7F * column, column);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(0.0, GravityCarouselEntity.CORE_HEIGHT, 0.0);
        PrismaticFxHelper.renderTaperedBeamCylinder(poseStack, buffer, 9.0F, 0.12F, 0.02F, 0xFFFFFF, 0.35F * column * spin, -t * 6.0F);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(GravityCarouselEntity entity) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
