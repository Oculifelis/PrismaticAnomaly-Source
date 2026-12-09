package com.oculifelis.prismaticanomaly.client.circle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.circle.SpellCircleCatalogue.Element;
import com.oculifelis.prismaticanomaly.client.circle.SpellCircleCatalogue.RingStyle;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Smooth spell rings built from geometry: soft glowing bands, thin lines, ticks, star polygons and stroked rune glyphs,
 * all with vertex color gradients drawn additively, so they stay sharp at any size. Sizes in a style are fractions of
 * the ring radius.
 */
public final class SpellRingFx {
    private SpellRingFx() {}

    public static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("prismatic_anomaly", "textures/fx/ring_white.png");

    /** Rune glyphs as stroked polylines in a unit box: x along the ring, y outward. */
    private static final List<List<float[]>> GLYPHS = new ArrayList<>();

    static {
        glyph(new float[]{0, -.5f, 0, .5f}, new float[]{-.3f, .2f, 0, .5f, .3f, .2f});
        glyph(new float[]{0, -.5f, .35f, 0, 0, .5f, -.35f, 0, 0, -.5f}, new float[]{0, -.22f, 0, .22f});
        glyph(new float[]{0, -.5f, 0, .5f}, new float[]{-.35f, .5f, -.35f, .12f, .35f, .12f, .35f, .5f});
        glyph(new float[]{-.42f, 0, -.2f, .2f, .2f, .2f, .42f, 0, .2f, -.2f, -.2f, -.2f, -.42f, 0}, arc(0, 0, .07f, 0, 360, 8));
        glyph(new float[]{-.3f, .5f, .3f, .5f, -.3f, -.5f, .3f, -.5f, -.3f, .5f});
        glyph(arc(0, 0, .4f, 50, 310, 14), arc(.12f, 0, .26f, 70, 290, 10));
        glyph(new float[]{-.38f, -.38f, .38f, .38f}, new float[]{-.38f, .38f, .38f, -.38f}, new float[]{-.45f, 0, .45f, 0});
        glyph(new float[]{0, .5f, 0, -.5f}, new float[]{-.3f, -.2f, 0, -.5f, .3f, -.2f}, new float[]{-.25f, .25f, .25f, .25f});
        glyph(new float[]{-.4f, -.4f, .4f, -.4f, 0, .45f, -.4f, -.4f}, arc(0, -.1f, .07f, 0, 360, 8));
        glyph(new float[]{-.4f, .42f, .4f, .15f, -.4f, -.12f, .4f, -.42f});
        glyph(arc(0, 0, .38f, 0, 360, 18), new float[]{0, -.5f, 0, .5f});
        glyph(new float[]{-.25f, -.5f, -.25f, .5f, .22f, .28f}, new float[]{.25f, -.5f, .25f, .08f});
    }

    private static void glyph(float[]... lines) {
        GLYPHS.add(List.of(lines));
    }

    private static float[] arc(float cx, float cy, float r, float from, float to, int n) {
        float[] out = new float[(n + 1) * 2];
        for (int i = 0; i <= n; i++) {
            float a = (float) Math.toRadians(from + (to - from) * i / n);
            out[i * 2] = cx + Mth.cos(a) * r;
            out[i * 2 + 1] = cy + Mth.sin(a) * r;
        }
        return out;
    }

    /** Pale tint: the spell color mixed halfway to white. */
    private static int tint(SpellCircleCatalogue.Tint t, int color) {
        return switch (t) {
            case SPELL -> color;
            case PALE -> SpellCircleRenderer.pale(color);
            case WHITE -> 0xFFFFFF;
        };
    }

