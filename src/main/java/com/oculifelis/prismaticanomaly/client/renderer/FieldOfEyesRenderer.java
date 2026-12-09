package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.FieldOfEyesEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;

/**
 * Eyes of light open across the ground one after another: lids of white-hot light with ragged, flickering edges, a
 * turning spectral iris with a slit pupil that follows whoever is nearest, and colour bleeding out over the ground.
 * When one fires, a column of light grows up out of the iris and the eye squeezes shut, then opens again.
 */
public class FieldOfEyesRenderer extends EntityRenderer<FieldOfEyesEntity> {
    private static final int STEPS = 14;
    private final Map<Integer, double[]> grounds = new HashMap<>();

    public FieldOfEyesRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(FieldOfEyesEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    private double[] grounds(FieldOfEyesEntity e) {
        double[] g = grounds.get(e.getId());
        if (g != null) return g;
        if (grounds.size() > 16) grounds.clear();
        g = new double[FieldOfEyesEntity.EYES];
        for (int i = 0; i < g.length; i++) {
            double[] s = FieldOfEyesEntity.eye(e.seed(), i);
            g[i] = TertiaryFx.groundY(e.level(), e.getX() + s[0], e.getY(), e.getZ() + s[1]) - e.getY();
        }
        grounds.put(e.getId(), g);
        return g;
    }

    @Override
    public void render(FieldOfEyesEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.age() + partial;
        float closing = Mth.clamp((e.duration() - t) / FieldOfEyesEntity.CLOSE, 0, 1);
        double[] g = grounds(e);
        VertexConsumer lightVc = TertiaryFx.light(buffers);
        VertexConsumer glass = TertiaryFx.glass(buffers);
        Vec3 here = new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()), Mth.lerp(partial, e.zo, e.getZ()));

        // The field's edge draws itself round at the start, a thin ring of white with a spectrum shimmer inside it.
        float edge = Mth.clamp(t / 14F, 0, 1);
        if (edge > 0 && closing > 0) {
            int segs = 96;
            for (int k = 0; k < segs * edge; k++) {
                double a0 = k * Math.TAU / segs, a1 = (k + 1) * Math.TAU / segs;
                double r = FieldOfEyesEntity.RADIUS + 0.6;
                Vec3 p0 = new Vec3(-Math.sin(a0) * r, 0.08, Math.cos(a0) * r), p1 = new Vec3(-Math.sin(a1) * r, 0.08, Math.cos(a1) * r);
                beam(pose, lightVc, p0, p1, 0.05, 0xFFFFFF, 0.55F * closing);
                beam(pose, lightVc, p0.scale(0.97), p1.scale(0.97), 0.1, SPECTRUM[(k / 4 + (int) (t * 0.1F)) % SPECTRUM.length], 0.3F * closing);
            }
        }

