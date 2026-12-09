package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.block.entity.AuroraBrazierBlockEntity;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The Aurora Brazier's flame, built the Ultima Ratio spirit-flame way: a spine of 22 points bent by slow sine waves,
 * a width that swells then tapers, and ribbons turned to face the camera along it. Five see-through strands in aurora
 * colours, a narrow white core drawn additive, and twelve short licks that curl off the sides back toward the root,
 * each fading in and out on its own beat. Every ribbon samples one of eight frames of a wavy flame strip, so it churns.
 */
public class AuroraBrazierRenderer implements BlockEntityRenderer<AuroraBrazierBlockEntity> {
    public static final ResourceLocation FLAME = PrismaticAnomalyMod.id("textures/fx/spirit_flame.png");
    private static final int SPINE = 22;
    private static final int FRAMES = 8;
    private static final int LICKS = 12;
    /** The top of the crystal bed inside the bowl. */
    private static final float BASE_Y = 9.0F / 16.0F;
    private static final float HEIGHT = 0.72F;
    private static final float WIDTH = 0.48F;
    /** Below 1 the sway, churn and licks run slower so the low flame burns calmly. */
    private static final float SPEED = 0.75F;
    /** Cyan, teal-green, violet, magenta and blue, the aurora's own range. */
    private static final int[] AURORA = {0x4FFFE0, 0x3DFF9A, 0x9A5CFF, 0xFF4FD8, 0x4F8CFF};

    public AuroraBrazierRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(AuroraBrazierBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        if (be.getLevel() == null) {
            return;
        }
        BlockPos pos = be.getBlockPos();
        float t = ((be.getLevel().getGameTime() % 24000L) + partialTick + (pos.hashCode() & 255)) * SPEED;
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        // the way to the camera, in the block's own space
        float cx = (float) (cam.x - (pos.getX() + 0.5));
        float cy = (float) (cam.y - (pos.getY() + BASE_Y + HEIGHT * 0.4F));
        float cz = (float) (cam.z - (pos.getZ() + 0.5));

        poseStack.pushPose();
        poseStack.translate(0.5F, BASE_Y, 0.5F);
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();

        // fetch each buffer only when drawing to it: asking for a second render type ends the first one's buffer
        VertexConsumer soft = buffer.getBuffer(PrismaticRenderTypes.translucentGlow(FLAME));

        // the five strands, each with its own sway and a little offset, all on the one flame
        for (int k = 0; k < AURORA.length; k++) {
            float[][] spine = spine(t, k * 1.37F, 1.0F - 0.06F * k, (k - 2) * 0.05F);
            int frame = (int) (t * 0.35F + k * 3) % FRAMES;
            ribbon(soft, mat, pose, spine, WIDTH * (1.0F - 0.1F * Math.abs(k - 2)), frame, AURORA[k], 0.70F, cx, cy, cz);
        }
        VertexConsumer add = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(FLAME));
        // the white core, narrow and short, drawn additive so it burns
        float[][] core = spine(t, 0.4F, 0.72F, 0.0F);
        ribbon(add, mat, pose, core, WIDTH * 0.32F, (int) (t * 0.5F) % FRAMES, 0xFFFFFF, 0.9F, cx, cy, cz);
        // a soft additive bloom over the strands so the colours glow
        ribbon(add, mat, pose, spine(t, 2.1F, 0.9F, 0.0F), WIDTH * 1.1F, (int) (t * 0.3F + 4) % FRAMES, 0x6FD8FF, 0.25F, cx, cy, cz);

