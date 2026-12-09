package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticSuperclusterEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/** Geode dome: faceted pink crystal dome closes from the ground edge, a core swells, then it shatters outward. */
public class PrismaticSuperclusterRenderer extends EntityRenderer<PrismaticSuperclusterEntity> {
    private static final int ROWS = 5;
    private static final int SLICES = 12;
    private static final int PINK = 0xFF6FC4;
    private static final int PALE = 0xFFD6EE;

    public PrismaticSuperclusterRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(PrismaticSuperclusterEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(PrismaticSuperclusterEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        float radius = entity.getRadius();
        int seal = entity.closeTick(), burst = entity.shatterTick(), end = entity.endTick();

        if (entity.tickCount == 1) {
            PrismaticCameraShake.trigger(0.5F, 14);
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.FESTIVAL_MAGENTA, 0.4F, 0.99F);
        } else if (entity.tickCount == seal) {
            PrismaticCameraShake.trigger(1.1F, 10);
        } else if (entity.tickCount == burst) {
            PrismaticCameraShake.trigger(2.2F, 16);
            PrismaticScreenFx.triggerFlash(0xFFFFFF, 0.5F, 0.2F);
        }

        float close = PrismaticFxHelper.clamp01(t / seal);
        float swell = PrismaticFxHelper.clamp01((t - seal) / (burst - seal));
        float post = PrismaticFxHelper.clamp01((t - burst) / (end - burst));

        // Ground ring the dome grows from.
        poseStack.pushPose();
        poseStack.translate(0.0, 0.04, 0.0);
        PrismaticFxHelper.renderRing(poseStack, buffer, radius * 0.92F, radius * 1.08F, 48, PINK, 0.6F * (1.0F - post));
        com.oculifelis.prismaticanomaly.client.circle.SpellCircleRenderer.drawRing(poseStack, buffer, "prismatic_anomaly:prismatic_supercluster", 0, radius * 1.08F, t, PINK, 0.8F * (1.0F - post), 0.25F + 0.75F * close);
        poseStack.popPose();

        // Bright core swelling inside.
        float coreSize = (0.25F + 0.5F * close + 1.6F * swell * swell) * (1.0F - post);
        if (coreSize > 0.01F) {
            float flicker = 1.0F + 0.12F * (float) Math.sin(t * (1.2F + swell * 2.5F));
            poseStack.pushPose();
            poseStack.translate(0.0, radius * 0.42F, 0.0);
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 9.0F));
            PrismaticFxHelper.renderOctahedron(poseStack, buffer, coreSize * 0.45F, coreSize * 0.75F, coreSize * 0.45F, PALE, 0.95F);
            poseStack.popPose();
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            GeoShapes.billboard(poseStack, buffer, coreSize * 2.2F * flicker, PINK, 0.85F);
            GeoShapes.billboard(poseStack, buffer, coreSize * 1.1F * flicker, 0xFFFFFF, 0.9F);
            poseStack.popPose();
        }

        if (t < burst) {
            renderDome(poseStack, buffer, radius, close, 0.0F, t, swell);
        } else {
            float scatter = PrismaticFxHelper.clamp01((t - burst) / 18.0F);
            if (scatter < 1.0F) renderDome(poseStack, buffer, radius, 1.0F, scatter, t, 1.0F);
            renderFragments(poseStack, buffer, radius, scatter, post, t);
            float wave = PrismaticFxHelper.easeOutCubic(scatter);
            PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, radius * (0.9F + wave * 1.1F), 9, 16,
                    PrismaticPalette.FESTIVAL_MAGENTA, (1.0F - scatter) * 0.5F);
            poseStack.pushPose();
            poseStack.translate(0.0, radius * 0.42F, 0.0);
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            GeoShapes.billboard(poseStack, buffer, 1.5F + wave * radius * 1.6F, 0xFFFFFF, (1.0F - scatter) * 0.9F);
            poseStack.popPose();
        }
    }

    private static void renderFragments(PoseStack pose, MultiBufferSource buffer, float radius, float scatter, float post, float time) {
        float rise = PrismaticFxHelper.easeOutCubic(scatter);
        float crumble = PrismaticFxHelper.clamp01((post - 0.72F) / 0.28F);
        for (int i = 0; i < SLICES; i++) {
            double angle = Math.PI * 2 * (i + 0.37) / SLICES;
            float distance = radius * (0.72F + (i % 3) * 0.21F + rise * 0.13F);
            float height = (0.46F + (i % 4) * 0.19F) * (1.0F - crumble);
            pose.pushPose();
            pose.translate(Math.cos(angle) * distance, height * 0.68F, Math.sin(angle) * distance);
            pose.mulPose(Axis.YP.rotation((float) -angle));
            pose.mulPose(Axis.ZP.rotationDegrees(-16.0F - i % 3 * 12.0F));
            int color = PrismaticFxHelper.rainbowRgb(i * 0.071F + time * 0.006F);
            PrismaticFxHelper.renderHexPrism(pose, buffer, height * 0.27F, height, color, rise * (1.0F - crumble));
            pose.popPose();
        }
    }

    /**
     * Low-poly dome: rows of triangle facets from the ground up to latitude {@code close * 90deg}.
     * When {@code burst > 0} each facet flies outward along its normal, spinning and falling.
     */
    private void renderDome(PoseStack poseStack, MultiBufferSource buffer, float radius, float close, float burst, float t, float charge) {
        if (close <= 0.0F) return;
        float maxLat = close * (float) (Math.PI / 2.0);
        float fade = 1.0F - burst;
        int fillA = GeoShapes.alpha((0.32F + 0.2F * charge) * fade);
        int edgeA = GeoShapes.alpha(0.85F * fade);
        PoseStack.Pose pose = poseStack.last();
        int edgeRgb = GeoShapes.mix(PALE, 0xFFFFFF, charge * 0.6F);

        // Glass first, then the glow edges: a buffer source only builds one render type at a time,
        // so holding both consumers and switching between them crashes the client.
        for (int pass = 0; pass < 2; pass++) {
        VertexConsumer glass = pass == 0 ? GeoShapes.glass(buffer) : null;
        VertexConsumer glow = pass == 1 ? GeoShapes.glow(buffer) : null;
        for (int row = 0; row < ROWS; row++) {
            float lat0 = maxLat * row / ROWS, lat1 = maxLat * (row + 1) / ROWS;
            float off0 = (row % 2) * 0.5F, off1 = ((row + 1) % 2) * 0.5F;
            for (int s = 0; s < SLICES; s++) {
                float a0 = (float) (Math.PI * 2 * (s + off0) / SLICES), a1 = (float) (Math.PI * 2 * (s + 1 + off0) / SLICES);
                float b0 = (float) (Math.PI * 2 * (s + off1) / SLICES), b1 = (float) (Math.PI * 2 * (s + 1 + off1) / SLICES);
                Vector3f p00 = GeoShapes.sph(radius, lat0, a0), p01 = GeoShapes.sph(radius, lat0, a1);
                Vector3f p10 = GeoShapes.sph(radius, lat1, b0), p11 = GeoShapes.sph(radius, lat1, b1);
                // Two triangles per cell, offset rows give the faceted geode look.
                drawFacet(glass, glow, pose, p00, p01, (off1 > off0) ? p10 : p11, radius, burst, t, row * 31 + s, fillA, edgeA, edgeRgb);
                drawFacet(glass, glow, pose, (off1 > off0) ? p01 : p00, p11, p10, radius, burst, t, row * 31 + s + 400, fillA, edgeA, edgeRgb);
            }
        }
        }

        // Crystal spikes along the rim, growing with the dome.
        for (int i = 0; i < SLICES; i++) {
            double ang = Math.PI * 2 * (i + 0.25) / SLICES;
            float lean = 22.0F + 10.0F * (i % 3);
            float h = (0.7F + 0.35F * (i % 2)) * Math.min(1.0F, close * 1.6F) * fade;
            if (h <= 0.01F) continue;
            float out = burst * radius * 1.2F;
            poseStack.pushPose();
            poseStack.translate(Math.cos(ang) * (radius + out), -burst * burst * 2.0F, Math.sin(ang) * (radius + out));
            poseStack.mulPose(Axis.YP.rotationDegrees((float) (-ang * 180.0 / Math.PI) - 90.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(-lean - burst * 120.0F));
            poseStack.translate(0.0, h, 0.0);
            PrismaticFxHelper.renderHexPrism(poseStack, buffer, 0.22F, h, i % 2 == 0 ? PINK : PrismaticPalette.FESTIVAL_MAGENTA, 0.9F * fade);
            poseStack.popPose();
        }
    }

    private void drawFacet(VertexConsumer glass, VertexConsumer glow, PoseStack.Pose pose,
                           Vector3f a, Vector3f b, Vector3f c, float radius, float burst, float t, int seed,
                           int fillA, int edgeA, int edgeRgb) {
        Vector3f centre = new Vector3f(a).add(b).add(c).div(3.0F);
        Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
        if (normal.dot(centre) < 0) normal.negate();
        normal.normalize();
        Vector3f pa = a, pb = b, pc = c;
        if (burst > 0.0F) {
            float speed = 0.8F + ((seed * 7919) % 100) / 100.0F;
            Vector3f shift = new Vector3f(normal).mul(burst * radius * 1.3F * speed);
            shift.y -= burst * burst * 3.0F;
            float shrink = 1.0F - burst * 0.6F;
            float spin = burst * (2.0F + (seed % 5));
            Vector3f axis = new Vector3f(normal).cross(0, 1, 0);
            if (axis.lengthSquared() < 1.0E-4F) axis.set(1, 0, 0);
            axis.normalize();
            org.joml.Quaternionf q = new org.joml.Quaternionf().rotateAxis(spin, axis);
            pa = q.transform(new Vector3f(a).sub(centre).mul(shrink)).add(centre).add(shift);
            pb = q.transform(new Vector3f(b).sub(centre).mul(shrink)).add(centre).add(shift);
            pc = q.transform(new Vector3f(c).sub(centre).mul(shrink)).add(centre).add(shift);
        }
        int fill = GeoShapes.shade(GeoShapes.mix(PINK, PALE, ((seed * 37) % 10) / 25.0F), GeoShapes.facetLight(normal));
        if (glass != null) {
            GeoShapes.tri(glass, pose, pa, pb, pc, fill, fillA);
            return;
        }
        float w = 0.035F;
        GeoShapes.edge(glow, pose, pa, pb, normal, w, edgeRgb, edgeA);
        GeoShapes.edge(glow, pose, pb, pc, normal, w, edgeRgb, edgeA);
        GeoShapes.edge(glow, pose, pc, pa, normal, w, edgeRgb, edgeA);
    }

    @Override
    public ResourceLocation getTextureLocation(PrismaticSuperclusterEntity entity) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
