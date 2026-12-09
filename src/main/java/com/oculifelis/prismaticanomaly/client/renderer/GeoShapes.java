package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

/** Small mesh helpers for the gyroscope, geode, crater, mirror and shard spells. */
public final class GeoShapes {
    private GeoShapes() {}

    public static VertexConsumer glass(MultiBufferSource buffer) {
        return buffer.getBuffer(PrismaticRenderTypes.translucentGlow(PrismaticShaders.WHITE_TEXTURE));
    }

    public static VertexConsumer glow(MultiBufferSource buffer) {
        return buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.WHITE_TEXTURE));
    }

    public static VertexConsumer softGlow(MultiBufferSource buffer) {
        return buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.STAR_GLOW_TEXTURE));
    }

    public static int alpha(float a) {
        return Math.max(0, Math.min(255, (int) (a * 255.0F)));
    }

    public static int shade(int rgb, float s) {
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * s));
        int g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * s));
        int b = Math.min(255, (int) ((rgb & 0xFF) * s));
        return (r << 16) | (g << 8) | b;
    }

    public static int mix(int a, int b, float t) {
        float u = 1.0F - t;
        int r = (int) (((a >> 16) & 0xFF) * u + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * u + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * u + (b & 0xFF) * t);
        return (r << 16) | (g << 8) | bl;
    }

    public static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v, int rgb, int a) {
        vc.addVertex(pose.pose(), x, y, z)
                .setColor((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 1, 0);
    }

    /** One flat triangle, sent as a quad with the last corner doubled. */
    public static void tri(VertexConsumer vc, PoseStack.Pose pose, Vector3f a, Vector3f b, Vector3f c, int rgb, int alpha) {
        vertex(vc, pose, a.x, a.y, a.z, 0.5F, 0.5F, rgb, alpha);
        vertex(vc, pose, b.x, b.y, b.z, 0.5F, 0.5F, rgb, alpha);
        vertex(vc, pose, c.x, c.y, c.z, 0.5F, 0.5F, rgb, alpha);
        vertex(vc, pose, c.x, c.y, c.z, 0.5F, 0.5F, rgb, alpha);
    }

    public static void quad(VertexConsumer vc, PoseStack.Pose pose, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int rgb, int alpha) {
        vertex(vc, pose, a.x, a.y, a.z, 0, 0, rgb, alpha);
        vertex(vc, pose, b.x, b.y, b.z, 1, 0, rgb, alpha);
        vertex(vc, pose, c.x, c.y, c.z, 1, 1, rgb, alpha);
        vertex(vc, pose, d.x, d.y, d.z, 0, 1, rgb, alpha);
    }

    /** Thin bright strip from a to b, widened along {@code side}. */
    public static void edge(VertexConsumer vc, PoseStack.Pose pose, Vector3f a, Vector3f b, Vector3f side, float half, int rgb, int alpha) {
        Vector3f s = new Vector3f(side).normalize().mul(half);
        quad(vc, pose, new Vector3f(a).sub(s), new Vector3f(b).sub(s), new Vector3f(b).add(s), new Vector3f(a).add(s), rgb, alpha);
    }

    /** Light from above and a little to the side, for facet shading. */
    public static float facetLight(Vector3f normal) {
        Vector3f n = new Vector3f(normal).normalize();
        float d = n.dot(0.35F, 0.85F, 0.4F);
        return 0.55F + 0.45F * Math.max(0.0F, d) + 0.15F * Math.abs(n.x);
    }

    /** Solid-looking dark sphere drawn with normal blending, so it darkens what is behind it. */
    public static void darkSphere(PoseStack poseStack, MultiBufferSource buffer, float radius, int rgb, float alpha) {
        VertexConsumer vc = glass(buffer);
        PoseStack.Pose pose = poseStack.last();
        int a = alpha(alpha);
        int stacks = 8, slices = 14;
        for (int i = 0; i < stacks; i++) {
            float p0 = (float) (-Math.PI / 2 + Math.PI * i / stacks), p1 = (float) (-Math.PI / 2 + Math.PI * (i + 1) / stacks);
            for (int j = 0; j < slices; j++) {
                float t0 = (float) (Math.PI * 2 * j / slices), t1 = (float) (Math.PI * 2 * (j + 1) / slices);
                quad(vc, pose,
                        sph(radius, p0, t0), sph(radius, p0, t1), sph(radius, p1, t1), sph(radius, p1, t0), rgb, a);
            }
        }
    }

    public static Vector3f sph(float r, float phi, float theta) {
        return new Vector3f((float) (Math.cos(phi) * Math.cos(theta)) * r, (float) Math.sin(phi) * r, (float) (Math.cos(phi) * Math.sin(theta)) * r);
    }

    /** Camera-facing glow square; the pose must already face the camera. */
    public static void billboard(PoseStack poseStack, MultiBufferSource buffer, float size, int rgb, float alpha) {
        VertexConsumer vc = softGlow(buffer);
        PoseStack.Pose pose = poseStack.last();
        int a = alpha(alpha);
        vertex(vc, pose, -size, -size, 0, 0, 0, rgb, a);
        vertex(vc, pose, size, -size, 0, 1, 0, rgb, a);
        vertex(vc, pose, size, size, 0, 1, 1, rgb, a);
        vertex(vc, pose, -size, size, 0, 0, 1, rgb, a);
    }

    /**
     * A flat glass pane (width x height, thickness along Z) standing on its base, centred on X.
     * Filled with translucent tinted glass, rimmed with a bright additive frame and a diagonal glint.
     */
    public static void pane(PoseStack poseStack, MultiBufferSource buffer, float width, float height, float thick,
                            int fillRgb, int rimRgb, float alpha, float glint) {
        PoseStack.Pose pose = poseStack.last();
        float hw = width * 0.5F, ht = thick * 0.5F;
        VertexConsumer g = glass(buffer);
        int a = alpha(alpha * 0.42F);
        Vector3f fa = new Vector3f(-hw, 0, ht), fb = new Vector3f(hw, 0, ht), fc = new Vector3f(hw, height, ht), fd = new Vector3f(-hw, height, ht);
        Vector3f ba = new Vector3f(-hw, 0, -ht), bb = new Vector3f(hw, 0, -ht), bc = new Vector3f(hw, height, -ht), bd = new Vector3f(-hw, height, -ht);
        quad(g, pose, fa, fb, fc, fd, fillRgb, a);
        quad(g, pose, bb, ba, bd, bc, shade(fillRgb, 0.8F), a);
        quad(g, pose, fb, bb, bc, fc, shade(fillRgb, 0.65F), a);
        quad(g, pose, ba, fa, fd, bd, shade(fillRgb, 0.65F), a);
        quad(g, pose, fd, fc, bc, bd, shade(fillRgb, 1.1F), a);

        VertexConsumer e = glow(buffer);
        int ea = alpha(alpha * 0.9F);
        float rim = Math.max(0.035F, width * 0.025F);
        Vector3f up = new Vector3f(0, 1, 0), right = new Vector3f(1, 0, 0);
        edge(e, pose, new Vector3f(-hw, 0, ht + 0.01F), new Vector3f(-hw, height, ht + 0.01F), right, rim, rimRgb, ea);
        edge(e, pose, new Vector3f(hw, 0, ht + 0.01F), new Vector3f(hw, height, ht + 0.01F), right, rim, rimRgb, ea);
        edge(e, pose, new Vector3f(-hw, height, ht + 0.01F), new Vector3f(hw, height, ht + 0.01F), up, rim, rimRgb, ea);
        edge(e, pose, new Vector3f(-hw, 0, ht + 0.01F), new Vector3f(hw, 0, ht + 0.01F), up, rim, rimRgb, ea);
        if (glint > 0.0F) {
            float gy = glint * height * 1.4F - height * 0.2F;
            Vector3f g0 = new Vector3f(-hw, gy - width * 0.4F, ht + 0.02F);
            Vector3f g1 = new Vector3f(hw, gy + width * 0.4F, ht + 0.02F);
            clipY(g0, height); clipY(g1, height);
            edge(e, pose, g0, g1, up, width * 0.06F, 0xFFFFFF, alpha(alpha * 0.55F));
        }
    }

    private static void clipY(Vector3f v, float height) {
        v.y = Math.max(0.0F, Math.min(height, v.y));
    }

    /** Draws a small flat-shaded shard (thin triangular prism pointing along +Y). */
    public static void shard(PoseStack poseStack, MultiBufferSource buffer, float size, int rgb, float alpha) {
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer g = glow(buffer);
        int a = alpha(alpha);
        Vector3f tip = new Vector3f(0, size, 0);
        Vector3f p0 = new Vector3f(-size * 0.35F, -size * 0.3F, 0.06F * size);
        Vector3f p1 = new Vector3f(size * 0.35F, -size * 0.3F, 0.06F * size);
        Vector3f p2 = new Vector3f(0, -size * 0.3F, -0.12F * size);
        tri(g, pose, p0, p1, tip, rgb, a);
        tri(g, pose, p1, p2, tip, shade(rgb, 0.7F), a);
        tri(g, pose, p2, p0, tip, shade(rgb, 0.85F), a);
    }
}
