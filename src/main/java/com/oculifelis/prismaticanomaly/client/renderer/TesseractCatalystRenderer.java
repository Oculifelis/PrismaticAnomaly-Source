package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/**
 * The Tesseract Catalyst drawn as a real four-dimensional cube: its sixteen corners turn through the x-w and z-w
 * planes, are projected into 3D with perspective, and are joined by their 32 edges. Each edge is a see-through square
 * rod lit like an end rod, tinted by the fourth coordinate, inside a faint added halo box; each corner is a see-through
 * amethyst cube with one lit pixel at its heart. Faces carry vanilla block face shading in their vertex colour and are
 * drawn with unlit shaders. Textures stay at one texel per 1/16 block. Numbers, quads and UVs match
 * tools/retexture/tesseract_ethereal.py, which also writes the texture sheet.
 */
public class TesseractCatalystRenderer extends BlockEntityWithoutLevelRenderer {
    static final ResourceLocation TEX = PrismaticAnomalyMod.id("textures/item/tesseract_catalyst.png");
    private static final float RATE_XW = 0.55F, RATE_ZW = 0.34F;
    private static final float DIST = 3.0F, SCALE = 0.155F;
    private static final float TEXEL = 1F / 16F, ROD = 0.9F / 16F, NODE = 1.6F / 16F;
    static final float HUE0 = 0.65F, HUE_W = 0.11F, SAT = 0.50F;
    static final float ROD_ALPHA = 0.70F, CORNER_ALPHA = 0.55F;
    private static final float HALO_PAD = 0.35F / 16F;
    static final float HALO_K = 0.28F;
    private static final float SHEET_W = 32F, SHEET_H = 16F;
    static final float STRIP_U = 20F, HEART_U = 24F, HEART_V = 0F;
    static final float[][] SPOTS = {{5F, 5F}, {10.5F, 6F}, {6.5F, 10.5F}, {10F, 10F}, {8F, 4F}, {4F, 9F}};
    private static final float[][] CORNERS = new float[16][4];
    private static final int[][] EDGES = new int[32][2];

    static {
        for (int i = 0; i < 16; i++) {
            for (int k = 0; k < 4; k++) {
                CORNERS[i][k] = ((i >> (3 - k)) & 1) == 0 ? -1F : 1F;
            }
        }
        int n = 0;
        for (int i = 0; i < 16; i++) {
            for (int j = i + 1; j < 16; j++) {
                if (Integer.bitCount(i ^ j) == 1) {
                    EDGES[n][0] = i;
                    EDGES[n++][1] = j;
                }
            }
        }
    }

