package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * A tear in the air, drawn in the pose's XY plane round the origin, long along Y. Layers of see-through jagged rims
 * stack outward, each a different band of the spectrum and each crawling on its own; inside, a dark void with arms of
 * light swirling into it. {@code open} runs 0 (a hairline slit) to 1 (wide open); the caller grows, opens and closes it.
 */
public final class RiftTearFx {
    public static final ResourceLocation EDGE = PrismaticAnomalyMod.id("textures/fx/rift_tear_edge.png");
    public static final ResourceLocation WHITE = PrismaticAnomalyMod.id("textures/fx/white.png");
    private static final int POINTS = 56;
    private static final int LAYERS = 6;
    private static final int ARMS = 3;

    private RiftTearFx() {}

    /**
     * @param time   ticks, for the crawl and the swirl
     * @param height length of the tear
     * @param open   0..1, how wide it has opened
     * @param hue    0..1 shift of the spectrum across the layers
     * @param alpha  overall fade
     */
    public static void render(PoseStack poseStack, MultiBufferSource buffer, float time, float height, float open,
                              float hue, float alpha) {
        if (alpha <= 0.01F || height <= 0.01F) {
            return;
        }
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        float b = height * 0.5F;
        float a = height * (0.035F + 0.22F * open);

        // the void: dark and nearly opaque, so the tear reads as a hole
        VertexConsumer fill = buffer.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        float[][] inner = outline(a, b, time, 0);
        int voidA = clamp(0.88F * alpha);
        for (int i = 0; i < POINTS; i++) {
            float[] p0 = inner[i];
            float[] p1 = inner[(i + 1) % POINTS];
            vtx(fill, mat, pose, 0.0F, 0.0F, -0.01F, 0.5F, 0.5F, 10, 4, 26, voidA);
            vtx(fill, mat, pose, 0.0F, 0.0F, -0.01F, 0.5F, 0.5F, 10, 4, 26, voidA);
            vtx(fill, mat, pose, p1[0], p1[1], -0.01F, 1.0F, 1.0F, 26, 10, 48, voidA);
            vtx(fill, mat, pose, p0[0], p0[1], -0.01F, 0.0F, 1.0F, 26, 10, 48, voidA);
        }

        // swirling arms of light falling into the void
        VertexConsumer glow = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.PLASMA_BEAM_TEXTURE));
        int steps = 18;
        for (int j = 0; j < ARMS; j++) {
            float[] prev = null;
            for (int s = 0; s <= steps; s++) {
                float rho = 0.92F - 0.84F * s / steps;
                double phi = j * (Math.PI * 2.0 / ARMS) + rho * 4.2 - time * 0.07;
                float x = (float) Math.cos(phi) * rho * a * 0.85F;
                float y = (float) Math.sin(phi) * rho * b * 0.80F;
                float w = height * 0.022F * rho * (0.4F + 0.6F * open);
                if (prev != null) {
                    float dx = x - prev[0], dy = y - prev[1];
                    float len = (float) Math.max(1.0E-4, Math.sqrt(dx * dx + dy * dy));
                    float nx = -dy / len * w, ny = dx / len * w;
                    int c = PrismaticFxHelper.rainbowRgb(rho * 0.6F + j / (float) ARMS + hue + time * 0.004F);
                    int ca = clamp(alpha * open * 0.75F * (1.0F - rho * 0.5F));
                    float v0 = (s - 1) / (float) steps, v1 = s / (float) steps;
                    vtx(glow, mat, pose, prev[0] - nx, prev[1] - ny, 0.0F, 0.0F, v0, c >> 16 & 255, c >> 8 & 255, c & 255, ca);
                    vtx(glow, mat, pose, prev[0] + nx, prev[1] + ny, 0.0F, 1.0F, v0, c >> 16 & 255, c >> 8 & 255, c & 255, ca);
                    vtx(glow, mat, pose, x + nx, y + ny, 0.0F, 1.0F, v1, c >> 16 & 255, c >> 8 & 255, c & 255, ca);
                    vtx(glow, mat, pose, x - nx, y - ny, 0.0F, 0.0F, v1, c >> 16 & 255, c >> 8 & 255, c & 255, ca);
                }
                prev = new float[] {x, y};
            }
        }

        // the rims: a white lip on the void, then spectral layers stacked outward, each crawling on its own
        VertexConsumer rim = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(EDGE));
        for (int k = 0; k < LAYERS; k++) {
            float grow = 1.0F + k * 0.16F;
            float[][] pts = outline(a * grow + height * 0.012F * k, b * (1.0F + k * 0.05F), time, k);
            float thick = height * (0.030F + 0.018F * k) * (0.6F + 0.4F * open);
            int c = k == 0 ? 0xFFFFFF : PrismaticFxHelper.rainbowRgb(hue + k / (float) LAYERS + time * 0.003F);
            int ca = clamp(alpha * (k == 0 ? 0.95F : 0.70F - 0.08F * k));
            float z = 0.004F * (k + 1);
            float scroll = time * 0.01F * (k % 2 == 0 ? 1 : -1);
            for (int i = 0; i < POINTS; i++) {
                float[] p0 = pts[i];
                float[] p1 = pts[(i + 1) % POINTS];
                float[] n0 = normal(pts, i);
                float[] n1 = normal(pts, (i + 1) % POINTS);
                float u0 = i / (float) POINTS * 3.0F + scroll, u1 = (i + 1) / (float) POINTS * 3.0F + scroll;
                vtx(rim, mat, pose, p0[0], p0[1], z, u0, 0.0F, c >> 16 & 255, c >> 8 & 255, c & 255, ca);
                vtx(rim, mat, pose, p1[0], p1[1], z, u1, 0.0F, c >> 16 & 255, c >> 8 & 255, c & 255, ca);
                vtx(rim, mat, pose, p1[0] + n1[0] * thick, p1[1] + n1[1] * thick, z, u1, 1.0F, c >> 16 & 255, c >> 8 & 255, c & 255, ca);
                vtx(rim, mat, pose, p0[0] + n0[0] * thick, p0[1] + n0[1] * thick, z, u0, 1.0F, c >> 16 & 255, c >> 8 & 255, c & 255, ca);
            }
        }
    }

    /** A pointed lens whose sides crawl with jags; whole-number wave counts so the outline closes. */
    private static float[][] outline(float a, float b, float time, int layer) {
        float[][] pts = new float[POINTS][];
        for (int i = 0; i < POINTS; i++) {
            double th = i * (Math.PI * 2.0 / POINTS);
            double s = Math.sin(th);
            double jag = 1.0 + 0.14 * Math.sin(th * (7 + layer) + time * (0.11 + 0.02 * layer) + layer * 1.7)
                    + 0.10 * Math.sin(th * (13 + 2 * layer) - time * 0.17 + layer)
                    + 0.06 * Math.sin(th * 23 + time * 0.31);
            float x = (float) (a * s * Math.sqrt(Math.abs(s)) * jag);
            float y = (float) (-b * Math.cos(th) * (1.0 + 0.03 * Math.sin(th * 5 + time * 0.07)));
            pts[i] = new float[] {x, y};
        }
        return pts;
    }

    /** Outward normal at a point of the outline, from its neighbours. */
    private static float[] normal(float[][] pts, int i) {
        float[] p = pts[(i + POINTS - 1) % POINTS];
        float[] q = pts[(i + 1) % POINTS];
        float tx = q[0] - p[0], ty = q[1] - p[1];
        float len = (float) Math.max(1.0E-5, Math.sqrt(tx * tx + ty * ty));
        // the outline runs counter-clockwise from the bottom tip, so outward is the tangent turned clockwise
        float nx = ty / len, ny = -tx / len;
        float[] c = pts[i];
        if (nx * c[0] + ny * c[1] < 0.0F) {
            nx = -nx;
            ny = -ny;
        }
        return new float[] {nx, ny};
    }

    private static void vtx(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose, float x, float y, float z,
                            float u, float v, int r, int g, int b, int a) {
        vc.addVertex(mat, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    private static int clamp(float alpha) {
        return Math.max(0, Math.min(255, (int) (alpha * 255.0F)));
    }
}
