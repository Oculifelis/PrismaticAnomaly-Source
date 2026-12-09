package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.RefractionLoomEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;

/**
 * Pins of crystal hammer into the ground in a fan, wires of coloured light race from the near pins to the far ones and
 * cross, tremble and go white as they tighten, then break in a flash and fall apart in glinting pieces.
 */
public class RefractionLoomRenderer extends EntityRenderer<RefractionLoomEntity> {
    private int shook = -1;

    public RefractionLoomRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(RefractionLoomEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(RefractionLoomEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.age() + partial;
        VertexConsumer lightVc = TertiaryFx.light(buffers);
        float tension = Mth.clamp((t - RefractionLoomEntity.STRING) / (RefractionLoomEntity.SNAP - RefractionLoomEntity.STRING), 0, 1);
        boolean snapped = t >= RefractionLoomEntity.SNAP;
        float after = snapped ? (t - RefractionLoomEntity.SNAP) / (RefractionLoomEntity.END - RefractionLoomEntity.SNAP) : 0;
        float alpha = snapped ? 1 - after : Mth.clamp(t / 3F, 0, 1);
        if (alpha <= 0.01F) return;

        // Fan outline scored on the ground while the wires tighten.
        if (!snapped) {
            Vec3 prevNear = null, prevFar = null;
            for (int k = 0; k <= 30; k++) {
                double a = Math.toRadians(e.yaw()) + (k / 30.0 - 0.5) * RefractionLoomEntity.SPAN;
                Vec3 nearP = new Vec3(-Math.sin(a) * RefractionLoomEntity.NEAR, 0.05, Math.cos(a) * RefractionLoomEntity.NEAR);
                Vec3 farP = new Vec3(-Math.sin(a) * RefractionLoomEntity.FAR, 0.05, Math.cos(a) * RefractionLoomEntity.FAR);
                if (prevNear != null) {
                    beam(pose, lightVc, prevNear, nearP, 0.06, 0xFFFFFF, alpha * 0.4F * (0.4F + tension));
                    beam(pose, lightVc, prevFar, farP, 0.1, SPECTRUM[k % SPECTRUM.length], alpha * 0.5F * (0.3F + tension));
                }
                prevNear = nearP;
                prevFar = farP;
            }
        }

        for (int i = 0; i < RefractionLoomEntity.PINS; i++) {
            int j = RefractionLoomEntity.partner(i);
            Vec3 a = e.pin(i, false), b = e.pin(j, true);
            int color = SPECTRUM[i % SPECTRUM.length];
            // Pins drop in from above, near ones first, then far ones as their wire arrives.
            float nearIn = Mth.clamp((t - i * 0.5F) / 4F, 0, 1);
            float wireStart = 2 + i * 0.6F;
            float reach = Mth.clamp((t - wireStart) / (RefractionLoomEntity.STRING - wireStart), 0, 1);
            float farIn = Mth.clamp((reach - 0.85F) / 0.15F, 0, 1);
            pin(pose, buffers, a, nearIn, color, alpha);
            pin(pose, buffers, b, farIn, color, alpha);
            if (snapped) {
                fragments(pose, lightVc, a, b, i, after, color, alpha);
                continue;
            }
            if (reach <= 0) continue;
            Vec3 tip = a.lerp(b, PrismaticFxHelper.easeOutCubic(reach));
            // A taut wire trembles: a standing wave whose speed and height climb toward the snap.
            Vec3 along = b.subtract(a);
            Vec3 side = along.cross(new Vec3(0, 1, 0)).normalize();
            int segs = 14;
            Vec3 prev = a;
            int wireColor = TertiaryFx.mix(color, 0xFFFFFF, tension * tension);
            float width = 0.07F + 0.04F * tension;
            for (int k = 1; k <= segs; k++) {
                double f = k / (double) segs;
                if (f > reach) break;
                double amp = 0.16 * tension * Math.sin(f * Math.PI) * Math.sin(t * (1.2 + tension * 2.5) + i);
                Vec3 p = a.add(along.scale(f)).add(side.scale(amp)).add(0, amp * 0.5, 0);
                beam(pose, lightVc, prev, p, width * 3.2, color, alpha * 0.45F);
                beam(pose, lightVc, prev, p, width, wireColor, alpha);
                prev = p;
            }
            if (reach < 1) TertiaryFx.glowAt(pose, buffers, tip, 0.9F, 0xFFFFFF, alpha);
        }

        // Weft: cross threads between neighbouring wires, so the fan reads as one strung web.
        if (!snapped) {
            float weftIn = Mth.clamp((t - RefractionLoomEntity.STRING * 0.7F) / 6F, 0, 1);
            if (weftIn > 0) {
                // Concentric arcs strung across the fan, like the spiral of a web.
                for (int r = 0; r < 5; r++) {
                    double rr = RefractionLoomEntity.NEAR + (RefractionLoomEntity.FAR - RefractionLoomEntity.NEAR) * (r + 1) / 6.0;
                    double tremble = 0.1 * tension * Math.sin(t * (1.5 + 2.5 * tension) + r);
                    Vec3 prevP = null;
                    for (int k = 0; k <= 32; k++) {
                        double a = Math.toRadians(e.yaw()) + (k / 32.0 - 0.5) * RefractionLoomEntity.SPAN;
                        double y = 0.8 + 0.35 * r / 5.0 + tremble * Math.sin(k * Math.PI / 32);
                        Vec3 p = new Vec3(-Math.sin(a) * rr, y, Math.cos(a) * rr);
                        if (prevP != null) {
                            int c = TertiaryFx.mix(SPECTRUM[(k / 3 + r) % SPECTRUM.length], 0xFFFFFF, 0.3F + 0.55F * tension);
                            beam(pose, lightVc, prevP, p, 0.045, c, alpha * weftIn * (0.55F + 0.4F * tension));
                        }
                        prevP = p;
                    }
                }
            }
        }

        if (snapped) {
            float flash = Mth.clamp(1 - (t - RefractionLoomEntity.SNAP) / 7F, 0, 1);
            if (flash > 0) {
                // Every wire flares white along its whole length the instant it breaks.
                for (int i = 0; i < RefractionLoomEntity.PINS; i++) {
                    Vec3 a = e.pin(i, false), b = e.pin(RefractionLoomEntity.partner(i), true);
                    beam(pose, lightVc, a, b, 0.25 * flash + 0.05, 0xFFFFFF, flash);
                    beam(pose, lightVc, a, b, 0.6 * flash, SPECTRUM[i % SPECTRUM.length], flash * 0.5F);
                }
                for (int i = 0; i < RefractionLoomEntity.PINS; i += 2) {
                    Vec3 mid = e.pin(i, false).lerp(e.pin(RefractionLoomEntity.partner(i), true), 0.5);
                    TertiaryFx.glowAt(pose, buffers, mid, 5.5F * flash, 0xFFFFFF, flash);
                }
            }
            // A shock line sweeps out across the fan and sparks spray from each break.
            float sweep = Mth.clamp((t - RefractionLoomEntity.SNAP) / 10F, 0, 1);
            if (sweep < 1) {
                double rr = RefractionLoomEntity.NEAR + (RefractionLoomEntity.FAR + 2 - RefractionLoomEntity.NEAR) * PrismaticFxHelper.easeOutCubic(sweep);
                Vec3 prevP = null;
                for (int k = 0; k <= 30; k++) {
                    double a = Math.toRadians(e.yaw()) + (k / 30.0 - 0.5) * RefractionLoomEntity.SPAN;
                    Vec3 p = new Vec3(-Math.sin(a) * rr, 0.1, Math.cos(a) * rr);
                    if (prevP != null) beam(pose, lightVc, prevP, p, 0.22, SPECTRUM[k % SPECTRUM.length], alpha * (1 - sweep));
                    prevP = p;
                }
                for (int i = 0; i < RefractionLoomEntity.PINS; i++) {
                    Vec3 mid = e.pin(i, false).lerp(e.pin(RefractionLoomEntity.partner(i), true), 0.5);
                    for (int k = 0; k < 6; k++) {
                        double ang = k * Math.TAU / 6 + i;
                        Vec3 dir = new Vec3(Math.cos(ang), 0.6 + 0.4 * Math.sin(k * 1.7 + i), Math.sin(ang)).normalize();
                        Vec3 from = mid.add(dir.scale(0.3 + 2.6 * sweep));
                        beam(pose, lightVc, from, from.add(dir.scale(0.9 * (1 - sweep) + 0.1)), 0.05, SPECTRUM[(i + k) % SPECTRUM.length], alpha * (1 - sweep));
                    }
                }
            }
            if (shook != e.getId()) {
                shook = e.getId();
                PrismaticCameraShake.trigger(0.45F, 8);
            }
        }
    }

    private static void pin(PoseStack pose, MultiBufferSource buffers, Vec3 top, float in, int color, float alpha) {
        if (in <= 0) return;
        float drop = (1 - PrismaticFxHelper.easeOutCubic(in)) * 3F;
        Vec3 base = new Vec3(top.x, 0, top.z);
        double h = top.y + 0.35;
        Vec3 from = base.add(0, h + drop, 0);
        TertiaryFx.crystal(pose, buffers, from.add(0, 0.5, 0), new Vec3(0, -h - 0.75, 0), 0.24, 4, 0.4, 0.3F, color, alpha * in);
        TertiaryFx.glowAt(pose, buffers, top.add(0, drop, 0), 0.9F, color, alpha * in);
        if (in >= 1) TertiaryFx.groundGlow(pose, buffers, base.add(0, 0.04, 0), 1.1, color, alpha * 0.7F);
    }

    /** After the snap each wire is six pieces that spring apart, spin and drop. */
    private static void fragments(PoseStack pose, VertexConsumer lightVc, Vec3 a, Vec3 b, int wire,
                                  float after, int color, float alpha) {
        Vec3 along = b.subtract(a);
        Vec3 side = along.cross(new Vec3(0, 1, 0)).normalize();
        float k2 = after * after;
        for (int k = 0; k < 6; k++) {
            double f0 = k / 6.0, f1 = (k + 1) / 6.0;
            Vec3 mid = a.add(along.scale((f0 + f1) / 2));
            double sign = ((k + wire) % 2 == 0) ? 1 : -1;
            Vec3 move = side.scale(sign * after * (0.8 + 0.3 * k)).add(0, after * 1.4 - k2 * 3.2, 0);
            double spin = after * (3 + k) * sign;
            Vec3 half = along.scale((f1 - f0) * 0.5 * (1 - after * 0.5));
            Vec3 rot = half.scale(Math.cos(spin)).add(new Vec3(0, half.length(), 0).scale(Math.sin(spin)));
            Vec3 c = mid.add(move);
            beam(pose, lightVc, c.subtract(rot), c.add(rot), 0.07, TertiaryFx.mix(0xFFFFFF, color, after), alpha);
            beam(pose, lightVc, c.subtract(rot), c.add(rot), 0.2, color, alpha * 0.35F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(RefractionLoomEntity entity) {
        return TertiaryFx.WHITE;
    }
}