    public static void draw(PoseStack pose, MultiBufferSource buf, RingStyle style, float radius, float time, int color, float alpha, float open) {
        if (alpha <= 0.003F || radius <= 0.01F) return;
        float maxR = 0.01F;
        for (Element e : style.elements()) maxR = Math.max(maxR, e.radius());
        VertexConsumer vc = buf.getBuffer(PrismaticRenderTypes.additiveGlow(WHITE));
        for (Element e : style.elements()) {
            float unfold = 1.0F;
            if (open < 1.0F) {
                float start = 0.55F * e.radius() / maxR;
                unfold = Mth.clamp((open - start) / 0.45F, 0.0F, 1.0F);
                unfold = unfold * unfold * (3.0F - 2.0F * unfold);
            }
            float a = alpha * e.alpha() * unfold;
            if (a <= 0.003F) continue;
            float scale = radius * (0.6F + 0.4F * unfold);
            int rgb = tint(e.tint(), color);
            pose.pushPose();
            pose.translate(0, e.lift() * radius, 0);
            float deg = e.phase() + time * e.spin() * 2.0F;
            if (deg != 0) pose.mulPose(Axis.YP.rotationDegrees(deg));
            Matrix4f m = pose.last().pose();
            PoseStack.Pose last = pose.last();
            element(vc, m, last, e, scale, rgb, a);
            pose.popPose();
        }
    }

    public static final ResourceLocation GLOW_RING_PX = ResourceLocation.fromNamespaceAndPath("prismatic_anomaly", "textures/fx/ring/glow_ring_px.png");
    public static final ResourceLocation GLOW_RING_PX_PALE = ResourceLocation.fromNamespaceAndPath("prismatic_anomaly", "textures/fx/ring/glow_ring_px_pale.png");
    public static final ResourceLocation GLOW_RING_PX_HOT = ResourceLocation.fromNamespaceAndPath("prismatic_anomaly", "textures/fx/ring/glow_ring_px_hot.png");

    /**
     * The glow ring as pixel art: the same bands at the same places (fractions of the outer radius), baked into three
     * nearest-filtered layers tinted with the color, a paler mix and a near-white mix.
     */
    public static void glowRing(PoseStack pose, MultiBufferSource buf, float outerR, int rgb, float alpha) {
        if (alpha <= 0.003F || outerR <= 0.01F) return;
        float a = Math.min(1.0F, alpha);
        PoseStack.Pose last = pose.last();
        flat(buf.getBuffer(PrismaticRenderTypes.additiveGlow(GLOW_RING_PX)), last, outerR, rgb, a);
        flat(buf.getBuffer(PrismaticRenderTypes.additiveGlow(GLOW_RING_PX_PALE)), last, outerR, SpellCircleRenderer.mix(rgb, 0xFFFFFF, 0.35F), a);
        flat(buf.getBuffer(PrismaticRenderTypes.additiveGlow(GLOW_RING_PX_HOT)), last, outerR, SpellCircleRenderer.mix(rgb, 0xFFFFFF, 0.7F), a);
    }

    private static void flat(VertexConsumer vc, PoseStack.Pose last, float r, int rgb, float a) {
        Matrix4f m = last.pose();
        int red = (int) (((rgb >> 16) & 0xFF) * a), green = (int) (((rgb >> 8) & 0xFF) * a), blue = (int) ((rgb & 0xFF) * a);
        int light = LightTexture.FULL_BRIGHT, ov = OverlayTexture.NO_OVERLAY;
        vc.addVertex(m, -r, 0f, -r).setColor(red, green, blue, 255).setUv(0f, 0f).setOverlay(ov).setLight(light).setNormal(last, 0, 1, 0);
        vc.addVertex(m, -r, 0f, r).setColor(red, green, blue, 255).setUv(0f, 1f).setOverlay(ov).setLight(light).setNormal(last, 0, 1, 0);
        vc.addVertex(m, r, 0f, r).setColor(red, green, blue, 255).setUv(1f, 1f).setOverlay(ov).setLight(light).setNormal(last, 0, 1, 0);
        vc.addVertex(m, r, 0f, -r).setColor(red, green, blue, 255).setUv(1f, 0f).setOverlay(ov).setLight(light).setNormal(last, 0, 1, 0);
    }

