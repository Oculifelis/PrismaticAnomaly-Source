package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.HyperfoldGeometry;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.world.phys.Vec3;

/**
 * The Hyperfold: a camera-facing folding core (prismatic_hyperfold.fsh) with a silver-gold eye slit, inside a tesseract
 * built like the Tesseract Catalyst (see-through end-rod rods tinted by the fourth coordinate, see-through amethyst
 * corner cubes with one lit heart pixel), and two rune rings. Everything keeps one texel per 1/16 block at the boss's
 * scale; the parts shrink with the scale for the smaller avatar. Matches option_mix1 in
 * tools/retexture/hyperfold_dirs.py.
 */
public final class HyperfoldRenderHelper {
    // All 16 vertices of a 4D Tesseract: (+/-1, +/-1, +/-1, +/-1)
    private static final float[][] VERTS_4D = new float[16][4];
    // All 32 edges connecting vertices that differ in exactly 1 bit
    private static final int[][] EDGES_4D = new int[32][2];

    static final ResourceLocation RUNE_RING_TEXTURE = PrismaticAnomalyMod.id("textures/fx/hyperfold_rune_ring.png");
    private static final ResourceLocation WHITE = PrismaticAnomalyMod.id("textures/fx/white.png");
    private static final int[] SPECTRUM = {0xA844FF, 0xFF3CA6, 0xFFD86B, 0x2BE8FF, 0x2CEFA8};
    private static final int EYE_RIM = 0xD8C98A, EYE_CORE = 0xFFFBEE;
    private static final float TEXEL = 1F / 16F;
    /** Part sizes in blocks at the boss's scale and f = 1. */
    private static final float BOSS_SCALE = HyperfoldGeometry.BOSS_SCALE;
    private static final float NODE = HyperfoldGeometry.NODE_WIDTH;
    private static final float ROD = 4F / 16F, HALO_PAD = 1F / 16F;
    /** Longest rod piece in texels; longer rods repeat the end rod strip instead of stretching it. */
    private static final float SEG = 12F;
    static final float RING_K = 0.55F;

    static {
        for (int i = 0; i < 16; i++) {
            VERTS_4D[i][0] = ((i & 1) != 0) ? 1.0F : -1.0F;
            VERTS_4D[i][1] = ((i & 2) != 0) ? 1.0F : -1.0F;
            VERTS_4D[i][2] = ((i & 4) != 0) ? 1.0F : -1.0F;
            VERTS_4D[i][3] = ((i & 8) != 0) ? 1.0F : -1.0F;
        }
        int e = 0;
        for (int i = 0; i < 16; i++) {
            for (int bit = 0; bit < 4; bit++) {
                int j = i ^ (1 << bit);
                if (i < j) {
                    EDGES_4D[e][0] = i;
                    EDGES_4D[e][1] = j;
                    e++;
                }
            }
        }
    }

    public static void renderHyperfold(PoseStack poseStack, MultiBufferSource buffer, float scale, float time, float phaseAlpha) {
        renderHyperfold(poseStack, buffer, scale, time, phaseAlpha, true);
    }

    /** The Hyperfold, with or without its two rune rings (the death draws its own rings). */
    public static void renderHyperfold(PoseStack poseStack, MultiBufferSource buffer, float scale, float time, float phaseAlpha,
                                       boolean rings) {
        float k = scale / BOSS_SCALE;

        // 1. Camera-facing folding core and the eye slit in front of it
        boolean custom = PrismaticShaders.shouldUseCustomHyperfoldShader();
        VertexConsumer coreVc = buffer.getBuffer(PrismaticShaders.getHyperfoldRenderType());

        poseStack.pushPose();
        Quaternionf camRot = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        poseStack.mulPose(camRot);
        PoseStack.Pose corePose = poseStack.last();
        Matrix4f coreMat = corePose.pose();
        float r = scale * 1.45F;
        int a = Math.max(0, Math.min(255, (int) (phaseAlpha * 255.0F)));
        // The shader reads the texel count across the quad from red, so its texels stay 1/16 block wide.
        int texels = Mth.clamp(Math.round(2F * r / TEXEL), 8, 255);
        int cr = custom ? texels : 255;
        emitQuad(coreVc, coreMat, corePose, -r, -r, 0, r, -r, 0, r, r, 0, -r, r, 0, cr, 255, 255, a, custom);
        renderEye(buffer.getBuffer(RenderType.entityTranslucentEmissive(WHITE)), coreMat, corePose, texels, 2F * r / texels, time, a);
        poseStack.popPose();

        // 2. Real 4D-rotated, projected tesseract: XW, YW, ZW then XY, so inner cubes turn inside-out into outer cubes
        Vector3f[] p = new Vector3f[16];
        float[] f = new float[16], w = new float[16];
        project(scale, time, p, f, w);

        PoseStack.Pose pose = poseStack.last();
        renderEdges(poseStack, buffer, scale, time, phaseAlpha, k, p, f, w, pose, rings);
    }

