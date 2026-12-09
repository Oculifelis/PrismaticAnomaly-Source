package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.quad;

/** Geometry shared by the fourth-ring spell renderers: hardlight crystals, solid glass panels and flame planes. */
final class TertiaryFx {
    static final ResourceLocation WHITE = PrismaticAnomalyMod.id("textures/fx/white.png");
    static final ResourceLocation FLAME = PrismaticAnomalyMod.id("textures/fx/spirit_flame.png");
    static final ResourceLocation SOFT = PrismaticAnomalyMod.id("textures/fx/mote_soft.png");
    /** Soft-edged ribbon of light: bright down the middle of u, fading to nothing at both sides, with faint filaments along v. */
    static final ResourceLocation VEIL = PrismaticAnomalyMod.id("textures/fx/wing_veil.png");

    private TertiaryFx() {}

    /** Alpha-blended, full-bright colour: gives glass bodies weight in daylight where pure additive light washes out. */
    static VertexConsumer glass(MultiBufferSource buffers) {
        return StableConsumer.of(buffers, PrismaticRenderTypes.translucentGlow(WHITE));
    }

    /** Additive full-bright light, safe to hold while other helpers switch buffers. */
    static VertexConsumer light(MultiBufferSource buffers) {
        return StableConsumer.of(buffers, PrismaticRenderTypes.softAdditiveGlow(WHITE));
    }

    static VertexConsumer flame(MultiBufferSource buffers) {
        return StableConsumer.of(buffers, PrismaticRenderTypes.softAdditiveGlow(FLAME));
    }

    static VertexConsumer flameBody(MultiBufferSource buffers) {
        return StableConsumer.of(buffers, PrismaticRenderTypes.translucentGlow(FLAME));
    }

    static VertexConsumer veil(MultiBufferSource buffers) {
        return StableConsumer.of(buffers, PrismaticRenderTypes.softAdditiveGlow(VEIL));
    }

    /** Alpha-blended soft ribbon: lays saturated colour under the additive light so the shape still reads against bright sky. */
    static VertexConsumer veilBody(MultiBufferSource buffers) {
        return StableConsumer.of(buffers, PrismaticRenderTypes.translucentGlow(VEIL));
    }

    static VertexConsumer soft(MultiBufferSource buffers) {
        return StableConsumer.of(buffers, PrismaticRenderTypes.softAdditiveGlow(SOFT));
    }