    private static void element(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, Element e, float s, int rgb, float a) {
        float r = e.radius() * s;
        float w = Math.max(0.015F, e.width() * s);
        int segs = Mth.clamp(Math.round(r * 10.0F), 96, 384);
        switch (e.type()) {
            case BAND -> {
                if (e.glow() > 0) band(vc, m, last, r, w * e.glow(), rgb, a * 0.32F, segs);
                band(vc, m, last, r, w, rgb, a, segs);
                band(vc, m, last, r, w * 0.32F, SpellCircleRenderer.mix(rgb, 0xFFFFFF, 0.65F), a * 0.8F, segs);
            }
            case DASHES -> {
                int n = Math.max(1, e.count());
                float lit = Mth.clamp(e.duty(), 0.05F, 1.0F);
                for (int i = 0; i < n; i++) {
                    float a0 = Mth.TWO_PI * i / n;
                    arcBand(vc, m, last, r, w, a0, a0 + Mth.TWO_PI * lit / n, rgb, a, Math.max(4, segs / n));
                }
            }
            case TICKS -> {
                int n = Math.max(1, e.count());
                float len = e.length() * s;
                for (int i = 0; i < n; i++) {
                    float ang = Mth.TWO_PI * i / n;
                    float c = Mth.cos(ang), sn = Mth.sin(ang);
                    float l = (i % 4 == 0) ? len * 1.8F : len;
                    line(vc, m, last, c * r, sn * r, c * (r + l), sn * (r + l), w, rgb, a);
                }
            }
            case SPOKES -> {
                int n = Math.max(1, e.count());
                float r0 = e.inner() * s;
                for (int i = 0; i < n; i++) {
                    float ang = Mth.TWO_PI * i / n;
                    float c = Mth.cos(ang), sn = Mth.sin(ang);
                    line(vc, m, last, c * r0, sn * r0, c * r, sn * r, w, rgb, a);
                }
            }
            case STAR -> {
                int n = Math.max(3, e.count());
                int k = Math.max(1, e.step());
                for (int i = 0; i < n; i++) {
                    float a0 = Mth.TWO_PI * i / n, a1 = Mth.TWO_PI * ((i + k) % n) / n;
                    line(vc, m, last, Mth.cos(a0) * r, Mth.sin(a0) * r, Mth.cos(a1) * r, Mth.sin(a1) * r, w, rgb, a);
                }
            }
            case NODES -> {
                int n = Math.max(1, e.count());
                float nr = e.size() * s;
                for (int i = 0; i < n; i++) {
                    float ang = Mth.TWO_PI * i / n;
                    float cx = Mth.cos(ang) * r, cz = Mth.sin(ang) * r;
                    ringAt(vc, m, last, cx, cz, nr, w, rgb, a, 40);
                    disc(vc, m, last, cx, cz, nr * 0.45F, SpellCircleRenderer.mix(rgb, 0xFFFFFF, 0.6F), a * 0.9F, 20);
                }
            }
            case RUNES -> {
                int n = Math.max(1, e.count());
                float size = e.size() * s;
                for (int i = 0; i < n; i++) {
                    float ang = Mth.TWO_PI * (i + 0.5F) / n;
                    float ux = Mth.cos(ang), uz = Mth.sin(ang);
                    float tx = -uz, tz = ux;
                    List<float[]> g = GLYPHS.get(Math.floorMod(i * 7 + e.seed() * 5 + (i / 3), GLYPHS.size()));
                    for (float[] pl : g) {
                        for (int p = 0; p + 3 < pl.length; p += 2) {
                            float x0 = ux * r + (tx * pl[p] + ux * pl[p + 1]) * size, z0 = uz * r + (tz * pl[p] + uz * pl[p + 1]) * size;
                            float x1 = ux * r + (tx * pl[p + 2] + ux * pl[p + 3]) * size, z1 = uz * r + (tz * pl[p + 2] + uz * pl[p + 3]) * size;
                            line(vc, m, last, x0, z0, x1, z1, w, rgb, a);
                        }
                    }
                }
            }
            case DISC -> disc(vc, m, last, 0, 0, r, rgb, a, segs);
        }
    }

    /** A soft band: bright on its center line, fading to nothing at both edges. */
    private static void band(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, float r, float hw, int rgb, float a, int segs) {
        arcBand(vc, m, last, r, hw, 0, Mth.TWO_PI, rgb, a, segs);
    }