        List<LivingEntity> watched = e.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(e.getX(), e.getY(), e.getZ(), e.getX(), e.getY(), e.getZ()).inflate(FieldOfEyesEntity.RADIUS + 8, 6, FieldOfEyesEntity.RADIUS + 8),
                l -> l.isAlive() && l.getId() != e.ownerId() && !l.isSpectator());

        for (int i = 0; i < FieldOfEyesEntity.EYES; i++) {
            double[] s = FieldOfEyesEntity.eye(e.seed(), i);
            float sinceOpen = (float) (t - s[3]);
            if (sinceOpen < 0) continue;
            Vec3 c = new Vec3(s[0], g[i] + 0.03, s[1]);
            float size = (float) s[2];
            int iris = SPECTRUM[i % SPECTRUM.length];
            float sinceFire = t - e.firedAt[i];

            // How open the lids are: they part with a slit of light, blink after firing, and close at the end.
            float open = PrismaticFxHelper.easeOutBack(Mth.clamp((sinceOpen - 3) / 6F, 0, 1));
            if (sinceFire >= 0 && sinceFire < 10) open *= blink(sinceFire);
            float idle = (float) (((t + i * 37) % (70 + (i * 13) % 55)));
            if (idle < 6) open *= 1 - Mth.sin(idle / 6F * Mth.PI) * 0.95F;
            open *= closing;
            float appear = Mth.clamp(sinceOpen / 3F, 0, 1) * Mth.clamp(closing * 1.5F, 0, 1);

            // Long axis of the eye: turned slightly toward the nearest watched creature.
            LivingEntity seen = nearest(watched, here.add(c));
            Vec3 look = seen == null ? null : seen.position().subtract(here.add(c)).multiply(1, 0, 1);
            double turn = s[4] + (look != null ? Math.sin(t * 0.02 + i) * 0.1 : Math.sin(t * 0.03 + i) * 0.3);
            Vec3 ax = new Vec3(Math.cos(turn), 0, Math.sin(turn));
            Vec3 ay = new Vec3(-Math.sin(turn), 0, Math.cos(turn));
            double len = 1.1 * size, half = 0.55 * size;

            float flick = 0.85F + 0.15F * Mth.sin(t * 0.31F + i * 1.9F) * Mth.sin(t * 0.17F + i);
            // Spectral light bleeding out over the ground round the eye.
            TertiaryFx.groundGlow(pose, buffers, c.add(0, 0.005, 0), len * 2.4, iris, appear * 0.55F * flick);
            // A deep, saturated pool under the eye with a soft ragged edge, so it holds against grass by day.
            Vec3[] pool = loop(c.add(0, 0.006, 0), ax, ay, len * 1.5, half * 1.75, t, i, 0.12);
            fan(pose, glass, c.add(0, 0.006, 0), pool, TertiaryFx.mix(iris, 0x14062A, 0.62F), appear * 0.72F, TertiaryFx.mix(iris, 0x14062A, 0.3F), 0F);
            // Seam of light along the shut lids, before and while the eye opens.
            TertiaryFx.softBeam(pose, TertiaryFx.veil(buffers), c.add(ax.scale(-len * 1.1)).add(0, 0.03, 0), c.add(ax.scale(len * 1.1)).add(0, 0.03, 0),
                    0.22 * size, TertiaryFx.mix(iris, 0xFFFFFF, 0.45F), appear * (1 - open * 0.7F) * flick);
            Vec3 ic = c.add(0, 0.02, 0);
            if (open > 0.02F) {
                Vec3 base = c.add(0, 0.01, 0);
                Vec3[] eyeLoop = loop(base, ax, ay, len, half * open, t, i, 0.07);
                // Inside of the eye: a dark, lit-from-within hollow.
                fan(pose, glass, base, eyeLoop, TertiaryFx.mix(iris, 0x0A0316, 0.8F), appear * 0.85F, TertiaryFx.mix(iris, 0x0A0316, 0.45F), appear * 0.6F);
                // Lids of pure light: a white-hot inner rim fading out to the eye's colour and then to nothing.
                band(pose, lightVc, base.add(0, 0.002, 0), eyeLoop, 0.78, 1.0, TertiaryFx.mix(iris, 0xFFFFFF, 0.2F), 0F,
                        TertiaryFx.mix(iris, 0xFFFFFF, 0.75F), appear * flick);
                band(pose, lightVc, base.add(0, 0.002, 0), eyeLoop, 1.0, 1.55, iris, appear * 0.85F * flick, iris, 0F);
                // Iris and pupil follow the watched creature inside the eye.
                Vec3 shift = Vec3.ZERO;
                if (look != null && look.lengthSqr() > 1.0E-4) {
                    Vec3 d = look.normalize();
                    shift = ax.scale(d.dot(ax) * len * 0.3).add(ay.scale(d.dot(ay) * half * open * 0.25));
                }
                double ir = 0.36 * size;
                double irY = Math.min(ir, half * open * 0.95);
                ic = c.add(shift).add(0, 0.02, 0);
                float hueSpin = t * 0.04F + i * 0.13F;
                iris(pose, lightVc, ic, ax, ay, ir, irY, hueSpin, appear);
                // The slit: dark, with a hot rim, narrowing to a thread when the eye fires.
                float dilate = sinceFire >= 0 && sinceFire < 14 ? 0.35F + 0.65F * (sinceFire / 14F) : 1F;
                double px = ir * 0.2 * dilate, py = irY * 0.88;
                Vec3[] slit = new Vec3[24];
                for (int k = 0; k < slit.length; k++) {
                    double a = k * Math.TAU / slit.length;
                    slit[k] = ic.add(0, 0.006, 0).add(ax.scale(Math.cos(a) * px)).add(ay.scale(Math.sin(a) * py));
                }
                band(pose, lightVc, ic.add(0, 0.005, 0), slit, 1.0, 1.9, 0xFFFFFF, appear * 0.9F, TertiaryFx.hue(hueSpin, 1F, 1F), 0F);
                fan(pose, glass, ic.add(0, 0.008, 0), slit, 0x07020F, appear * 0.95F, 0x1A0830, appear * 0.8F);
                // Glint.
                TertiaryFx.glowAt(pose, buffers, ic.add(ax.scale(-ir * 0.4)).add(ay.scale(irY * 0.4)).add(0, 0.05, 0), (float) (ir * 0.5), 0xFFFFFF, appear * 0.8F);
                // Motes of light lifting off the lids.
                for (int k = 0; k < 3; k++) {
                    float life = (float) (((t * 0.025 + k / 3.0 + i * 0.211) % 1.0));
                    int at = (k * 7 + i * 3) % eyeLoop.length;
                    Vec3 m = eyeLoop[at].add(0, 0.1 + life * 1.6 * size, 0);
                    TertiaryFx.glowAt(pose, buffers, m, (float) (0.18 * size * (1 - life * 0.5)), SPECTRUM[(i + k) % SPECTRUM.length], appear * open * (1 - life));
                }
            }

            // The beam: a thick shaft in the eye's own colour around a white-hot core, a flare on the eye and a flash
            // on whatever it struck. It holds at full strength, then thins away.
            if (sinceFire >= 0 && sinceFire < FieldOfEyesEntity.BEAM) {
                float b = Mth.clamp((FieldOfEyesEntity.BEAM - sinceFire) / 6F, 0, 1);
                float rise = Mth.clamp(sinceFire / 2F, 0, 1);
                float pulse = 0.9F + 0.1F * Mth.sin(t * 1.3F + i);
                double w = (0.55 + 0.25 * size) * b * pulse;
                Vec3 top = ic.add(0, 1 + 11 * rise, 0);
                int deep = TertiaryFx.mix(iris, 0x000000, 0.15F);
                // Coloured body, alpha-blended so the hue holds against a bright sky.
                // It grows out of the iris: narrow at the eye, flaring to full width a little way up.
                Vec3 neck = ic.add(0, Math.min(1.2, 0.2 + 1.0 * rise), 0);
                TertiaryFx.column(pose, lightVc, ic, neck, w * 0.3, w * 0.78, 12, t * 0.4F, iris, 0.9F * b);
                TertiaryFx.column(pose, glass, neck, top, w, w * 0.8, 16, t * 0.4F, deep, 0.45F * b);
                TertiaryFx.column(pose, lightVc, neck, top, w * 0.78, w * 0.62, 14, -t * 0.3F, iris, 0.9F * b);
                // White core.
                TertiaryFx.column(pose, lightVc, ic, top, w * 0.32 + 0.04, w * 0.26 + 0.03, 10, -t * 0.5F, 0xFFFFFF, b);
                // Flare on the eye.
                float flare = sinceFire < 3 ? 1.5F - sinceFire / 6F : 1F;
                TertiaryFx.glowAt(pose, buffers, ic.add(0, 0.35, 0), 2.0F * size * flare * b, 0xFFFFFF, b);
                TertiaryFx.glowAt(pose, buffers, ic.add(0, 0.3, 0), 3.0F * size * flare * b, iris, b * 0.9F);
                TertiaryFx.ring(pose, lightVc, c.add(0, 0.05, 0), len * (1.1 + (1 - b) * 1.4 + Math.min(1, sinceFire / 4F) * 0.6), 0.2 * b, 32, iris, b);
                TertiaryFx.glowAt(pose, buffers, top, 1.2F * b, iris, b * 0.85F);
                // Hit flash on the creature standing in the beam.
                LivingEntity hit = inBeam(watched, here.add(c));
                if (hit != null) {
                    Vec3 at = new Vec3(Mth.lerp(partial, hit.xo, hit.getX()), Mth.lerp(partial, hit.yo, hit.getY()) + hit.getBbHeight() * 0.55,
                            Mth.lerp(partial, hit.zo, hit.getZ())).subtract(here);
                    float hf = sinceFire < 5 ? 1F - sinceFire / 10F : 0.5F;
                    TertiaryFx.glowAt(pose, buffers, at, 3.2F * hf * b, iris, b);
                    TertiaryFx.glowAt(pose, buffers, at, 1.8F * hf * b, 0xFFFFFF, b);
                    TertiaryFx.ring(pose, lightVc, at, w + 0.35 + (1 - hf) * 1.6, 0.16 * b, 28, 0xFFFFFF, b * hf);
                    TertiaryFx.ring(pose, lightVc, at.subtract(0, hit.getBbHeight() * 0.3, 0), w + 0.25 + (1 - hf) * 1.0, 0.12 * b, 28, iris, b * hf);
                }
            }
        }
    }

    private static float blink(float since) {
        if (since < 2) return 1 - since / 2F;
        if (since < 4) return 0;
        return Mth.clamp((since - 4) / 6F, 0, 1);
    }

    /** The creature standing in an eye's beam, if any. */
    private static LivingEntity inBeam(List<LivingEntity> list, Vec3 eye) {
        for (LivingEntity l : list) {
            double dx = l.getX() - eye.x, dz = l.getZ() - eye.z, dy = l.getY() - eye.y;
            if (dx * dx + dz * dz <= 1.6 * 1.6 && dy > -2.5 && dy < 5) return l;
        }
        return null;
    }

    private static LivingEntity nearest(List<LivingEntity> list, Vec3 at) {
        LivingEntity best = null;
        double bestD = 14 * 14;
        for (LivingEntity l : list) {
            double d = l.position().distanceToSqr(at);
            if (d < bestD) {
                bestD = d;
                best = l;
            }
        }
        return best;
    }

    /** Lid shape: half-height at {@code u} in [-1, 1] along the long axis. */
    private static double lid(double u) {
        return Math.pow(Math.max(0, 1 - u * u), 0.8);
    }

    /** The outline of an eye shape, top lid then bottom lid, its edge shivering by {@code rag} of its size. */
    private static Vec3[] loop(Vec3 c, Vec3 ax, Vec3 ay, double len, double half, float t, int i, double rag) {
        Vec3[] out = new Vec3[STEPS * 2];
        for (int k = 0; k < STEPS * 2; k++) {
            boolean top = k < STEPS;
            double u = top ? -1 + 2.0 * k / STEPS : 1 - 2.0 * (k - STEPS) / STEPS;
            double h = lid(u) * half * (top ? 1 : -1);
            double j = 1 + rag * Mth.sin(t * 0.37F + k * 2.3F + i * 1.1F) * Mth.sin(t * 0.21F + k * 1.7F + i);
            out[k] = c.add(ax.scale(u * len * j)).add(ay.scale(h * j));
        }
        return out;
    }

    /** A fan from the centre out to a closed outline, its colour and alpha running from centre to edge. */
    private static void fan(PoseStack pose, VertexConsumer vc, Vec3 c, Vec3[] edge, int c0, float a0, int c1, float a1) {
        if (a0 <= 0.01F && a1 <= 0.01F) return;
        for (int k = 0; k < edge.length; k++) {
            Vec3 p = edge[k], q = edge[(k + 1) % edge.length];
            TertiaryFx.quad4(pose, vc, c, p, q, c, c0, c1, c1, c0, a0, a1, a1, a0);
        }
    }

    /** A band round an outline, from {@code in} to {@code out} times its distance from the centre. */
    private static void band(PoseStack pose, VertexConsumer vc, Vec3 c, Vec3[] edge, double in, double out, int cIn, float aIn, int cOut, float aOut) {
        if (aIn <= 0.01F && aOut <= 0.01F) return;
        for (int k = 0; k < edge.length; k++) {
            Vec3 p = edge[k].subtract(c), q = edge[(k + 1) % edge.length].subtract(c);
            TertiaryFx.quad4(pose, vc, c.add(p.scale(in)), c.add(q.scale(in)), c.add(q.scale(out)), c.add(p.scale(out)),
                    cIn, cIn, cOut, cOut, aIn, aIn, aOut, aOut);
        }
    }

    /** The iris: a white-hot heart running out through turning spectral fibres to a bright rim and a soft halo. */
    private static void iris(PoseStack pose, VertexConsumer vc, Vec3 c, Vec3 ax, Vec3 ay, double rx, double ry, float hue, float alpha) {
        int steps = 24;
        for (int k = 0; k < steps; k++) {
            double a0 = k * Math.TAU / steps, a1 = (k + 1) * Math.TAU / steps;
            Vec3 p0 = ax.scale(Math.cos(a0) * rx).add(ay.scale(Math.sin(a0) * ry));
            Vec3 p1 = ax.scale(Math.cos(a1) * rx).add(ay.scale(Math.sin(a1) * ry));
            int h0 = TertiaryFx.hue(hue + k / (float) steps, 1F, 1F), h1 = TertiaryFx.hue(hue + (k + 1) / (float) steps, 1F, 1F);
            int m0 = TertiaryFx.mix(h0, 0xFFFFFF, 0.55F), m1 = TertiaryFx.mix(h1, 0xFFFFFF, 0.55F);
            // heart to mid
            TertiaryFx.quad4(pose, vc, c, c.add(p0.scale(0.5)), c.add(p1.scale(0.5)), c, 0xFFFFFF, m0, m1, 0xFFFFFF, alpha, alpha, alpha, alpha);
            // mid to rim
            TertiaryFx.quad4(pose, vc, c.add(p0.scale(0.5)), c.add(p1.scale(0.5)), c.add(p1), c.add(p0), m0, m1, h1, h0,
                    alpha, alpha, alpha * 0.95F, alpha * 0.95F);
            // halo
            TertiaryFx.quad4(pose, vc, c.add(p0), c.add(p1), c.add(p1.scale(1.35)), c.add(p0.scale(1.35)), h0, h1, h1, h0,
                    alpha * 0.8F, alpha * 0.8F, 0F, 0F);
            // fibres
            if (k % 2 == 0) beam(pose, vc, c.add(p0.scale(0.4)), c.add(p0.scale(0.92)), 0.025, TertiaryFx.mix(h0, 0xFFFFFF, 0.3F), alpha * 0.5F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(FieldOfEyesEntity entity) {
        return TertiaryFx.WHITE;
    }
}