        // licks: short tongues that break off the sides and curl back toward the root
        float[][] main = spine(t, 0.0F, 1.0F, 0.0F);
        for (int i = 0; i < LICKS; i++) {
            float cycle = frac(t / (26.0F + 5.0F * (i % 4)) + i * 0.377F);
            float life = (float) Math.sin(cycle * Math.PI);
            if (life <= 0.05F) {
                continue;
            }
            float s0 = 0.12F + 0.55F * frac(i * 0.618F);
            int at = Math.min(SPINE - 1, (int) (s0 * (SPINE - 1)));
            float[] root = main[at];
            double dirAng = i * 2.39996 + t * 0.01;
            float dx = (float) Math.cos(dirAng), dz = (float) Math.sin(dirAng);
            float len = HEIGHT * (0.22F + 0.12F * (i % 3)) * (0.5F + 0.5F * life);
            float[][] lick = new float[8][];
            for (int j = 0; j < 8; j++) {
                float u = j / 7.0F;
                float out = (float) Math.sin(u * Math.PI * 0.85) * len * 0.55F * (1.0F - 0.5F * u);
                float up = u * len + cycle * HEIGHT * 0.15F;
                lick[j] = new float[] {root[0] + dx * out, root[1] + up, root[2] + dz * out, 1.0F - u};
            }
            int c = AURORA[i % AURORA.length];
            ribbon(add, mat, pose, lick, WIDTH * 0.28F, (i + (int) (t * 0.4F)) % FRAMES, c, 0.55F * life, cx, cy, cz);
        }
        poseStack.popPose();
    }

    /**
     * The flame's spine from the bowl up: x, y, z and the width factor at each point. The sway grows toward the tip and
     * moves slowly; {@code phase} gives each strand its own, {@code tall} its height and {@code lean} a sideways nudge.
     */
    private static float[][] spine(float t, float phase, float tall, float lean) {
        float[][] p = new float[SPINE][];
        float h = HEIGHT * tall * (0.94F + 0.06F * (float) Math.sin(t * 0.09F + phase));
        for (int i = 0; i < SPINE; i++) {
            float s = i / (float) (SPINE - 1);
            float sway = (float) Math.pow(s, 1.5);
            float x = sway * (0.10F * (float) Math.sin(s * 5.0F - t * 0.11F + phase)
                    + 0.05F * (float) Math.sin(s * 11.0F - t * 0.23F + phase * 2.0F)) + lean * s;
            float z = sway * (0.10F * (float) Math.sin(s * 4.0F - t * 0.09F + phase + 1.7F)
                    + 0.05F * (float) Math.sin(s * 9.0F - t * 0.19F + phase * 1.3F));
            // swells off the root, then tapers to a point
            float w = (0.55F + 1.8F * s) * (float) Math.pow(1.0F - s, 1.3F) * 1.45F;
            p[i] = new float[] {x, s * h, z, w};
        }
        return p;
    }

    /** A camera-facing ribbon along the points; the strip's v runs root (bottom of the frame) to tip. */
    private static void ribbon(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose, float[][] pts, float width,
                               int frame, int rgb, float alpha, float cx, float cy, float cz) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        int a = Math.max(0, Math.min(255, (int) (alpha * 255.0F)));
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES;
        float[] prevL = null, prevR = null;
        float prevV = 1.0F;
        int n = pts.length;
        for (int i = 0; i < n; i++) {
            float[] p = pts[i];
            float[] q = pts[Math.min(n - 1, i + 1)];
            float[] o = pts[Math.max(0, i - 1)];
            float tx = q[0] - o[0], ty = q[1] - o[1], tz = q[2] - o[2];
            // side = tangent x (point -> camera), so the ribbon turns its face to the camera along its whole length
            float vx = cx - p[0], vy = cy - p[1], vz = cz - p[2];
            float sx = ty * vz - tz * vy, sy = tz * vx - tx * vz, sz = tx * vy - ty * vx;
            float len = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (len < 1.0E-6F) {
                sx = 1.0F; sy = 0.0F; sz = 0.0F; len = 1.0F;
            }
            float w = width * p[3] * 0.5F / len;
            float[] left = {p[0] - sx * w, p[1] - sy * w, p[2] - sz * w};
            float[] right = {p[0] + sx * w, p[1] + sy * w, p[2] + sz * w};
            float v = 1.0F - i / (float) (n - 1);
            if (prevL != null) {
                vtx(vc, mat, pose, prevL, u0, prevV, r, g, b, a);
                vtx(vc, mat, pose, prevR, u1, prevV, r, g, b, a);
                vtx(vc, mat, pose, right, u1, v, r, g, b, a);
                vtx(vc, mat, pose, left, u0, v, r, g, b, a);
            }
            prevL = left;
            prevR = right;
            prevV = v;
        }
    }

    private static void vtx(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose, float[] p, float u, float v,
                            int r, int g, int b, int a) {
        vc.addVertex(mat, p[0], p[1], p[2]).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static float frac(float x) {
        return x - (float) Math.floor(x);
    }

    @Override
    public AABB getRenderBoundingBox(AuroraBrazierBlockEntity be) {
        BlockPos p = be.getBlockPos();
        return new AABB(p.getX() - 0.5, p.getY(), p.getZ() - 0.5, p.getX() + 1.5, p.getY() + 2.2, p.getZ() + 1.5);
    }
}