    /**
     * A quad with its own colour and alpha at each corner, so faces and ribbons can carry smooth gradients. Corners take
     * the texture's (0,0), (1,0), (1,1), (0,1) in order.
     */
    static void quad4(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                      int ca, int cb, int cc, int cd, float aa, float ab, float ac, float ad) {
        var last = pose.last();
        corner(last, out, a, 0, 0, ca, aa);
        corner(last, out, b, 1, 0, cb, ab);
        corner(last, out, c, 1, 1, cc, ac);
        corner(last, out, d, 0, 1, cd, ad);
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer out, Vec3 v, float u, float w, int color, float alpha) {
        int argb = Mth.clamp(Math.round(alpha * 255), 0, 255) << 24 | (color & 0xFFFFFF);
        out.addVertex(pose.pose(), (float) v.x, (float) v.y, (float) v.z)
                .setColor(argb).setUv(u, w).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .setLight(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    static int hue(float h, float sat, float value) {
        return Mth.hsvToRgb(((h % 1) + 1) % 1, sat, value);
    }

    static int mix(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        int r = Math.round(Mth.lerp(t, a >> 16 & 0xFF, b >> 16 & 0xFF));
        int g = Math.round(Mth.lerp(t, a >> 8 & 0xFF, b >> 8 & 0xFF));
        int bl = Math.round(Mth.lerp(t, a & 0xFF, b & 0xFF));
        return r << 16 | g << 8 | bl;
    }

    /**
     * A faceted crystal from {@code base} along {@code axis}: a ring of {@code sides} faces that tapers to a point over its
     * last {@code tip} fraction. Faces are tinted glass, edges are additive light with a white core line.
     */
    static void crystal(PoseStack pose, MultiBufferSource buffers, Vec3 base, Vec3 axis, double radius, int sides,
                        double tip, float twist, int color, float alpha) {
        if (alpha <= 0.01F || axis.lengthSqr() < 1.0E-6) return;
        Vec3 dir = axis.normalize();
        Vec3 u = dir.cross(Math.abs(dir.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 v = dir.cross(u);
        Vec3 shoulder = base.add(axis.scale(1 - tip));
        Vec3 point = base.add(axis);
        Vec3[] low = new Vec3[sides];
        Vec3[] high = new Vec3[sides];
        for (int i = 0; i < sides; i++) {
            double a = twist + i * Math.TAU / sides;
            Vec3 off = u.scale(Math.cos(a) * radius).add(v.scale(Math.sin(a) * radius));
            low[i] = base.add(off.scale(0.82));
            high[i] = shoulder.add(off);
        }
        VertexConsumer glass = glass(buffers);
        int dark = mix(color, 0x000000, 0.35F);
        for (int i = 0; i < sides; i++) {
            int j = (i + 1) % sides;
            int face = (i % 2 == 0) ? color : dark;
            quad(pose, glass, low[i], low[j], high[j], high[i], face, alpha * 0.55F);
            quad(pose, glass, high[i], high[j], point, point, mix(face, 0xFFFFFF, 0.25F), alpha * 0.62F);
        }
        VertexConsumer light = light(buffers);
        double edge = Math.max(0.012, radius * 0.07);
        for (int i = 0; i < sides; i++) {
            beam(pose, light, low[i], high[i], edge, color, alpha * 0.9F);
            beam(pose, light, high[i], point, edge, mix(color, 0xFFFFFF, 0.5F), alpha);
        }
        beam(pose, light, base.add(axis.scale(0.05)), point.subtract(axis.scale(0.04)), edge * 1.6, 0xFFFFFF, alpha * 0.55F);
    }

    private static final Vec3 KEY_LIGHT = new Vec3(-0.35, 1, 0.25).normalize();

    /**
     * A smooth faceted crystal from {@code a} to {@code b} with no outline. Its cross-section is a ring of {@code sides}
     * facets whose radius follows {@code radius} at the fractions {@code at} along the axis, squashed to {@code flat} across
     * {@code hint}'s normal. Each facet takes its own tone from a top-left key light, the tones run in a smooth gradient
     * along the length, and a soft core of light glows through the middle.
     */
    static void spindle(PoseStack pose, VertexConsumer glass, VertexConsumer soft, Vec3 a, Vec3 b, Vec3 hint, double[] at,
                        double[] radius, double flat, int sides, int lit, int shade, int core, float alpha) {
        spindle(pose, glass, soft, a, b, hint, at, radius, flat, sides, lit, shade, core, alpha, 0.42F);
    }

    /** As {@link #spindle} with a set face opacity, higher for crystal that should read as solid. */
    static void spindle(PoseStack pose, VertexConsumer glass, VertexConsumer soft, Vec3 a, Vec3 b, Vec3 hint, double[] at,
                        double[] radius, double flat, int sides, int lit, int shade, int core, float alpha, float opacity) {
        Vec3 axis = b.subtract(a);
        if (alpha <= 0.01F || axis.lengthSqr() < 1.0E-6) return;
        Vec3 d = axis.normalize();
        Vec3 u = hint.subtract(d.scale(hint.dot(d)));
        if (u.lengthSqr() < 1.0E-6) u = d.cross(Math.abs(d.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0));
        u = u.normalize();
        Vec3 v = d.cross(u).normalize();
        int n = at.length;
        Vec3[][] ring = new Vec3[n][sides];
        double rMax = 0;
        for (int i = 0; i < n; i++) {
            rMax = Math.max(rMax, radius[i]);
            Vec3 c = a.add(axis.scale(at[i]));
            for (int k = 0; k < sides; k++) {
                double ang = (k + 0.5) * Math.TAU / sides;
                ring[i][k] = c.add(u.scale(Math.cos(ang) * radius[i])).add(v.scale(Math.sin(ang) * radius[i] * flat));
            }
        }
        for (int i = 0; i < n - 1; i++) {
            Vec3 c0 = a.add(axis.scale(at[i]));
            // brightest through the body of the crystal, a little darker toward its points
            float g0 = (float) (radius[i] / rMax), g1 = (float) (radius[i + 1] / rMax);
            for (int k = 0; k < sides; k++) {
                int k1 = (k + 1) % sides;
                Vec3 p00 = ring[i][k], p01 = ring[i][k1], p10 = ring[i + 1][k], p11 = ring[i + 1][k1];
                Vec3 nrm = p10.subtract(p00).cross(p01.subtract(p00));
                if (nrm.lengthSqr() < 1.0E-12) nrm = p00.subtract(c0);
                nrm = nrm.normalize();
                if (nrm.dot(p00.subtract(c0)) < 0) nrm = nrm.scale(-1);
                float s = (float) (0.5 + 0.5 * nrm.dot(KEY_LIGHT));
                s = s * s * (3 - 2 * s);
                int t0 = mix(shade, lit, s * (0.55F + 0.45F * g0));
                int t1 = mix(shade, lit, s * (0.55F + 0.45F * g1));
                float a0 = alpha * Math.min(1F, opacity + 0.2F * s), a1 = a0;
                quad4(pose, glass, p00, p01, p11, p10, t0, t0, t1, t1, a0, a0, a1, a1);
            }
        }
        if (soft != null) {
            Vec3 from = a.add(axis.scale(0.04)), to = b.subtract(axis.scale(0.04));
            softBeam(pose, soft, from, to, rMax * 0.9, core, alpha * 0.55F);
            softBeam(pose, soft, from, to, rMax * 0.35, 0xFFFFFF, alpha * 0.5F);
        }
    }

    /**
     * A solid-looking crystal spire with no outline: a {@code sides}-faceted shaft from {@code base} along {@code axis} that
     * tapers to a point over its last {@code tip} fraction. Facets are filled with the crystal's colour, lit from the top
     * left so each takes its own tone, and a soft glow burns inside.
     */
    static void gem(PoseStack pose, MultiBufferSource buffers, Vec3 base, Vec3 axis, double radius, int sides, double tip,
                    float twist, int color, float alpha) {
        if (alpha <= 0.01F || axis.lengthSqr() < 1.0E-6) return;
        Vec3 d = axis.normalize();
        Vec3 u = d.cross(Math.abs(d.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 v = d.cross(u);
        Vec3 hint = u.scale(Math.cos(twist)).add(v.scale(Math.sin(twist)));
        int lit = mix(color, 0xFFFFFF, 0.62F);
        int shade = mix(mix(color, 0x2A1E5C, 0.5F), 0x000000, 0.15F);
        spindle(pose, glass(buffers), veil(buffers), base, base.add(axis), hint, new double[]{0, 1 - tip, 1},
                new double[]{radius * 0.82, radius, radius * 0.04}, 1, sides, lit, shade, mix(color, 0xFFFFFF, 0.3F), alpha, 0.72F);
    }

    /**
     * A shell of coloured light round a box, with no outline: each face is filled and shaded from above (bright top, deep
     * sides, dark underside), with a soft brighter middle on every side face.
     */
    static void glowShell(PoseStack pose, VertexConsumer glass, Vec3 c, Vec3 x, Vec3 y, Vec3 z, int color, float alpha) {
        if (alpha <= 0.01F) return;
        int top = mix(color, 0xFFFFFF, 0.6F), side = color, under = mix(color, 0x1A1238, 0.55F);
        Vec3 t0 = c.add(y), b0 = c.subtract(y);
        Vec3[] k = {x.add(z), x.subtract(z), x.scale(-1).subtract(z), x.scale(-1).add(z)};
        quad4(pose, glass, t0.add(k[0]), t0.add(k[1]), t0.add(k[2]), t0.add(k[3]), top, top, top, top, alpha * 0.55F, alpha * 0.55F, alpha * 0.55F, alpha * 0.55F);
        quad4(pose, glass, b0.add(k[0]), b0.add(k[1]), b0.add(k[2]), b0.add(k[3]), under, under, under, under, alpha * 0.6F, alpha * 0.6F, alpha * 0.6F, alpha * 0.6F);
        for (int i = 0; i < 4; i++) {
            Vec3 p = k[i], q = k[(i + 1) % 4];
            int lo = mix(side, under, 0.35F), hi = mix(side, top, 0.35F + 0.15F * (i % 2));
            quad4(pose, glass, b0.add(p), b0.add(q), t0.add(q), t0.add(p), lo, lo, hi, hi, alpha * 0.55F, alpha * 0.55F, alpha * 0.4F, alpha * 0.4F);
        }
    }

    /** A soft-edged beam of light: two crossed veil ribbons, faded in over the first and last tenth of its length. */
    static void softBeam(PoseStack pose, VertexConsumer soft, Vec3 from, Vec3 to, double halfWidth, int color, float alpha) {
        Vec3 axis = to.subtract(from);
        if (alpha <= 0.01F || axis.lengthSqr() < 1.0E-8) return;
        Vec3 d = axis.normalize();
        Vec3 p = d.cross(Math.abs(d.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize().scale(halfWidth);
        Vec3 q = d.cross(p).normalize().scale(halfWidth);
        Vec3 m0 = from.add(axis.scale(0.12)), m1 = to.subtract(axis.scale(0.12));
        for (Vec3 w : new Vec3[]{p, q}) {
            quad4(pose, soft, from.subtract(w.scale(0.4)), from.add(w.scale(0.4)), m0.add(w), m0.subtract(w), color, color, color, color, 0, 0, alpha, alpha);
            quad4(pose, soft, m0.subtract(w), m0.add(w), m1.add(w), m1.subtract(w), color, color, color, color, alpha, alpha, alpha, alpha);
            quad4(pose, soft, m1.subtract(w), m1.add(w), to.add(w.scale(0.4)), to.subtract(w.scale(0.4)), color, color, color, color, alpha, alpha, 0, 0);
        }
    }

    /** A sword of hardlight: flat diamond-section blade, crossguard and pommel gem, standing on {@code base}. */
    static void sword(PoseStack pose, MultiBufferSource buffers, Vec3 base, Vec3 up, Vec3 across, double length,
                      int color, float alpha) {
        if (alpha <= 0.01F) return;
        Vec3 dir = up.normalize();
        Vec3 side = across.subtract(dir.scale(across.dot(dir))).normalize();
        Vec3 flat = dir.cross(side).normalize();
        double width = length * 0.085, thick = length * 0.026;
        Vec3 hilt = base;
        Vec3 shoulder = hilt.add(dir.scale(length * 0.80));
        Vec3 point = hilt.add(dir.scale(length));
        Vec3[] ring = {side.scale(width), flat.scale(thick), side.scale(-width), flat.scale(-thick)};
        VertexConsumer glass = glass(buffers);
        VertexConsumer light = light(buffers);
        for (int i = 0; i < 4; i++) {
            Vec3 a = ring[i], b = ring[(i + 1) % 4];
            int face = i % 2 == 0 ? color : mix(color, 0xFFFFFF, 0.35F);
            quad(pose, glass, hilt.add(a.scale(0.9)), hilt.add(b.scale(0.9)), shoulder.add(b), shoulder.add(a), face, alpha * 0.6F);
            quad(pose, glass, shoulder.add(a), shoulder.add(b), point, point, face, alpha * 0.7F);
        }
        // fuller: the white-hot spine down the middle of the blade
        beam(pose, light, hilt.add(dir.scale(length * 0.04)), point, Math.max(0.02, thick * 0.55), 0xFFFFFF, alpha);
        beam(pose, light, hilt.add(side.scale(width * 0.9)), shoulder.add(side.scale(width)), 0.018, color, alpha);
        beam(pose, light, hilt.add(side.scale(-width * 0.9)), shoulder.add(side.scale(-width)), 0.018, color, alpha);
        beam(pose, light, shoulder.add(side.scale(width)), point, 0.018, mix(color, 0xFFFFFF, 0.6F), alpha);
        beam(pose, light, shoulder.add(side.scale(-width)), point, 0.018, mix(color, 0xFFFFFF, 0.6F), alpha);
        // crossguard and grip
        Vec3 guard = hilt.subtract(dir.scale(length * 0.02));
        crystalBar(pose, glass, light, guard.add(side.scale(-width * 2.3)), guard.add(side.scale(width * 2.3)), flat,
                length * 0.03, color, alpha);
        Vec3 pommel = hilt.subtract(dir.scale(length * 0.22));
        beam(pose, light, guard, pommel, length * 0.018, mix(color, 0x000000, 0.2F), alpha * 0.9F);
        pose.pushPose();
        pose.translate(pommel.x, pommel.y, pommel.z);
        pose.mulPose(camera());
        PrismaticLightGeometry.glow(pose, buffers, (float) (length * 0.09), color, alpha * 0.9F);
        pose.popPose();
    }

    private static void crystalBar(PoseStack pose, VertexConsumer glass, VertexConsumer light, Vec3 a, Vec3 b, Vec3 flat,
                                   double half, int color, float alpha) {
        Vec3 axis = b.subtract(a).normalize();
        Vec3 up = flat.cross(axis).normalize().scale(half);
        Vec3 f = flat.normalize().scale(half);
        quad(pose, glass, a.add(up), b.add(up), b.subtract(up), a.subtract(up), color, alpha * 0.65F);
        quad(pose, glass, a.add(f), b.add(f), b.subtract(f), a.subtract(f), color, alpha * 0.65F);
        beam(pose, light, a, b, half * 0.45, mix(color, 0xFFFFFF, 0.55F), alpha);
    }

    /** A hardlight box: tinted glass faces and bright light edges, centred on {@code c} with half sizes along x/y/z axes. */
    static void box(PoseStack pose, VertexConsumer glass, VertexConsumer light, Vec3 c, Vec3 x, Vec3 y, Vec3 z,
                    int face, int edge, float alpha) {
        box(pose, glass, light, c, x, y, z, face, edge, alpha, Math.max(0.018, Math.min(x.length(), Math.min(y.length(), z.length())) * 0.06), 0.42F);
    }

    /** As {@link #box} with a set edge width and face opacity. */
    static void box(PoseStack pose, VertexConsumer glass, VertexConsumer light, Vec3 c, Vec3 x, Vec3 y, Vec3 z,
                    int face, int edge, float alpha, double edgeWidth, float faceAlpha) {
        Vec3[] v = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            v[i] = c.add(x.scale((i & 1) == 0 ? -1 : 1)).add(y.scale((i & 2) == 0 ? -1 : 1)).add(z.scale((i & 4) == 0 ? -1 : 1));
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        for (int[] f : faces) quad(pose, glass, v[f[0]], v[f[1]], v[f[2]], v[f[3]], face, alpha * faceAlpha);
        int[][] edges = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] e : edges) beam(pose, light, v[e[0]], v[e[1]], edgeWidth, edge, alpha);
    }

    /** A camera-facing flame plane: see-through flame texture over an additive white core, licking upward along {@code up}. */
    static void flamePlane(PoseStack pose, MultiBufferSource buffers, Quaternionf camera, Vec3 at, float width,
                           float height, float roll, int color, float alpha) {
        if (alpha <= 0.01F) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(camera);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(roll));
        Vec3 a = new Vec3(-width, -height * 0.25, 0), b = new Vec3(width, -height * 0.25, 0);
        Vec3 c = new Vec3(width, height * 0.75, 0), d = new Vec3(-width, height * 0.75, 0);
        quad(pose, flameBody(buffers), a, b, c, d, color, alpha * 0.55F);
        quad(pose, flame(buffers), a, b, c, d, color, alpha);
        float core = 0.45F;
        quad(pose, flame(buffers), a.scale(core), b.scale(core), c.scale(core), d.scale(core), 0xFFFFFF, alpha);
        pose.popPose();
    }

    /** A flat soft disc in the xz plane (ground glow), coloured and faded. */
    static void groundGlow(PoseStack pose, MultiBufferSource buffers, Vec3 at, double radius, int color, float alpha) {
        if (alpha <= 0.01F) return;
        VertexConsumer vc = soft(buffers);
        quad(pose, vc, at.add(-radius, 0, -radius), at.add(radius, 0, -radius), at.add(radius, 0, radius),
                at.add(-radius, 0, radius), color, alpha);
    }

    /** A round, tapered shaft of light from {@code from} (radius r0) to {@code to} (radius r1), made of {@code sides} faces. */
    static void column(PoseStack pose, VertexConsumer vc, Vec3 from, Vec3 to, double r0, double r1, int sides, float spin,
                       int color, float alpha) {
        if (alpha <= 0.01F) return;
        Vec3 dir = to.subtract(from).normalize();
        Vec3 u = dir.cross(Math.abs(dir.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 v = dir.cross(u);
        for (int i = 0; i < sides; i++) {
            double a0 = spin + i * Math.TAU / sides, a1 = spin + (i + 1) * Math.TAU / sides;
            Vec3 o0 = u.scale(Math.cos(a0)).add(v.scale(Math.sin(a0)));
            Vec3 o1 = u.scale(Math.cos(a1)).add(v.scale(Math.sin(a1)));
            quad(pose, vc, from.add(o0.scale(r0)), from.add(o1.scale(r0)), to.add(o1.scale(r1)), to.add(o0.scale(r1)), color, alpha);
        }
    }

    /** A camera-facing star glow at {@code at}. */
    static void glowAt(PoseStack pose, MultiBufferSource buffers, Vec3 at, float radius, int color, float alpha) {
        if (alpha <= 0.01F) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(camera());
        PrismaticLightGeometry.glow(pose, buffers, radius, color, alpha);
        pose.popPose();
    }

    /** A flat ring on the ground plane at {@code y}. */
    static void ring(PoseStack pose, VertexConsumer vc, Vec3 center, double radius, double width, int steps, int color, float alpha) {
        if (alpha <= 0.01F) return;
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        PrismaticLightGeometry.halo(pose, vc, radius, width, 0, steps, color, alpha);
        pose.popPose();
    }

    /** Height of the ground at a point: the first collider within a few blocks above or below. */
    static double groundY(Level level, double x, double y, double z) {
        BlockHitResult hit = level.clip(new ClipContext(new Vec3(x, y + 2.5, z), new Vec3(x, y - 6, z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().y : y;
    }

    static int packedLight(Level level, Vec3 at) {
        return net.minecraft.client.renderer.LevelRenderer.getLightColor(level, BlockPos.containing(at));
    }

    static Quaternionf camera() {
        return Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
    }
}
