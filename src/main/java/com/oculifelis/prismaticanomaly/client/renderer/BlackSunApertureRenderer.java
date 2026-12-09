package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.BlackSunApertureEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.quad;

/** A black disc ringed by corona in the sky, its beam a white-hot shaft that tightens as it focuses. */
public class BlackSunApertureRenderer extends EntityRenderer<BlackSunApertureEntity> {
    private static final float DISC = 3.4F;
    private Vec3 lastSpot;
    private float shownFocus;

    public BlackSunApertureRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(BlackSunApertureEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(BlackSunApertureEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.age() + partial;
        float open = PrismaticFxHelper.easeOutBack(Mth.clamp(t / BlackSunApertureEntity.OPEN, 0, 1));
        float close = e.closing() >= 0 ? Mth.clamp((t - e.closing()) / BlackSunApertureEntity.CLOSE, 0, 1) : 0;
        float size = open * (1 - PrismaticFxHelper.easeOutCubic(close));
        if (size <= 0.01F) return;
        Vec3 spot = e.spot().subtract(e.position());
        if (lastSpot == null || lastSpot.distanceToSqr(spot) > 64) lastSpot = spot;
        lastSpot = lastSpot.lerp(spot, Math.min(1, 0.35 + partial * 0.3));
        shownFocus = Mth.lerp(0.2F, shownFocus, e.focus());
        float focus = shownFocus;

        renderSun(pose, buffers, t, size, focus);
        if (t > BlackSunApertureEntity.OPEN * 0.6F) {
            float beamIn = Mth.clamp((t - BlackSunApertureEntity.OPEN * 0.6F) / 6F, 0, 1) * (1 - close);
            renderBeam(pose, buffers, t, lastSpot, beamIn, focus);
            if (focus > 0.7F && e.tickCount % 6 == 0) PrismaticCameraShake.trigger(0.25F * focus, 6);
        }
    }

    private void renderSun(PoseStack pose, MultiBufferSource buffers, float t, float size, float focus) {
        pose.pushPose();
        pose.mulPose(TertiaryFx.camera());
        pose.mulPose(Axis.ZP.rotationDegrees(t * 0.6F));
        float r = DISC * size;
        VertexConsumer light = TertiaryFx.light(buffers);
        // Corona: bands that start at the rim and fall off outward, so nothing additive lies over the black face.
        int warm = TertiaryFx.mix(0xFFB347, 0xFFFFFF, focus * 0.6F);
        for (int k = 0; k < 7; k++) {
            float inner = r * (1.0F + k * 0.16F);
            float alpha = 0.55F * (1 - k / 7F) * (1 - k / 7F);
            halo(pose, light, inner, r * 0.16F, 48, k < 2 ? 0xFFFFFF : warm, alpha);
        }
        // Long corona rays, a rainbow fringe at their tips.
        for (int k = 0; k < 18; k++) {
            double ang = k * Math.TAU / 18 + Math.sin(t * 0.05 + k) * 0.05;
            double len = r * (1.9 + 0.9 * Math.abs(Math.sin(k * 2.7 + t * 0.07)));
            Vec3 from = new Vec3(Math.cos(ang) * r * 1.05, Math.sin(ang) * r * 1.05, 0);
            Vec3 mid = new Vec3(Math.cos(ang) * len * 0.75, Math.sin(ang) * len * 0.75, 0);
            Vec3 to = new Vec3(Math.cos(ang) * len, Math.sin(ang) * len, 0);
            beam(pose, light, from, mid, 0.09 * size, warm, 0.45F);
            beam(pose, light, mid, to, 0.06 * size, SPECTRUM[k % SPECTRUM.length], 0.5F);
        }
        // Diamond ring flare on the rim.
        double flareAng = t * 0.03;
        Vec3 flare = new Vec3(Math.cos(flareAng) * r, Math.sin(flareAng) * r, 0.02);
        pose.pushPose();
        pose.translate(flare.x, flare.y, flare.z);
        PrismaticLightGeometry.glow(pose, buffers, 2.2F * size, 0xFFFFFF, 0.9F);
        pose.popPose();
        // The eclipse itself: an opaque-looking black face drawn alpha-blended.
        VertexConsumer dark = TertiaryFx.glass(buffers);
        int sides = 40;
        for (int k = 0; k < sides; k++) {
            double a0 = k * Math.TAU / sides, a1 = (k + 1) * Math.TAU / sides;
            Vec3 p0 = new Vec3(Math.cos(a0) * r, Math.sin(a0) * r, 0.01);
            Vec3 p1 = new Vec3(Math.cos(a1) * r, Math.sin(a1) * r, 0.01);
            Vec3 c = new Vec3(0, 0, 0.01);
            quad(pose, dark, c, p0, p1, c, 0x020005, 0.97F);
        }
        pose.popPose();
    }

    private static void halo(PoseStack pose, VertexConsumer vc, float radius, float width, int steps, int color, float alpha) {
        for (int i = 0; i < steps; i++) {
            double a = i * Math.TAU / steps, b = (i + 1) * Math.TAU / steps;
            quad(pose, vc, new Vec3(Math.cos(a) * radius, Math.sin(a) * radius, 0), new Vec3(Math.cos(a) * (radius + width), Math.sin(a) * (radius + width), 0),
                    new Vec3(Math.cos(b) * (radius + width), Math.sin(b) * (radius + width), 0), new Vec3(Math.cos(b) * radius, Math.sin(b) * radius, 0), color, alpha);
        }
    }

    private void renderBeam(PoseStack pose, MultiBufferSource buffers, float t, Vec3 spot, float alpha, float focus) {
        if (alpha <= 0.01F) return;
        double w = BlackSunApertureEntity.width(focus);
        VertexConsumer light = TertiaryFx.light(buffers);
        int outer = TertiaryFx.mix(0xFF7940, 0x9AD8FF, focus);
        int mid = TertiaryFx.mix(0xFFD86B, 0xFFFFFF, focus);
        Vec3 top = new Vec3(0, -DISC * 0.2, 0);
        float spin = t * 0.25F;
        TertiaryFx.column(pose, light, top, spot, w * 0.5, w * 1.35, 12, spin, outer, alpha * 0.22F);
        // A wide, unfocused beam stays amber; only the focused needle burns white.
        TertiaryFx.column(pose, light, top, spot, w * 0.32, w * 0.85, 10, -spin, mid, alpha * (0.22F + 0.18F * focus));
        TertiaryFx.column(pose, light, top, spot, w * 0.12, w * 0.36, 8, spin * 2, TertiaryFx.mix(0xFFE2A0, 0xFFFFFF, focus), alpha * (0.45F + 0.5F * focus));
        // Spectrum threads winding down the shaft.
        Vec3 axis = spot.subtract(top);
        Vec3 u = axis.cross(new Vec3(1, 0, 0)).normalize();
        Vec3 v = axis.normalize().cross(u);
        for (int s = 0; s < 3; s++) {
            Vec3 prev = null;
            for (int k = 0; k <= 24; k++) {
                double f = k / 24.0;
                double ang = f * 14 - t * 0.5 + s * Math.TAU / 3;
                double rad = Mth.lerp(f, w * 0.55, w * 1.25);
                Vec3 p = top.add(axis.scale(f)).add(u.scale(Math.cos(ang) * rad)).add(v.scale(Math.sin(ang) * rad));
                if (prev != null) beam(pose, light, prev, p, 0.05, SPECTRUM[(s * 2 + k / 4) % SPECTRUM.length], alpha * 0.6F);
                prev = p;
            }
        }
        // Where it lands: a molten pool, a ring of heat and see-through flames that rise with focus.
        Vec3 ground = spot.add(0, 0.06, 0);
        TertiaryFx.groundGlow(pose, buffers, ground, w * 2.6, outer, alpha * 0.7F);
        TertiaryFx.groundGlow(pose, buffers, ground.add(0, 0.01, 0), w * 1.2, 0xFFFFFF, alpha);
        TertiaryFx.ring(pose, light, ground, w * (1.05 + 0.1 * Mth.sin(t * 0.8F)), 0.12, 40, mid, alpha * 0.8F);
        TertiaryFx.ring(pose, light, ground, w * 1.6 + (t * 0.12 % 1.0) * w, 0.06, 40, outer, alpha * 0.5F);
        int flames = 9;
        for (int k = 0; k < flames; k++) {
            double ang = k * Math.TAU / flames + t * 0.04;
            double rr = w * (0.9 + 0.25 * Math.sin(t * 0.3 + k * 2));
            Vec3 at = ground.add(Math.cos(ang) * rr, 0, Math.sin(ang) * rr);
            float h = (float) ((0.9 + 1.8 * focus) * (0.8 + 0.3 * Math.sin(t * 0.5 + k)));
            TertiaryFx.flamePlane(pose, buffers, TertiaryFx.camera(), at, h * 0.45F, h, (float) Math.sin(t * 0.2 + k) * 8,
                    k % 2 == 0 ? mid : outer, alpha * 0.85F);
        }
        TertiaryFx.glowAt(pose, buffers, ground.add(0, 0.4, 0), (float) (w * 1.8), 0xFFFFFF, alpha * (0.5F + 0.4F * focus));
    }

    @Override
    public ResourceLocation getTextureLocation(BlackSunApertureEntity entity) {
        return TertiaryFx.WHITE;
    }
}
