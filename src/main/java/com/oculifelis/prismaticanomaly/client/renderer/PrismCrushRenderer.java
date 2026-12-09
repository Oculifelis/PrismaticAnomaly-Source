package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.PrismCrushEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Shard hail: rainbow glass panes rise in a ring, slam inward, shatter, then shards rain down with glitter. */
public class PrismCrushRenderer extends EntityRenderer<PrismCrushEntity> {
    private static final float PANE_W = 1.5F;
    private static final float PANE_H = 3.2F;
    private static final float CLOSED_RADIUS = 0.7F;
    private static final int FRAGMENTS = 6;
    private static final int GLITTER = 26;

    public PrismCrushRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(PrismCrushEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(PrismCrushEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        int shatter = PrismCrushEntity.SHATTER_TICK, rise = PrismCrushEntity.RISE_TICK;

        if (entity.tickCount == shatter) {
            PrismaticCameraShake.trigger(1.3F, 10);
            PrismaticScreenFx.triggerFlash(0xFFFFFF, 0.3F, 0.15F);
        }

        float endFade = 1.0F - PrismaticFxHelper.clamp01((t - (PrismCrushEntity.END_TICK - 8)) / 8.0F);

        // Rainbow ground ring marking the hail area.
        poseStack.pushPose();
        poseStack.translate(0.0, 0.04, 0.0);
        float ringGrow = PrismaticFxHelper.easeOutCubic(t / 10.0F);
        float hailR = PrismCrushEntity.HAIL_RADIUS;
        PrismaticFxHelper.renderRing(poseStack, buffer, hailR * 0.94F * ringGrow, hailR * ringGrow, 48, PrismaticFxHelper.rainbowRgb(t * 0.02F), 0.45F * endFade);
        com.oculifelis.prismaticanomaly.client.circle.SpellCircleRenderer.drawRing(poseStack, buffer, "prismatic_anomaly:prism_crush", 0, hailR * 1.04F, t, PrismaticFxHelper.rainbowRgb(t * 0.02F), 0.8F * endFade, ringGrow);
        poseStack.popPose();

        if (t < shatter) {
            renderPanes(poseStack, buffer, t, rise, shatter);
        } else {
            renderFragments(poseStack, buffer, entity, t - shatter);
        }
        if (t >= shatter) {
            renderHail(poseStack, buffer, entity, t);
            renderGlitter(poseStack, buffer, entity, t, endFade);
        }
    }

    private void renderPanes(PoseStack poseStack, MultiBufferSource buffer, float t, int rise, int shatter) {
        float slam = PrismaticFxHelper.clamp01((t - rise) / (shatter - rise));
        slam = slam * slam * slam;
        float radius = PrismCrushEntity.RING_RADIUS + (CLOSED_RADIUS - PrismCrushEntity.RING_RADIUS) * slam;
        for (int i = 0; i < PrismCrushEntity.PANES; i++) {
            float up = PrismaticFxHelper.easeOutBack((t - i * 1.2F) / 9.0F);
            if (up <= 0.0F) continue;
            double a = Math.PI * 2.0 * i / PrismCrushEntity.PANES;
            int fill = GeoShapes.mix(PrismCrushEntity.rainbow(i), 0xFFFFFF, 0.3F);
            float glint = (t * 0.03F + i * 0.2F) % 1.6F;
            poseStack.pushPose();
            poseStack.translate(Math.cos(a) * radius, -(1.0F - Math.min(1.0F, up)) * PANE_H, Math.sin(a) * radius);
            // Local +Z faces the centre; tilt the tops inward as the panes slam shut.
            poseStack.mulPose(Axis.YP.rotation((float) Math.atan2(-Math.cos(a), -Math.sin(a))));
            poseStack.mulPose(Axis.XP.rotationDegrees(slam * 24.0F));
            GeoShapes.pane(poseStack, buffer, PANE_W, PANE_H * Math.max(1.0F, up), 0.12F, fill, 0xFFFFFF, 0.95F, glint);
            poseStack.popPose();
        }
        if (slam > 0.0F) {
            // White core building where the panes meet.
            poseStack.pushPose();
            poseStack.translate(0.0, PANE_H * 0.5F, 0.0);
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            GeoShapes.billboard(poseStack, buffer, 0.6F + slam * 2.4F, 0xFFFFFF, 0.8F * slam);
            poseStack.popPose();
        }
    }

    /** Pieces of the shattered panes thrown outward and up, spinning, for about half a second. */
    private void renderFragments(PoseStack poseStack, MultiBufferSource buffer, PrismCrushEntity entity, float age) {
        float p = PrismaticFxHelper.clamp01(age / 12.0F);
        if (p >= 1.0F) return;
        float fade = 1.0F - p;
        for (int i = 0; i < PrismCrushEntity.PANES; i++) {
            double base = Math.PI * 2.0 * i / PrismCrushEntity.PANES;
            for (int f = 0; f < FRAGMENTS; f++) {
                int seed = entity.getId() * 131 + i * 17 + f;
                double a = base + ((seed * 37) % 100 - 50) / 100.0;
                float speed = 2.0F + ((seed * 53) % 100) / 40.0F;
                float out = CLOSED_RADIUS + speed * p;
                float y = PANE_H * (0.15F + f / (float) FRAGMENTS * 0.8F) + p * 1.5F - p * p * 3.5F;
                poseStack.pushPose();
                poseStack.translate(Math.cos(a) * out, Math.max(0.05F, y), Math.sin(a) * out);
                poseStack.mulPose(Axis.YP.rotationDegrees(seed * 41.0F + age * 30.0F));
                poseStack.mulPose(Axis.XP.rotationDegrees(age * (18.0F + seed % 7 * 4.0F)));
                GeoShapes.shard(poseStack, buffer, 0.35F + (seed % 3) * 0.1F, PrismCrushEntity.rainbow(i), 0.95F * fade);
                poseStack.popPose();
            }
        }
        // Flash of the break itself.
        poseStack.pushPose();
        poseStack.translate(0.0, PANE_H * 0.5F, 0.0);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        GeoShapes.billboard(poseStack, buffer, 3.0F + p * 4.0F, 0xFFFFFF, 0.9F * fade);
        poseStack.popPose();
    }

    /** Falling shards on the same seeded landing spots the server uses for damage, plus a ring where each lands. */
    private void renderHail(PoseStack poseStack, MultiBufferSource buffer, PrismCrushEntity entity, float t) {
        for (int k = 0; k < PrismCrushEntity.SHARDS; k++) {
            float start = PrismCrushEntity.shardStart(k), land = PrismCrushEntity.shardLand(k);
            if (t < start || t > land + 8.0F) continue;
            Vec3 o = PrismCrushEntity.shardOffset(entity.getId(), k);
            int col = PrismCrushEntity.rainbow(k);
            if (t <= land) {
                float p = (t - start) / (land - start);
                float y = PrismCrushEntity.SHARD_HEIGHT * (1.0F - p * p);
                poseStack.pushPose();
                poseStack.translate(o.x, y, o.z);
                poseStack.mulPose(Axis.YP.rotationDegrees(k * 47.0F + t * 20.0F));
                poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
                GeoShapes.shard(poseStack, buffer, 0.7F, GeoShapes.mix(col, 0xFFFFFF, 0.25F), 0.95F);
                poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
                GeoShapes.billboard(poseStack, buffer, 0.9F, col, 0.6F);
                poseStack.popPose();
                // Short light trail above the falling shard.
                poseStack.pushPose();
                poseStack.translate(o.x, y + 0.4F, o.z);
                PrismaticFxHelper.renderTaperedBeamCylinder(poseStack, buffer, 1.6F * (1.0F - p * 0.5F), 0.08F, 0.01F, col, 0.45F, t * 8.0F);
                poseStack.popPose();
            } else {
                float q = (t - land) / 8.0F;
                float fade = 1.0F - q;
                poseStack.pushPose();
                poseStack.translate(o.x, 0.06, o.z);
                PrismaticFxHelper.renderRing(poseStack, buffer, 0.2F + q * 1.1F, 0.32F + q * 1.3F, 20, col, 0.8F * fade);
                poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
                GeoShapes.billboard(poseStack, buffer, 1.2F * fade + 0.2F, 0xFFFFFF, 0.7F * fade);
                poseStack.popPose();
            }
        }
    }

    /** Rainbow glitter twinkling and drifting down through the hail area. */
    private void renderGlitter(PoseStack poseStack, MultiBufferSource buffer, PrismCrushEntity entity, float t, float fade) {
        float r = PrismCrushEntity.HAIL_RADIUS;
        for (int g = 0; g < GLITTER; g++) {
            int seed = entity.getId() * 977 + g * 61;
            float ang = (seed % 360) * (float) (Math.PI / 180.0);
            float rad = r * (((seed * 7) % 100) / 100.0F);
            float fall = 0.05F + ((seed * 13) % 10) / 160.0F;
            float y = 6.0F - ((t * fall + (seed % 50) / 10.0F) % 6.0F);
            float tw = 0.5F + 0.5F * (float) Math.sin(t * 0.7F + g);
            poseStack.pushPose();
            poseStack.translate(Math.cos(ang) * rad, y, Math.sin(ang) * rad);
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            GeoShapes.billboard(poseStack, buffer, 0.18F + 0.22F * tw, PrismCrushEntity.rainbow(g), (0.4F + 0.5F * tw) * fade);
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(PrismCrushEntity entity) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
