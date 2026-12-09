package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.SpireBloomEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.quad;

/**
 * Five rings of spires of light punch out of the ground in quick waves, the first tall and tight, the last wide and low.
 * At the turn they burst apart, chunks of the real ground are torn up and hang at the top of their climb, then all of
 * them come down at once in a flash and a rolling wave of light. Each spire is pure prismatic light: a white-hot core
 * in a sheath of rolling colour.
 */
public class SpireBloomRenderer extends EntityRenderer<SpireBloomEntity> {
    private final Map<Integer, Layout> layouts = new HashMap<>();
    private int shook = -1;

    public SpireBloomRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(SpireBloomEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    /** Ground heights and block looks, worked out once per cast. */
    private static final class Layout {
        final double[][] spireY = new double[SpireBloomEntity.RINGS][];
        final double[] slabY = new double[SpireBloomEntity.SLABS];
        final double[] landY = new double[SpireBloomEntity.SLABS];
        final BlockState[] slabTop = new BlockState[SpireBloomEntity.SLABS];
        final BlockState[] slabUnder = new BlockState[SpireBloomEntity.SLABS];
    }

    private static BlockState solid(Level level, BlockPos pos, BlockState fallback) {
        BlockState state = level.getBlockState(pos);
        boolean usable = state.getRenderShape() == RenderShape.MODEL && state.isCollisionShapeFullBlock(level, pos)
                && state.getFluidState().isEmpty();
        return usable ? state : fallback;
    }

    private Layout layout(SpireBloomEntity e) {
        Layout l = layouts.get(e.getId());
        if (l != null) return l;
        if (layouts.size() > 16) layouts.clear();
        l = new Layout();
        Level level = e.level();
        int seed = e.seed();
        for (int k = 0; k < SpireBloomEntity.RINGS; k++) {
            int n = SpireBloomEntity.ringCount(k);
            l.spireY[k] = new double[n];
            for (int i = 0; i < n; i++) {
                double[] s = SpireBloomEntity.spire(seed, k, i);
                double gy = TertiaryFx.groundY(level, e.getX() + s[0], e.getY(), e.getZ() + s[1]);
                l.spireY[k][i] = gy - e.getY();
            }
        }
        for (int j = 0; j < SpireBloomEntity.SLABS; j++) {
            double[] s = SpireBloomEntity.slab(seed, j);
            double gy = TertiaryFx.groundY(level, e.getX() + s[0], e.getY(), e.getZ() + s[1]);
            l.slabY[j] = gy - e.getY();
            l.landY[j] = TertiaryFx.groundY(level, e.getX() + s[2], e.getY(), e.getZ() + s[3]) - e.getY();
            BlockPos below = BlockPos.containing(e.getX() + s[0], gy - 0.5, e.getZ() + s[1]);
            l.slabTop[j] = solid(level, below, Blocks.STONE.defaultBlockState());
            l.slabUnder[j] = solid(level, below.below(), l.slabTop[j]);
        }
        layouts.put(e.getId(), l);
        return l;
    }

    @Override
    public void render(SpireBloomEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.age() + partial;
        Layout l = layout(e);
        int seed = e.seed();
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(e.getPosition(partial));
        float endFade = Mth.clamp((SpireBloomEntity.END - t) / 10F, 0, 1);
        VertexConsumer soft = TertiaryFx.soft(buffers);

        // A soft pool of light where the bloom will open.
        float mark = Mth.clamp(t / 4F, 0, 1) * Mth.clamp((SpireBloomEntity.SHATTER - t) / 8F, 0, 1);
        if (mark > 0) {
            TertiaryFx.groundGlow(pose, buffers, new Vec3(0, 0.05, 0), 4.0, 0xFFF4D8, mark * 0.6F);
        }

        for (int k = 0; k < SpireBloomEntity.RINGS; k++) {
            float born = k * SpireBloomEntity.RING_GAP;
            float rise = Mth.clamp((t - born) / 4F, 0, 1);
            if (rise <= 0) continue;
            int n = SpireBloomEntity.ringCount(k);
            for (int i = 0; i < n; i++) {
                double[] s = SpireBloomEntity.spire(seed, k, i);
                Vec3 ground = new Vec3(s[0], l.spireY[k][i], s[1]);
                Vec3 out = new Vec3(s[0], 0, s[1]);
                out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                Vec3 axisDir = new Vec3(0, 1, 0).add(out.scale(s[3])).normalize();
                double height = s[2] + 0.6;
                int salt = k * 131 + i * 17 + seed;
                if (t < SpireBloomEntity.SHATTER) {
                    float grow = PrismaticFxHelper.easeOutBack(rise);
                    if (rise < 1) orb(pose, soft, ground.add(0, 0.4, 0), 1.3 * (1 - rise) + 0.3, 0xFFFFFF, (1 - rise) * 0.8F);
                    energySpire(pose, buffers, cam, ground, axisDir, height * grow, k, i, t, 1F);
                    float pre = Mth.clamp((t - (SpireBloomEntity.SHATTER - 8)) / 8F, 0, 1);
                    if (pre > 0) orb(pose, soft, ground.add(axisDir.scale(height * grow * 0.7)), 0.5 + pre * 0.6, tint(k, i, t), pre * 0.7F);
                } else {
                    float since = t - SpireBloomEntity.SHATTER;
                    energyBurst(pose, buffers, soft, cam, ground, axisDir, height, out, k, i, t, since, salt);
                }
            }
        }

        if (t >= SpireBloomEntity.SHATTER && t < SpireBloomEntity.SHATTER + 7) {
            float f = 1 - (t - SpireBloomEntity.SHATTER) / 7F;
            orb(pose, soft, new Vec3(0, 3, 0), 8 * f + 2, 0xFFFFFF, f * 0.9F);
        }

        for (int j = 0; j < SpireBloomEntity.SLABS; j++) {
            slab(pose, buffers, soft, cam, e, l, seed, j, t, endFade);
        }

        if (t >= SpireBloomEntity.SLAM) slam(pose, buffers, soft, e, t);
    }

    // ------------------------------------------------------------------ spires

    /** A spire of pure light, a white-hot core in a sheath of rolling colour, with a ragged flickering point. */
    private static void energySpire(PoseStack pose, MultiBufferSource buffers, Vec3 cam, Vec3 ground, Vec3 axisDir, double height,
                                    int k, int i, float t, float alpha) {
        if (alpha <= 0.01F) return;
        VertexConsumer under = TertiaryFx.veilBody(buffers);
        VertexConsumer veil = TertiaryFx.veil(buffers);
        VertexConsumer soft = TertiaryFx.soft(buffers);
        float h0 = k * 0.19F + i * 0.031F + t * 0.008F;
        double flick = 0.88 + 0.08 * Math.sin(t * 0.21 + i * 2.3 + k) + 0.04 * Math.sin(t * 0.83 + i * 4.1);
        double len = height * flick;
        double w0 = 0.8 - 0.07 * k;
        int segs = 7;
        Vec3[] pts = new Vec3[segs + 1];
        double[] ws = new double[segs + 1], wc = new double[segs + 1];
        int[] cs = new int[segs + 1], cd = new int[segs + 1], cw = new int[segs + 1];
        float[] as = new float[segs + 1], ad = new float[segs + 1], ac = new float[segs + 1];
        for (int q = 0; q <= segs; q++) {
            double u = q / (double) segs;
            double sway = Math.sin(t * 0.17 - u * 3 + i) * 0.06 * u;
            pts[q] = ground.add(axisDir.scale(len * u)).add(sway, 0, sway * 0.7);
            ws[q] = w0 * Math.pow(1 - u, 0.25) * (1 + 0.12 * Math.sin(t * 0.4 - u * 6 + i)) + 0.05;
            wc[q] = w0 * 0.5 * Math.pow(1 - u, 0.4);
            float roll = h0 + (float) u * 0.22F + 0.05F * Mth.sin(t * 0.15F - (float) u * 4F);
            cs[q] = TertiaryFx.mix(0xFFFFFF, TertiaryFx.hue(roll, 0.8F, 1F), (float) Math.min(1, 0.65 + u));
            cd[q] = TertiaryFx.hue(roll, 0.9F, 0.95F);
            cw[q] = 0xFFFFFF;
            float fade = (float) (u < 0.75 ? 1 : 1 - (u - 0.75) / 0.25);
            as[q] = 0.7F * fade * alpha;
            ad[q] = 0.6F * fade * alpha;
            ac[q] = 0.45F * fade * alpha;
        }
        ribbon(pose, under, cam, pts, ws, cd, ad);
        ribbon(pose, veil, cam, pts, ws, cs, as);
        ribbon(pose, veil, cam, pts, wc, cw, ac);
        int hc = TertiaryFx.hue(h0 + 0.15F, 0.7F, 1F);
        orb(pose, soft, ground.add(0, 0.25, 0), w0 * 2.2, hc, 0.6F * alpha);
        orb(pose, soft, pts[segs - 1], w0 * 1.1, TertiaryFx.hue(h0 + 0.2F, 0.6F, 1F), 0.45F * alpha);
        TertiaryFx.groundGlow(pose, buffers, ground.add(0, 0.04, 0), w0 * 3.4, hc, 0.6F * alpha);
        // motes climbing off it
        for (int m = 0; m < 3; m++) {
            double ph = frac(t * 0.028 + m * 0.33 + i * 0.17 + k * 0.29);
            double wob = Math.sin(t * 0.2 + m * 2.1 + i);
            Vec3 at = ground.add(axisDir.scale(len * (0.25 + 0.95 * ph))).add(wob * 0.35, 0, Math.cos(t * 0.17 + m + i) * 0.35);
            float a = (float) ((1 - ph) * Math.min(1, ph * 6)) * alpha;
            orb(pose, soft, at, 0.22, TertiaryFx.hue(h0 + m * 0.2F, 0.6F, 1F), 0.8F * a);
            orb(pose, soft, at, 0.08, 0xFFFFFF, a);
        }
    }

    /** After the turn each spire flares upward and thins away while its light scatters as motes. */
    private static void energyBurst(PoseStack pose, MultiBufferSource buffers, VertexConsumer soft, Vec3 cam, Vec3 ground, Vec3 axisDir,
                                    double height, Vec3 out, int k, int i, float t, float s, int salt) {
        if (s < 6) energySpire(pose, buffers, cam, ground, axisDir, height * (1 - s / 6.0) + 0.3, k, i, t, 1 - s / 8F);
        float flare = Mth.clamp(s / 9F, 0, 1);
        if (flare < 1) {
            int hc = TertiaryFx.hue(k * 0.19F + i * 0.031F + t * 0.008F, 0.75F, 1F);
            orb(pose, soft, ground.add(0, 0.5 + flare * 0.8, 0), 0.8 + flare * 1.6, hc, (1 - flare) * 0.8F);
            orb(pose, soft, ground.add(0, 0.5 + flare * 0.8, 0), 0.4 + flare * 0.5, 0xFFFFFF, (1 - flare) * 0.9F);
        }
        float life = s / 18F;
        if (life >= 1) return;
        float a = 1 - life * life;
        for (int p = 0; p < 5; p++) {
            double f = (p + 0.5) / 5.0;
            double around = salt * 0.77 + p * 1.3;
            Vec3 side = new Vec3(Math.cos(around), 0, Math.sin(around));
            double spread = 0.12 + noise(salt + p) * 0.12;
            Vec3 vel = out.scale(spread).add(side.scale(spread * 0.8)).add(0, 0.12 + f * 0.1, 0);
            Vec3 at = ground.add(axisDir.scale(height * f)).add(vel.scale(s)).add(0, -0.012 * s * s, 0);
            int c = TertiaryFx.hue(k * 0.19F + p * 0.12F + t * 0.01F, 0.65F, 1F);
            orb(pose, soft, at, 0.4 * (1 - life * 0.5), c, 0.8F * a);
            orb(pose, soft, at, 0.13, 0xFFFFFF, a);
        }
    }

    // ------------------------------------------------------------------ ground

    /** A torn-up chunk of the ground: the surface block on top, the earth beneath it hanging in rough, narrowing lumps. */
    private static void chunk(PoseStack pose, MultiBufferSource buffers, BlockState top, BlockState under, int packed) {
        block(pose, buffers, top, packed, new Vec3(0, 0, 0), 1.35F, 0.36F, 1.35F, 0, 0, 0);
        block(pose, buffers, under, packed, new Vec3(0.06, -0.34, 0.04), 1.12F, 0.42F, 1.02F, 9, 6, 0);
        block(pose, buffers, under, packed, new Vec3(-0.1, -0.66, 0.08), 0.8F, 0.4F, 0.72F, -17, -8, 5);
        block(pose, buffers, under, packed, new Vec3(0.05, -0.95, -0.05), 0.42F, 0.34F, 0.45F, 30, 10, -6);
    }

    private static void block(PoseStack pose, MultiBufferSource buffers, BlockState state, int packed, Vec3 at,
                              float sx, float sy, float sz, float yaw, float tilt, float roll) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(tilt));
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.scale(sx, sy, sz);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, packed, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static void slab(PoseStack pose, MultiBufferSource buffers, VertexConsumer soft, Vec3 cam, SpireBloomEntity e, Layout l, int seed, int j, float t, float endFade) {
        double[] s = SpireBloomEntity.slab(seed, j);
        float tear = SpireBloomEntity.SHATTER + (j % 6);
        if (t < tear) return;
        float hangEnd = SpireBloomEntity.PEAK + 2;
        double x, y, z;
        float roll, pitch;
        double groundFrom = l.slabY[j], groundTo = l.landY[j];
        if (t < SpireBloomEntity.PEAK) {
            float up = PrismaticFxHelper.easeOutCubic((t - tear) / (SpireBloomEntity.PEAK - tear));
            x = Mth.lerp(up * 0.35, s[0], s[2]);
            z = Mth.lerp(up * 0.35, s[1], s[3]);
            y = groundFrom + s[4] * up;
            roll = (float) (s[5] * up * 40);
            pitch = (float) (s[5] * up * 25);
        } else if (t < hangEnd) {
            float h = (t - SpireBloomEntity.PEAK) / (hangEnd - SpireBloomEntity.PEAK);
            x = Mth.lerp(0.35 + h * 0.05, s[0], s[2]);
            z = Mth.lerp(0.35 + h * 0.05, s[1], s[3]);
            y = groundFrom + s[4] + 0.15 * Mth.sin(h * Mth.PI);
            roll = (float) (s[5] * 40);
            pitch = (float) (s[5] * 25);
        } else if (t < SpireBloomEntity.SLAM) {
            float d = (t - hangEnd) / (SpireBloomEntity.SLAM - hangEnd);
            float fall = d * d;
            x = Mth.lerp(0.4 + 0.6 * d, s[0], s[2]);
            z = Mth.lerp(0.4 + 0.6 * d, s[1], s[3]);
            y = Mth.lerp(fall, groundFrom + s[4], groundTo + 0.25);
            roll = (float) (s[5] * 40 * (1 - fall));
            pitch = (float) (s[5] * 25 * (1 - fall));
        } else {
            float after = (t - SpireBloomEntity.SLAM) / (SpireBloomEntity.END - SpireBloomEntity.SLAM);
            x = s[2];
            z = s[3];
            y = groundTo + 0.25 - Mth.clamp(after * 1.3F, 0, 1) * 0.75;
            roll = 0;
            pitch = 0;
            if (after >= 0.95F) return;
        }
        Vec3 at = new Vec3(x, y, z);
        boolean airborne = t < SpireBloomEntity.SLAM;
        int color = TertiaryFx.hue(j * 0.13F + t * 0.01F, 0.75F, 1F);
        int packed = TertiaryFx.packedLight(e.level(), e.position().add(at).add(0, 0.6, 0));
        float glow = (airborne ? 1F : 0.5F) * endFade;

        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(j * 37F));
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        chunk(pose, buffers, l.slabTop[j], l.slabUnder[j], packed);
        pose.popPose();