    private static void project(float scale, float time, Vector3f[] p, float[] f, float[] w) {
        float aXW = time * 0.065F;
        float aYW = time * 0.048F;
        float aZW = time * 0.037F;
        float aXY = time * 0.025F;

        float cXW = (float) Math.cos(aXW), sXW = (float) Math.sin(aXW);
        float cYW = (float) Math.cos(aYW), sYW = (float) Math.sin(aYW);
        float cZW = (float) Math.cos(aZW), sZW = (float) Math.sin(aZW);
        float cXY = (float) Math.cos(aXY), sXY = (float) Math.sin(aXY);

        for (int i = 0; i < 16; i++) {
            float x = VERTS_4D[i][0];
            float y = VERTS_4D[i][1];
            float z = VERTS_4D[i][2];
            float q = VERTS_4D[i][3];

            float nx = x * cXW - q * sXW;
            float nq = x * sXW + q * cXW;
            x = nx; q = nq;

            float ny = y * cYW - q * sYW;
            nq = y * sYW + q * cYW;
            y = ny; q = nq;

            float nz = z * cZW - q * sZW;
            nq = z * sZW + q * cZW;
            z = nz; q = nq;

            nx = x * cXY - y * sXY;
            ny = x * sXY + y * cXY;
            x = nx; y = ny;

            // 4D -> 3D perspective (w moves vertices in & out of 3D space)
            f[i] = HyperfoldGeometry.PROJECTION / (HyperfoldGeometry.W_DISTANCE - q);
            w[i] = q / 2F;
            p[i] = new Vector3f(x, y, z).mul(f[i] * scale);
        }
    }

    /** The tesseract's edges as thin lines of one colour, for the Hyperfold's death slices. */
    static void renderWireframe(PoseStack pose, VertexConsumer output, float size, float time, int color, float alpha, double width) {
        Vector3f[] points = new Vector3f[16];
        project(size, time, points, new float[16], new float[16]);
        for (int[] edge : EDGES_4D) {
            Vector3f a = points[edge[0]];
            Vector3f b = points[edge[1]];
            PrismaticLightGeometry.beam(pose, output, new Vec3(a.x, a.y, a.z), new Vec3(b.x, b.y, b.z), width, color, alpha);
        }
    }

    /** Where the rune rings settle below the core as the Hyperfold dies, relative to the core. */
    static float deathRingY() {
        return -HyperfoldGeometry.radius(BOSS_SCALE) * 0.75F;
    }