    public TesseractCatalystRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        float t = (Util.getMillis() % 3_600_000L) / 1000F;
        float a = RATE_XW * t, b = RATE_ZW * t;
        float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
        Vector3f[] p = new Vector3f[16];
        float[] f = new float[16], w = new float[16];
        for (int i = 0; i < 16; i++) {
            float x = CORNERS[i][0], y = CORNERS[i][1], z = CORNERS[i][2], q = CORNERS[i][3];
            // z-w first, then x-w (same order as rot4 in the preview script: Rxw @ Rzw @ v)
            float z1 = cb * z - sb * q, q1 = sb * z + cb * q;
            float x2 = ca * x - sa * q1, q2 = sa * x + ca * q1;
            f[i] = DIST / (DIST - q2);
            w[i] = q2;
            p[i] = new Vector3f(x2, y, z1).mul(f[i] * SCALE).add(0.5F, 0.5F, 0.5F);
        }
        PoseStack.Pose last = pose.last();
        int[] rgb = new int[32];
        VertexConsumer main = buffers.getBuffer(RenderType.text(TEX));
        for (int k = 0; k < 32; k++) {
            int i = EDGES[k][0], j = EDGES[k][1];
            rgb[k] = Mth.hsvToRgb(Mth.positiveModulo(HUE0 + HUE_W * (w[i] + w[j]) / 2F, 1F), SAT, 1F);
            edge(main, last, p[i], p[j], ROD * (f[i] + f[j]) / 2F, rgb[k]);
        }
        for (int i = 0; i < 16; i++) {
            corner(main, last, p[i], NODE * f[i], i, light);
        }
        VertexConsumer halo = buffers.getBuffer(RenderType.eyes(TEX));
        for (int k = 0; k < 32; k++) {
            int i = EDGES[k][0], j = EDGES[k][1];
            halo(halo, last, p[i], p[j], f[i], f[j], ROD * (f[i] + f[j]) / 2F, rgb[k]);
        }
    }

    /** The rod in three pieces like the end rod's shaft: a warm end texel, the white middle, a warm end texel. */
    private static void edge(VertexConsumer vc, PoseStack.Pose pose, Vector3f a, Vector3f b, float width, int rgb) {
        Vector3f d = new Vector3f(b).sub(a);
        float len = d.length() / TEXEL;
        if (len < 1.0E-3F) {
            return;
        }
        float e = 1F / len, wt = width / TEXEL;
        float[][] piece = {{0F, e, 1F, 1F}, {e, 1F - e, 7.5F - (len - 2F) / 2F, Math.min(12F, len - 2F)}, {1F - e, 1F, 14F, 1F}};
        for (int pi = 0; pi < 3; pi++) {
            Vector3f p0 = new Vector3f(d).mul(piece[pi][0]).add(a), p1 = new Vector3f(d).mul(piece[pi][1]).add(a);
            Vector3f[][] faces = rod(p0, p1, width / 2F);
            for (int k = 0; k < 6; k++) {
                if (k >= 4 && (pi == 1 || (k - 4) != (pi == 0 ? 0 : 1))) {
                    continue;   // only the rod's two outer end caps
                }
                float u0 = STRIP_U - wt / 2F + (k < 4 ? k % 2 : 0);
                float v0 = k < 4 ? piece[pi][2] : 1F, vl = k < 4 ? piece[pi][3] : 1F;
                emit(vc, pose, faces[k], u0, v0, wt, vl, rgb, 1F, ROD_ALPHA, LightTexture.FULL_BRIGHT, false);
            }
        }
    }

    /** A box a little wider than the rod, between the two corner cubes, added on top; sides only. */
    private static void halo(VertexConsumer vc, PoseStack.Pose pose, Vector3f a, Vector3f b, float fa, float fb, float width, int rgb) {
        Vector3f d = new Vector3f(b).sub(a);
        float len = d.length();
        if (len < 1.0E-4F) {
            return;
        }
        Vector3f dn = new Vector3f(d).div(len);
        Vector3f h0 = new Vector3f(dn).mul(NODE * fa / 2F).add(a), h1 = new Vector3f(dn).mul(-NODE * fb / 2F).add(b);
        Vector3f hd = new Vector3f(h1).sub(h0);
        if (hd.dot(d) <= 0F) {
            return;
        }
        float hw = width + 2F * HALO_PAD, hwt = hw / TEXEL, hl = Math.min(12F, hd.length() / TEXEL);
        Vector3f[][] faces = rod(h0, h1, hw / 2F);
        for (int k = 0; k < 4; k++) {
            emit(vc, pose, faces[k], STRIP_U - hwt / 2F + k % 2, 7.5F - hl / 2F, hwt, hl, rgb, HALO_K, 1F,
                    LightTexture.FULL_BRIGHT, true);
        }
    }

    /** A see-through cube cut from the amethyst block, and its one lit heart pixel. */
    private static void corner(VertexConsumer vc, PoseStack.Pose pose, Vector3f c, float size, int index, int light) {
        Vector3f[][] faces = cube(c, size / 2F);
        float st = size / TEXEL, h = Math.min(st, 15F) / 2F;
        for (int m = 0; m < 6; m++) {
            float[] spot = SPOTS[(index + m) % 6];
            float cx = Mth.clamp(spot[0], h, 16F - h), cy = Mth.clamp(spot[1], h, 16F - h);
            emit(vc, pose, faces[m], cx - h, cy - h, 2F * h, 2F * h, 0xFFFFFF, 1F, CORNER_ALPHA, light, false);
        }
        Vector3f[][] heart = cube(c, TEXEL / 2F);
        for (int m = 0; m < 6; m++) {
            emit(vc, pose, heart[m], HEART_U, HEART_V, 1F, 1F, 0xFFFFFF, 1F, 1F, LightTexture.FULL_BRIGHT, false);
        }
    }

    /** Square rod from p0 to p1: four sides (v along the rod), then the end at p0 and the end at p1; each face is
     * its four corners followed by its normal. */
    static Vector3f[][] rod(Vector3f p0, Vector3f p1, float half) {
        Vector3f dl = new Vector3f(p1).sub(p0);
        Vector3f d = new Vector3f(dl).normalize();
        Vector3f ref = Math.abs(d.y) < 0.9F ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        Vector3f u = new Vector3f(d).cross(ref).normalize();
        Vector3f v = new Vector3f(d).cross(u);
        Vector3f[][] out = new Vector3f[6][];
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int k = 0; k < 4; k++) {
            float su = sides[k][0], sv = sides[k][1];
            Vector3f n = new Vector3f(u).mul(su).add(new Vector3f(v).mul(sv));
            Vector3f s = new Vector3f(v).mul(su).sub(new Vector3f(u).mul(sv)).mul(half);
            Vector3f c = new Vector3f(n).mul(half).add(p0);
            out[k] = new Vector3f[]{new Vector3f(c).sub(s), new Vector3f(c).add(s), new Vector3f(c).add(s).add(dl),
                    new Vector3f(c).sub(s).add(dl), n};
        }
        Vector3f uh = new Vector3f(u).mul(half), vh = new Vector3f(v).mul(half);
        for (int k = 0; k < 2; k++) {
            Vector3f e = k == 0 ? p0 : p1;
            out[4 + k] = new Vector3f[]{new Vector3f(e).sub(uh).sub(vh), new Vector3f(e).add(uh).sub(vh),
                    new Vector3f(e).add(uh).add(vh), new Vector3f(e).sub(uh).add(vh), new Vector3f(d).mul(k == 0 ? -1F : 1F)};
        }
        return out;
    }

    /** Axis-aligned cube, faces in the order -x, +x, -y, +y, -z, +z; tops and bottoms take u along x and v along z,
     * sides take v running down. */
    static Vector3f[][] cube(Vector3f c, float half) {
        Vector3f[][] out = new Vector3f[6][];
        for (int ax = 0; ax < 3; ax++) {
            for (int sg = 0; sg < 2; sg++) {
                float sgn = sg == 0 ? -1F : 1F;
                Vector3f n = new Vector3f(ax == 0 ? sgn : 0, ax == 1 ? sgn : 0, ax == 2 ? sgn : 0);
                int ia = ax == 0 ? 1 : 0, ib = ax == 2 ? 1 : 2;
                Vector3f ea = new Vector3f().setComponent(ia, half), eb = new Vector3f().setComponent(ib, half);
                Vector3f cc = new Vector3f(n).mul(half).add(c);
                Vector3f[] q;
                if (ax == 1) {
                    q = new Vector3f[]{new Vector3f(cc).sub(ea).sub(eb), new Vector3f(cc).add(ea).sub(eb),
                            new Vector3f(cc).add(ea).add(eb), new Vector3f(cc).sub(ea).add(eb)};
                } else {
                    Vector3f up = ib == 1 ? eb : ea, side = ib == 1 ? ea : eb;
                    q = new Vector3f[]{new Vector3f(cc).sub(side).add(up), new Vector3f(cc).add(side).add(up),
                            new Vector3f(cc).add(side).sub(up), new Vector3f(cc).sub(side).sub(up)};
                }
                out[ax * 2 + sg] = new Vector3f[]{q[0], q[1], q[2], q[3], n};
            }
        }
        return out;
    }

    /** Vanilla block face shading (top 1.0, north/south 0.8, east/west 0.6, bottom 0.5), blended for turned faces. */
    private static float shade(Vector3f n) {
        return n.x * n.x * 0.6F + n.z * n.z * 0.8F + n.y * n.y * (n.y > 0F ? 1F : 0.5F);
    }

    /** One face: texel box (u0, v0, du, dv) on the 32x16 sheet laid on corners 0..3 in order, wound to face its
     * normal. */
    static void emit(VertexConsumer vc, PoseStack.Pose pose, Vector3f[] face, float u0, float v0, float du, float dv,
                             int rgb, float k, float alpha, int light, boolean entityFormat) {
        Vector3f n = face[4];
        float s = shade(n) * k;
        int r = Math.min(255, Math.round((rgb >> 16 & 255) * s)), g = Math.min(255, Math.round((rgb >> 8 & 255) * s));
        int bl = Math.min(255, Math.round((rgb & 255) * s)), al = Math.round(255F * alpha);
        float ua = u0 / SHEET_W, ub = (u0 + du) / SHEET_W, va = v0 / SHEET_H, vb = (v0 + dv) / SHEET_H;
        float[][] uv = {{ua, va}, {ub, va}, {ub, vb}, {ua, vb}};
        Vector3f e1 = new Vector3f(face[1]).sub(face[0]), e2 = new Vector3f(face[2]).sub(face[0]);
        int[] order = e1.cross(e2).dot(n) >= 0F ? new int[]{0, 1, 2, 3} : new int[]{0, 3, 2, 1};
        for (int o : order) {
            Vector3f pt = face[o];
            VertexConsumer vx = vc.addVertex(pose, pt.x, pt.y, pt.z).setColor(r, g, bl, al).setUv(uv[o][0], uv[o][1]);
            if (entityFormat) {
                vx.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, n.x, n.y, n.z);
            } else {
                vx.setLight(light);
            }
        }
    }
}