    private static void arcBand(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, float r, float hw, float from, float to, int rgb, float a, int segs) {
        float ri = Math.max(0, r - hw), ro = r + hw;
        for (int i = 0; i < segs; i++) {
            float a0 = from + (to - from) * i / segs, a1 = from + (to - from) * (i + 1) / segs;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            quad(vc, m, last, c0 * ri, s0 * ri, 0, c1 * ri, s1 * ri, 0, c1 * r, s1 * r, a, c0 * r, s0 * r, a, rgb);
            quad(vc, m, last, c0 * r, s0 * r, a, c1 * r, s1 * r, a, c1 * ro, s1 * ro, 0, c0 * ro, s0 * ro, 0, rgb);
        }
    }

    private static void ringAt(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, float cx, float cz, float r, float hw, int rgb, float a, int segs) {
        float ri = Math.max(0, r - hw), ro = r + hw;
        for (int i = 0; i < segs; i++) {
            float a0 = Mth.TWO_PI * i / segs, a1 = Mth.TWO_PI * (i + 1) / segs;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            quad(vc, m, last, cx + c0 * ri, cz + s0 * ri, 0, cx + c1 * ri, cz + s1 * ri, 0, cx + c1 * r, cz + s1 * r, a, cx + c0 * r, cz + s0 * r, a, rgb);
            quad(vc, m, last, cx + c0 * r, cz + s0 * r, a, cx + c1 * r, cz + s1 * r, a, cx + c1 * ro, cz + s1 * ro, 0, cx + c0 * ro, cz + s0 * ro, 0, rgb);
        }
    }

    /** A filled glow disc: even light over most of it, fading out at the rim. */
    private static void disc(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, float cx, float cz, float r, int rgb, float a, int segs) {
        float rm = r * 0.7F;
        for (int i = 0; i < segs; i++) {
            float a0 = Mth.TWO_PI * i / segs, a1 = Mth.TWO_PI * (i + 1) / segs;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            quad(vc, m, last, cx, cz, a, cx, cz, a, cx + c1 * rm, cz + s1 * rm, a * 0.7F, cx + c0 * rm, cz + s0 * rm, a * 0.7F, rgb);
            quad(vc, m, last, cx + c0 * rm, cz + s0 * rm, a * 0.7F, cx + c1 * rm, cz + s1 * rm, a * 0.7F, cx + c1 * r, cz + s1 * r, 0, cx + c0 * r, cz + s0 * r, 0, rgb);
        }
    }

    /** A thin glowing line with a soft falloff on both sides and a hot white core. */
    private static void line(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, float x0, float z0, float x1, float z1, float hw, int rgb, float a) {
        float dx = x1 - x0, dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4F) return;
        float nx = -dz / len, nz = dx / len;
        strip(vc, m, last, x0, z0, x1, z1, nx * hw * 2.2F, nz * hw * 2.2F, rgb, a * 0.35F);
        strip(vc, m, last, x0, z0, x1, z1, nx * hw, nz * hw, rgb, a);
        strip(vc, m, last, x0, z0, x1, z1, nx * hw * 0.35F, nz * hw * 0.35F, SpellCircleRenderer.mix(rgb, 0xFFFFFF, 0.65F), a * 0.8F);
    }

    private static void strip(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, float x0, float z0, float x1, float z1, float nx, float nz, int rgb, float a) {
        quad(vc, m, last, x0 + nx, z0 + nz, 0, x1 + nx, z1 + nz, 0, x1, z1, a, x0, z0, a, rgb);
        quad(vc, m, last, x0, z0, a, x1, z1, a, x1 - nx, z1 - nz, 0, x0 - nx, z0 - nz, 0, rgb);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, PoseStack.Pose last,
                             float x0, float z0, float a0, float x1, float z1, float a1,
                             float x2, float z2, float a2, float x3, float z3, float a3, int rgb) {
        vertex(vc, m, last, x0, z0, a0, rgb);
        vertex(vc, m, last, x1, z1, a1, rgb);
        vertex(vc, m, last, x2, z2, a2, rgb);
        vertex(vc, m, last, x3, z3, a3, rgb);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, float x, float z, float a, int rgb) {
        float k = Math.min(1.0F, a);
        int r = (int) (((rgb >> 16) & 0xFF) * k), g = (int) (((rgb >> 8) & 0xFF) * k), b = (int) ((rgb & 0xFF) * k);
        vc.addVertex(m, x, 0.0F, z).setColor(r, g, b, 255).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
    }
}