        int salt = j * 53 + seed;
        // wrapped in light, with energy pouring off its underside
        orb(pose, soft, at.add(0, -0.3, 0), 1.6, color, 0.55F * glow);
        orb(pose, soft, at.add(0, -0.3, 0), 0.7, 0xFFFFFF, 0.5F * glow);
        if (airborne) {
            for (int m = 0; m < 3; m++) {
                Vec3 from = at.add((m - 1) * 0.4, -0.9, (noise(salt + m) - 0.5) * 0.6);
                double len = 1.0 + 0.6 * Math.sin(t * 0.4 + m * 2 + j);
                int c = TertiaryFx.hue(j * 0.13F + m * 0.1F + t * 0.01F, 0.75F, 1F);
                Vec3[] drip = {from, from.add(0, -len * 0.3, 0), from.add(0, -len * 0.6, 0)};
                ribbon(pose, TertiaryFx.veil(buffers), cam, drip, new double[]{0.28, 0.2, 0.08}, new int[]{TertiaryFx.mix(c, 0xFFFFFF, 0.4F), c, c},
                        new float[]{0.55F * glow, 0.35F * glow, 0});
            }
        }

        if (airborne) {
            float since = t - tear;
            Vec3 from = new Vec3(s[0], groundFrom + 0.05, s[1]);
            float scar = Mth.clamp(1 - since / 18F, 0, 1);
            TertiaryFx.groundGlow(pose, buffers, from, 1.2, color, scar * 0.8F);
            if (since < 4) orb(pose, soft, from.add(0, 0.5, 0), 1.6, 0xFFFFFF, 1 - since / 4F);
            // a few motes of dust and light shed as it climbs or falls
            boolean falling = t >= hangEnd;
            for (int m = 0; m < 3; m++) {
                double ph = frac(t * 0.08 + m * 0.33 + j * 0.1);
                Vec3 p = at.add((noise(salt + m) - 0.5) * 1.2, (falling ? 1 : -1) * (0.6 + 1.6 * ph), (noise(salt + 5 + m) - 0.5) * 1.2);
                orb(pose, soft, p, 0.22, color, (float) (1 - ph) * 0.6F);
            }
        } else if (t < SpireBloomEntity.SLAM + 5) {
            float f = 1 - (t - SpireBloomEntity.SLAM) / 5F;
            orb(pose, soft, at.add(0, 0.3, 0), 2.0 * f, 0xFFFFFF, f * 0.8F);
        }
    }

    /** The landing: a soft flash and a rolling band of colour. */
    private void slam(PoseStack pose, MultiBufferSource buffers, VertexConsumer soft, SpireBloomEntity e, float t) {
        float s = t - SpireBloomEntity.SLAM;
        if (shook != e.getId()) {
            shook = e.getId();
            double dist = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(e.position());
            PrismaticCameraShake.trigger((float) Mth.clampedLerp(1.1, 0.25, dist / 40.0), 14);
        }
        float flash = Mth.clamp(1 - s / 7F, 0, 1);
        if (flash > 0) {
            orb(pose, soft, new Vec3(0, 1.5, 0), 11 * flash + 2, 0xFFFFFF, flash * 0.8F);
            TertiaryFx.groundGlow(pose, buffers, new Vec3(0, 0.12, 0), SpireBloomEntity.SLAM_RADIUS * 1.05, 0xFFF1D0, flash * 0.8F);
        }
        float w1 = Mth.clamp(s / 12F, 0, 1);
        if (w1 < 1) {
            double r = SpireBloomEntity.SLAM_RADIUS * PrismaticFxHelper.easeOutCubic(w1);
            band(pose, buffers, r, 1.8 * (1 - w1 * 0.4), t, (1 - w1) * 0.95F);
        }
        float w2 = Mth.clamp((s - 3) / 14F, 0, 1);
        if (w2 > 0 && w2 < 1) {
            band(pose, buffers, SpireBloomEntity.SLAM_RADIUS * 1.25 * PrismaticFxHelper.easeOutCubic(w2), 2.4, t, (1 - w2) * 0.45F);
        }
    }

    /** A wide soft band of light on the ground, brightest along its middle, coloured round its length. */
    private static void band(PoseStack pose, MultiBufferSource buffers, double radius, double width, float t, float alpha) {
        if (alpha <= 0.01F || radius < 0.2) return;
        VertexConsumer body = TertiaryFx.veilBody(buffers);
        VertexConsumer veil = TertiaryFx.veil(buffers);
        int steps = 72;
        double in = Math.max(0, radius - width / 2), out = radius + width / 2;
        for (int q = 0; q < steps; q++) {
            double a0 = q * Math.TAU / steps, a1 = (q + 1) * Math.TAU / steps;
            Vec3 i0 = new Vec3(-Math.sin(a0) * in, 0.14, Math.cos(a0) * in), o0 = new Vec3(-Math.sin(a0) * out, 0.14, Math.cos(a0) * out);
            Vec3 i1 = new Vec3(-Math.sin(a1) * in, 0.14, Math.cos(a1) * in), o1 = new Vec3(-Math.sin(a1) * out, 0.14, Math.cos(a1) * out);
            int c0 = bandColor((float) (q / (double) steps), t), c1 = bandColor((float) ((q + 1) / (double) steps), t);
            TertiaryFx.quad4(pose, body, i0, o0, o1, i1, c0, c0, c1, c1, alpha * 0.45F, alpha * 0.45F, alpha * 0.45F, alpha * 0.45F);
            int h0 = TertiaryFx.mix(c0, 0xFFFFFF, 0.35F), h1 = TertiaryFx.mix(c1, 0xFFFFFF, 0.35F);
            TertiaryFx.quad4(pose, veil, i0, o0, o1, i1, h0, h0, h1, h1, alpha, alpha, alpha, alpha);
        }
    }

    private static int bandColor(float f, float t) {
        return TertiaryFx.hue(f * 2 + t * 0.01F, 0.8F, 1F);
    }

    private static int tint(int k, int i, float t) {
        return TertiaryFx.hue(k * 0.19F + i * 0.031F + t * 0.008F, 0.6F, 1F);
    }

    // ------------------------------------------------------------------ shapes

    /** A soft ribbon through {@code pts} that always turns its face to the camera. */
    private static void ribbon(PoseStack pose, VertexConsumer vc, Vec3 cam, Vec3[] pts, double[] w, int[] col, float[] al) {
        int n = pts.length;
        Vec3[] across = new Vec3[n];
        for (int i = 0; i < n; i++) {
            Vec3 tan = pts[Math.min(i + 1, n - 1)].subtract(pts[Math.max(i - 1, 0)]);
            if (tan.lengthSqr() < 1.0E-10) tan = new Vec3(0, 1, 0);
            Vec3 a = tan.cross(cam.subtract(pts[i]));
            if (a.lengthSqr() < 1.0E-8) a = tan.cross(new Vec3(1, 0, 0));
            across[i] = a.normalize();
        }
        for (int i = 0; i < n - 1; i++) {
            Vec3 a0 = across[i].scale(w[i]), a1 = across[i + 1].scale(w[i + 1]);
            TertiaryFx.quad4(pose, vc, pts[i].subtract(a0), pts[i].add(a0), pts[i + 1].add(a1), pts[i + 1].subtract(a1),
                    col[i], col[i], col[i + 1], col[i + 1], al[i], al[i], al[i + 1], al[i + 1]);
        }
    }

    /** A soft round glow facing the camera. */
    private static void orb(PoseStack pose, VertexConsumer soft, Vec3 at, double r, int color, float alpha) {
        if (alpha <= 0.01F || r <= 0.001) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(TertiaryFx.camera());
        quad(pose, soft, new Vec3(-r, -r, 0), new Vec3(r, -r, 0), new Vec3(r, r, 0), new Vec3(-r, r, 0), color, Math.min(alpha, 1F));
        pose.popPose();
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    /** Repeatable 0..1 value for an integer. */
    private static double noise(int n) {
        n = (n << 13) ^ n;
        int m = (n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff;
        return m / (double) 0x7fffffff;
    }

    @Override
    public ResourceLocation getTextureLocation(SpireBloomEntity entity) {
        return TertiaryFx.WHITE;
    }
}