    private static void renderEdges(PoseStack poseStack, MultiBufferSource buffer, float scale, float time,
                                    float phaseAlpha, float k, Vector3f[] p, float[] f, float[] w, PoseStack.Pose pose,
                                    boolean rings) {
        float rodAlpha = TesseractCatalystRenderer.ROD_ALPHA * phaseAlpha;
        float cornerAlpha = TesseractCatalystRenderer.CORNER_ALPHA * phaseAlpha;
        int[] rgb = new int[32];
        VertexConsumer main = buffer.getBuffer(RenderType.text(TesseractCatalystRenderer.TEX));
        for (int e = 0; e < 32; e++) {
            int i = EDGES_4D[e][0], j = EDGES_4D[e][1];
            rgb[e] = Mth.hsvToRgb(Mth.positiveModulo(TesseractCatalystRenderer.HUE0 + TesseractCatalystRenderer.HUE_W * (w[i] + w[j]) / 2F, 1F),
                    TesseractCatalystRenderer.SAT, 1F);
            rod(main, pose, p[i], p[j], ROD * k * (f[i] + f[j]) / 2F, rgb[e], rodAlpha);
        }
        for (int i = 0; i < 16; i++) {
            corner(main, pose, p[i], NODE * k * f[i], TEXEL * k, i, cornerAlpha);
        }
        VertexConsumer halo = buffer.getBuffer(RenderType.eyes(TesseractCatalystRenderer.TEX));
        for (int e = 0; e < 32; e++) {
            int i = EDGES_4D[e][0], j = EDGES_4D[e][1];
            halo(halo, pose, p[i], p[j], NODE * k * f[i], NODE * k * f[j], (ROD * (f[i] + f[j]) / 2F + 2F * HALO_PAD) * k, rgb[e],
                    TesseractCatalystRenderer.HALO_K * phaseAlpha);
        }

        // 3. Two rune rings, runes and rim only, each one hard spectrum stop
        for (int i = 0; rings && i < 2; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(time * (4.0F + i * 3.0F) * (i == 0 ? 1 : -1)));
            poseStack.mulPose(Axis.XP.rotationDegrees(62.0F * (i + 1) + (float) Math.sin(time * 0.08F) * 24.0F));
            int ring = dim(nearestStop(PrismaticFxHelper.rainbowRgb(time * 0.03F + i * 0.5F)), RING_K * phaseAlpha);
            PrismaticFxHelper.renderRing(poseStack, buffer, RUNE_RING_TEXTURE, scale * 1.1F, scale * 1.65F, ring, 1F);
            poseStack.popPose();
        }
    }

    /** The eye slit, four texels wide: a silver-gold rim round a two-texel pale core; it opens and closes. */
    private static void renderEye(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose, int texels, float texel, float time, int a) {
        float s = Math.abs(Mth.sin(time * 0.075F * 0.65F));
        float blink = Mth.clamp((s - 0.15F) / 0.2F, 0F, 1F);
        blink = blink * blink * (3F - 2F * blink);
        int half = Math.round(texels * (0.12F * blink + 0.02F));
        if (half <= 0) {
            return;
        }
        float z = texel * 0.5F;
        eyeRect(vc, mat, pose, 2F * texel, half * texel, z, EYE_RIM, a);
        if (half > 1) {
            eyeRect(vc, mat, pose, texel, (half - 1) * texel, z * 1.5F, EYE_CORE, a);
        }
    }

    private static void eyeRect(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose, float hx, float hy, float z, int rgb, int a) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        emitEdge(vc, mat, pose, -hx, -hy, z, hx, -hy, z, hx, hy, z, -hx, hy, z, r, g, b, a);
    }

    /** One rod, cut into pieces of at most twelve texels so the end rod strip keeps one texel per 1/16 block. */
    private static void rod(VertexConsumer vc, PoseStack.Pose pose, Vector3f a, Vector3f b, float width, int rgb, float alpha) {
        Vector3f d = new Vector3f(b).sub(a);
        float len = d.length() / TEXEL;
        if (len < 1.0E-3F) {
            return;
        }
        int pieces = Math.max(1, (int) Math.ceil(len / SEG));
        float vl = Math.min(SEG, len / pieces), wt = width / TEXEL;
        for (int s = 0; s < pieces; s++) {
            Vector3f p0 = new Vector3f(d).mul((float) s / pieces).add(a);
            Vector3f p1 = new Vector3f(d).mul((float) (s + 1) / pieces).add(a);
            Vector3f[][] faces = TesseractCatalystRenderer.rod(p0, p1, width / 2F);
            for (int m = 0; m < 4; m++) {
                TesseractCatalystRenderer.emit(vc, pose, faces[m], TesseractCatalystRenderer.STRIP_U - wt / 2F, 7.5F - vl / 2F, wt, vl,
                        rgb, 1F, alpha, LightTexture.FULL_BRIGHT, false);
            }
        }
    }

    /** A box a little wider than the rod, between the two corner cubes, added on top; sides only. */
    private static void halo(VertexConsumer vc, PoseStack.Pose pose, Vector3f a, Vector3f b, float nodeA, float nodeB, float width,
                             int rgb, float k) {
        Vector3f d = new Vector3f(b).sub(a);
        float len = d.length();
        if (len < 1.0E-4F) {
            return;
        }
        Vector3f dn = new Vector3f(d).div(len);
        Vector3f h0 = new Vector3f(dn).mul(nodeA / 2F).add(a), h1 = new Vector3f(dn).mul(-nodeB / 2F).add(b);
        if (new Vector3f(h1).sub(h0).dot(d) <= 0F) {
            return;
        }
        float wt = width / TEXEL;
        Vector3f[][] faces = TesseractCatalystRenderer.rod(h0, h1, width / 2F);
        for (int m = 0; m < 4; m++) {
            TesseractCatalystRenderer.emit(vc, pose, faces[m], TesseractCatalystRenderer.STRIP_U - wt / 2F, 2F, wt, 12F, rgb, k, 1F,
                    LightTexture.FULL_BRIGHT, true);
        }
    }

    /** A see-through cube cut from the amethyst block, and its one lit heart pixel. */
    private static void corner(VertexConsumer vc, PoseStack.Pose pose, Vector3f c, float size, float heart, int index, float alpha) {
        Vector3f[][] faces = TesseractCatalystRenderer.cube(c, size / 2F);
        float h = Math.min(size / TEXEL, 15F) / 2F;
        for (int m = 0; m < 6; m++) {
            float[] spot = TesseractCatalystRenderer.SPOTS[(index + m) % 6];
            float cx = Mth.clamp(spot[0], h, 16F - h), cy = Mth.clamp(spot[1], h, 16F - h);
            TesseractCatalystRenderer.emit(vc, pose, faces[m], cx - h, cy - h, 2F * h, 2F * h, 0xFFFFFF, 1F, alpha,
                    LightTexture.FULL_BRIGHT, false);
        }
        Vector3f[][] core = TesseractCatalystRenderer.cube(c, heart);
        for (int m = 0; m < 6; m++) {
            TesseractCatalystRenderer.emit(vc, pose, core[m], TesseractCatalystRenderer.HEART_U, TesseractCatalystRenderer.HEART_V, 1F, 1F,
                    0xFFFFFF, 1F, 1F, LightTexture.FULL_BRIGHT, false);
        }
    }

    static int nearestStop(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        int best = SPECTRUM[0], bestD = Integer.MAX_VALUE;
        for (int stop : SPECTRUM) {
            int dr = r - (stop >> 16 & 255), dg = g - (stop >> 8 & 255), db = b - (stop & 255);
            int dd = dr * dr + dg * dg + db * db;
            if (dd < bestD) {
                bestD = dd;
                best = stop;
            }
        }
        return best;
    }

    static int dim(int rgb, float k) {
        int r = Math.round((rgb >> 16 & 255) * k), g = Math.round((rgb >> 8 & 255) * k), b = Math.round((rgb & 255) * k);
        return Mth.clamp(r, 0, 255) << 16 | Mth.clamp(g, 0, 255) << 8 | Mth.clamp(b, 0, 255);
    }

    private static void emitQuad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                                 float x0, float y0, float z0, float x1, float y1, float z1,
                                 float x2, float y2, float z2, float x3, float y3, float z3,
                                 int r, int g, int b, int a, boolean custom) {
        if (custom) {
            vc.addVertex(mat, x0, y0, z0).setUv(0, 0).setColor(r, g, b, a);
            vc.addVertex(mat, x1, y1, z1).setUv(1, 0).setColor(r, g, b, a);
            vc.addVertex(mat, x2, y2, z2).setUv(1, 1).setColor(r, g, b, a);
            vc.addVertex(mat, x3, y3, z3).setUv(0, 1).setColor(r, g, b, a);
        } else {
            emitEdge(vc, mat, pose, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b, a);
        }
    }

    private static void emitEdge(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                                 float x0, float y0, float z0, float x1, float y1, float z1,
                                 float x2, float y2, float z2, float x3, float y3, float z3,
                                 int r, int g, int b, int a) {
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    private HyperfoldRenderHelper() {}
}
