package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.SpectralGyreEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.quad;

/**
 * A funnel of rainbow ribbons that screw upward and widen toward the crown, a pale glass skin between them, shards of
 * hardlight caught in the wind and a scoured ring where it touches the ground.
 */
public class SpectralGyreRenderer extends EntityRenderer<SpectralGyreEntity> {
    private static final int STRANDS = 11;
    private static final int SEGMENTS = 30;

    public SpectralGyreRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(SpectralGyreEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(SpectralGyreEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.age() + partial;
        float grow = PrismaticFxHelper.easeOutCubic(Mth.clamp(t / SpectralGyreEntity.GROW, 0, 1));
        float fade = Mth.clamp((e.duration() - t) / SpectralGyreEntity.FADE, 0, 1);
        float alpha = Math.min(grow, fade);
        if (alpha <= 0.01F) return;
        // While forming the funnel climbs from the ground; while fading it unwinds from the top and thins.
        float top = SpectralGyreEntity.HEIGHT * grow * (0.4F + 0.6F * fade);
        float spin = t * 0.32F;

        VertexConsumer lightVc = TertiaryFx.light(buffers);
        VertexConsumer glass = TertiaryFx.glass(buffers);

        // Pale glass skin: a faint, banded shell so the funnel reads as a solid shape against bright sky.
        for (int band = 0; band < 3; band++) {
            float bandSpin = spin * (band == 0 ? 0.7F : band == 1 ? -0.45F : 0.95F);
            for (int k = 0; k < SEGMENTS; k++) {
                double y0 = top * k / SEGMENTS, y1 = top * (k + 1) / SEGMENTS;
                double r0 = SpectralGyreEntity.radiusAt(y0) * (band == 0 ? 0.95 : band == 1 ? 0.66 : 0.4);
                double r1 = SpectralGyreEntity.radiusAt(y1) * (band == 0 ? 0.95 : band == 1 ? 0.66 : 0.4);
                int sides = 24;
                for (int s = 0; s < sides; s++) {
                    if ((s + k / 3 + band) % 4 == 0) continue; // leave gaps so it looks like torn cloud, not a cone
                    double a0 = bandSpin + s * Math.TAU / sides + y0 * 0.2, a1 = bandSpin + (s + 1) * Math.TAU / sides + y0 * 0.2;
                    double b0 = bandSpin + s * Math.TAU / sides + y1 * 0.2, b1 = bandSpin + (s + 1) * Math.TAU / sides + y1 * 0.2;
                    int c = TertiaryFx.mix(0xE8F4FF, SPECTRUM[(s + k / 4) % SPECTRUM.length], 0.5F);
                    float fall = 1 - (float) k / SEGMENTS;
                    quad(pose, glass, ring(r0, a0, y0), ring(r0, a1, y0), ring(r1, b1, y1), ring(r1, b0, y1),
                            c, alpha * (band == 0 ? 0.22F : band == 1 ? 0.16F : 0.12F) * (0.55F + fall));
                }
            }
        }

        // Rainbow ribbons: each a twisted strip whose pitch tightens near the ground and loosens toward the crown.
        for (int s = 0; s < STRANDS; s++) {
            int color = SPECTRUM[s % SPECTRUM.length];
            double phase = s * Math.TAU / STRANDS;
            Vec3 prevIn = null, prevOut = null;
            for (int k = 0; k <= SEGMENTS; k++) {
                double f = k / (double) SEGMENTS;
                double y = top * f;
                double r = SpectralGyreEntity.radiusAt(y) * (0.78 + 0.12 * Math.sin(t * 0.21 + s + f * 6));
                double ang = phase + spin * (1.4 - 0.6 * f) + f * 7.5;
                double width = 0.25 + 0.65 * f;
                Vec3 in = ring(r - width * 0.5, ang, y - width * 0.6);
                Vec3 out = ring(r + width * 0.5, ang, y + width * 0.6);
                if (prevIn != null) {
                    float a = alpha * (0.3F + 0.25F * (float) f) * edgeFade(f);
                    quad(pose, lightVc, prevIn, prevOut, out, in, color, a);
                    beam(pose, lightVc, prevOut, out, 0.06, TertiaryFx.mix(color, 0xFFFFFF, 0.25F), a * 1.4F);
                }
                prevIn = in;
                prevOut = out;
            }
        }

        // A white-hot core thread up the middle, wobbling as the vortex wanders.
        Vec3 prev = null;
        for (int k = 0; k <= 16; k++) {
            double f = k / 16.0;
            Vec3 p = new Vec3(Math.sin(t * 0.17 + f * 5) * 0.35 * f, top * 0.92 * f, Math.cos(t * 0.13 + f * 4) * 0.35 * f);
            if (prev != null) beam(pose, lightVc, prev, p, 0.18 + 0.12 * f, 0xFFFFFF, alpha * 0.45F);
            prev = p;
        }

        // Shards and motes swept around the wall.
        RandomSource rng = RandomSource.create(e.getId() * 3121L);
        for (int k = 0; k < 54; k++) {
            double h = rng.nextDouble();
            double speed = 0.12 + rng.nextDouble() * 0.1;
            double ang = rng.nextDouble() * Math.TAU + t * speed * (1.6 - h);
            double y = (h * top + t * (0.05 + rng.nextDouble() * 0.08)) % Math.max(1, top);
            double r = SpectralGyreEntity.radiusAt(y) * (0.85 + rng.nextDouble() * 0.3);
            Vec3 at = ring(r, ang, y);
            int c = SPECTRUM[k % SPECTRUM.length];
            if (k % 3 == 0) {
                Vec3 axis = new Vec3(Math.cos(ang + 1.3), 0.5, Math.sin(ang + 1.3)).normalize().scale(0.45 + rng.nextDouble() * 0.4);
                TertiaryFx.crystal(pose, buffers, at, axis, 0.16, 4, 0.45, (float) (t * 0.3 + k), c, alpha * 0.9F);
            } else {
                Vec3 tail = ring(r, ang - 0.25, y - 0.1);
                beam(pose, lightVc, tail, at, 0.07, c, alpha * 0.85F);
            }
        }

        // Crown: a bright ragged rim where the funnel spills out.
        if (top > 2) {
            double crownR = SpectralGyreEntity.radiusAt(top);
            pose.pushPose();
            pose.translate(0, top, 0);
            for (int k = 0; k < 3; k++) {
                PrismaticLightGeometry.halo(pose, lightVc, crownR * (0.75 + 0.15 * k), 0.22, k * 0.3 - 0.3, 44,
                        SPECTRUM[(k * 2 + (int) (t * 0.1)) % SPECTRUM.length], alpha * 0.45F);
            }
            pose.popPose();
        }

        // Ground contact: scoured rings, a dust glow, and a skirt of spray that never quite settles.
        Vec3 ground = new Vec3(0, 0.05, 0);
        TertiaryFx.groundGlow(pose, buffers, ground, 6.5, 0xBFE8FF, alpha * 0.6F);
        TertiaryFx.groundGlow(pose, buffers, ground.add(0, 0.01, 0), 1.8, 0xFFFFFF, alpha * 0.7F);
        for (int k = 0; k < 3; k++) {
            double rr = 2.0 + ((t * 0.09 + k / 3.0) % 1.0) * 6.5;
            float ra = alpha * 0.7F * (1 - (float) ((rr - 2.0) / 6.5));
            TertiaryFx.ring(pose, lightVc, ground, rr, 0.16, 48, SPECTRUM[(k * 3) % SPECTRUM.length], ra);
        }
        for (int k = 0; k < 14; k++) {
            double ang = k * Math.TAU / 14 + spin * 1.3;
            Vec3 a = ring(1.3, ang, 0.1);
            Vec3 b = ring(3.6 + 0.8 * Math.sin(t * 0.4 + k), ang + 0.5, 0.9 + 0.4 * Math.sin(t * 0.3 + k * 2));
            beam(pose, lightVc, a, b, 0.08, 0xE8F4FF, alpha * 0.5F);
        }
        TertiaryFx.glowAt(pose, buffers, new Vec3(0, 1.2, 0), 3.2F, 0xFFFFFF, alpha * 0.35F);
    }

    private static float edgeFade(double f) {
        return (float) Math.min(1, Math.min(f * 8, (1 - f) * 5 + 0.25));
    }

    private static Vec3 ring(double radius, double angle, double y) {
        return new Vec3(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    @Override
    public ResourceLocation getTextureLocation(SpectralGyreEntity entity) {
        return TertiaryFx.WHITE;
    }
}
