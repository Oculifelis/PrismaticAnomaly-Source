package com.oculifelis.prismaticanomaly.client.renderer;

import com.fundamentum.slots.Slots;
import com.fundamentum.wings.WingsAnim;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig.WingStyle;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.quad;

/**
 * Prism Wings: worn Fundamentum wings drawn as light instead of a skin. Fundamentum flies and poses them (the elytra
 * wing angles from {@link WingsAnim}); this layer hangs one of three looks on that pose, picked by the client config
 * {@code prismWingsStyle}. Fundamentum draws nothing itself because the wings data names no texture.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class PrismWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** Vanilla elytra resting and spread angles (left wing), used when Fundamentum is not animating the wearer. */
    private static final float REST_X = Mth.PI / 12, REST_Z = -Mth.PI / 12, SPREAD_Z = -Mth.PI / 2;
    /** Model units are pixels; geometry below is written in pixels and turned into blocks here. */
    private static final double PX = 1.0 / 16.0;

    public PrismWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        if (player.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(player)) return;
        ItemStack worn = Slots.shown(player, Slots.WINGS);
        if (worn.isEmpty() || !ModItems.PRISM_WINGS.isBound() || !worn.is(ModItems.PRISM_WINGS.get())) return;

        WingsAnim.Pose pose = WingsAnim.pose(player, partialTick);
        float xRot = pose == null ? REST_X : pose.xRot();
        float yRot = pose == null ? 0 : pose.yRot();
        float zRot = pose == null ? REST_Z : pose.zRot();
        float open = Mth.clamp((REST_Z - zRot) / (REST_Z - SPREAD_Z), 0, 1);
        float t = ageInTicks;
        WingStyle style = PrismaticClientConfig.PRISM_WINGS_STYLE.get();

        ps.pushPose();
        ps.translate(0, player.isCrouching() ? 3 * PX : 0, 0.125);
        for (int side = 1; side >= -1; side -= 2) {
            ps.pushPose();
            ps.translate(side * 5 * PX, 0, 0);
            // the right wing is the left one mirrored, exactly as the elytra model mirrors it
            if (side < 0) ps.scale(-1, 1, 1);
            ps.mulPose(new Quaternionf().rotationZYX(zRot, yRot, xRot));
            float seed = side > 0 ? 0 : 1.7F;
            switch (style) {
                case RIBBONS -> ribbons(ps, buffers, open, t, seed);
                case LATTICE -> lattice(ps, buffers, open, t, seed);
                default -> shards(ps, buffers, open, t, seed);
            }
            ps.popPose();
        }
        ps.popPose();
    }

    /** A point in the wing's own frame, given in pixels: +y runs from the shoulder to the wing tip, -x to the trailing edge, +z backward. */
    private static Vec3 p(double x, double y, double z) {
        return new Vec3(x * PX, y * PX, z * PX);
    }

    /** In-plane direction at angle {@code a} from the leading edge (+y) toward the trailing edge (-x). */
    private static Vec3 dir(double a) {
        return new Vec3(-Math.sin(a), Math.cos(a), 0);
    }

    private static int hue(float h, float sat) {
        return TertiaryFx.hue(h, sat, 1.0F);
    }

    /** A soft star of light that reads from any side: three crossed soft discs. */
    private static void orb(PoseStack ps, VertexConsumer soft, Vec3 c, double r, int color, float alpha) {
        if (alpha <= 0.01F) return;
        quad(ps, soft, c.add(-r, -r, 0), c.add(r, -r, 0), c.add(r, r, 0), c.add(-r, r, 0), color, alpha);
        quad(ps, soft, c.add(0, -r, -r), c.add(0, -r, r), c.add(0, r, r), c.add(0, r, -r), color, alpha);
        quad(ps, soft, c.add(-r, 0, -r), c.add(r, 0, -r), c.add(r, 0, r), c.add(-r, 0, r), color, alpha);
    }

    // ------------------------------------------------------------------ SHARDS

    /**
     * Crystal feathers: seven faceted shards fan out from the arm like primaries, closing into a narrow sheaf when folded
     * and opening to a wide fan in flight. Faint light webs fill the gaps, the tips twinkle and the colours drift.
     */
    private static void shards(PoseStack ps, MultiBufferSource buffers, float open, float t, float seed) {
        int n = 7;
        double length = Mth.lerp(open, 21, 31);
        double fan = Mth.lerp(open, 0.32, 1.30);
        double wrist = length * 0.36;
        float baseHue = t * 0.0035F + seed * 0.05F;
        float body = 0.78F + 0.22F * open;
        Vec3[] roots = new Vec3[n];
        Vec3[] tips = new Vec3[n];
        for (int i = 0; i < n; i++) {
            double f = i / (double) (n - 1);
            double ripple = Math.sin(t * 0.11 + i * 0.7 + seed) * 0.035 * (0.5 + open);
            double a = f * fan + ripple;
            roots[i] = p(0.4 * f, wrist * (1 - f), 0.2);
            double len = length - wrist * (1 - f) - length * 0.30 * f;
            tips[i] = roots[i].add(dir(a).scale(len * PX)).add(0, 0, (1.0 + 2.5 * f) * PX * (0.4 + open));
        }
        VertexConsumer light = TertiaryFx.light(buffers);
        // light webs between neighbouring feathers give the wing its silhouette
        for (int i = 0; i < n - 1; i++) {
            float f = i / (float) (n - 1);
            int c = hue(baseHue + f * 0.7F + 0.05F, 0.55F);
            quad(ps, light, roots[i], tips[i], tips[i + 1], roots[i + 1], c, 0.10F * body);
            quad(ps, light, roots[i], tips[i].lerp(roots[i], 0.45), tips[i + 1].lerp(roots[i + 1], 0.45), roots[i + 1], c, 0.10F * body);
        }
        for (int i = n - 1; i >= 0; i--) {
            float f = i / (float) (n - 1);
            int c = hue(baseHue + f * 0.7F, 0.62F);
            float shimmer = 0.85F + 0.15F * Mth.sin(t * 0.21F + i * 1.3F + seed);
            Vec3 axis = tips[i].subtract(roots[i]);
            double radius = (1.45 - 0.45 * f) * PX;
            TertiaryFx.crystal(ps, buffers, roots[i], axis, radius, 4, 0.34,
                    (float) (Math.PI / 4 + Math.sin(t * 0.05 + i) * 0.25), c, body * shimmer);
        }
        light = TertiaryFx.light(buffers);
        Vec3 shoulder = p(0, 0, 0.2), wristAt = roots[0];
        beam(ps, light, shoulder, wristAt, 0.045, hue(baseHue, 0.5F), 0.40F * body);
        beam(ps, light, shoulder, wristAt, 0.018, 0xFFFFFF, 0.85F * body);
        VertexConsumer soft = TertiaryFx.soft(buffers);
        orb(ps, soft, shoulder, 0.16, hue(baseHue + 0.5F, 0.5F), 0.65F * body);
        orb(ps, soft, wristAt, 0.13, 0xFFFFFF, 0.55F * body);
        for (int i = 0; i < n; i++) {
            float tw = Mth.sin(t * 0.33F + i * 2.1F + seed * 3);
            if (tw > 0.2F) orb(ps, soft, tips[i], 0.05 + 0.07 * tw, hue(baseHue + i * 0.1F, 0.35F), tw * 0.9F * body);
        }
    }

    // ----------------------------------------------------------------- RIBBONS

    /**
     * Streaming light: a white-hot spar with six ribbons of colour pouring off it. Folded, the ribbons hang along the
     * spar and sway; spread, they stream out behind the wing in long travelling waves.
     */
    private static void ribbons(PoseStack ps, MultiBufferSource buffers, float open, float t, float seed) {
        double length = Mth.lerp(open, 20, 30);
        float baseHue = t * 0.004F + seed * 0.05F;
        float body = 0.80F + 0.20F * open;
        int sparSteps = 8;
        Vec3[] spar = new Vec3[sparSteps + 1];
        for (int j = 0; j <= sparSteps; j++) {
            double s = j / (double) sparSteps;
            spar[j] = p(-1.8 * s * s + 0.6 * Math.sin(s * Math.PI), length * s, 0.3 + 0.8 * s * s);
        }
        VertexConsumer light = TertiaryFx.light(buffers);
        int ribbons = 6, segments = 12;
        for (int k = 0; k < ribbons; k++) {
            double s = 0.10 + 0.86 * k / (ribbons - 1);
            Vec3 root = sample(spar, s);
            double a = Mth.lerp(open, 0.18, 1.62 - 0.55 * s);
            Vec3 along = dir(a);
            Vec3 across = new Vec3(along.y, -along.x, 0); // in-plane normal, used for width and the wave
            double len = Mth.lerp(open, 8, 15) * (0.8 + 0.45 * Math.sin(k * 1.9 + 0.4) * Math.sin(k * 1.9 + 0.4)) * (1.1 - 0.25 * s);
            Vec3[] mid = new Vec3[segments + 1];
            for (int j = 0; j <= segments; j++) {
                double u = j / (double) segments;
                double wave = Math.sin(t * 0.24 - u * 5.0 + k * 1.3 + seed) * (1.0 + 1.4 * open) * u;
                double flutter = Math.cos(t * 0.18 - u * 4.0 + k * 0.9 + seed) * 1.3 * u;
                mid[j] = root.add(along.scale(len * u * PX)).add(across.scale(wave * PX))
                        .add(0, 0, (3.2 * u * u * (0.3 + open) + flutter) * PX);
            }
            for (int j = 0; j < segments; j++) {
                double u0 = j / (double) segments, u1 = (j + 1) / (double) segments;
                double w0 = (1.5 - 1.05 * u0) * PX, w1 = (1.5 - 1.05 * u1) * PX;
                float a0 = (float) Math.pow(1 - u0, 1.2), a1 = (float) Math.pow(1 - u1, 1.2);
                int c = hue(baseHue + (float) s * 0.65F + (float) u0 * 0.30F, 0.70F);
                Vec3 side = across;
                quad(ps, light, mid[j].add(side.scale(w0)), mid[j + 1].add(side.scale(w1)),
                        mid[j + 1].subtract(side.scale(w1)), mid[j].subtract(side.scale(w0)), c, 0.62F * body * (a0 + a1) * 0.5F);
                if (u0 < 0.7) beam(ps, light, mid[j], mid[j + 1], 0.010, 0xFFFFFF, 0.55F * body * a0 * a0);
            }
        }
        for (int j = 0; j < sparSteps; j++) {
            double s = j / (double) sparSteps;
            beam(ps, light, spar[j], spar[j + 1], 0.05 * (1 - 0.5 * s), hue(baseHue + (float) s * 0.4F, 0.55F), 0.38F * body);
            beam(ps, light, spar[j], spar[j + 1], 0.020 * (1 - 0.4 * s), 0xFFFFFF, 0.9F * body);
        }
        VertexConsumer soft = TertiaryFx.soft(buffers);
        orb(ps, soft, spar[0], 0.17, hue(baseHue + 0.5F, 0.5F), 0.6F * body);
        orb(ps, soft, spar[sparSteps], 0.10 + 0.03 * Mth.sin(t * 0.3F + seed), 0xFFFFFF, 0.8F * body);
        for (int k = 0; k < ribbons; k++) {
            double s = 0.10 + 0.86 * k / (ribbons - 1);
            orb(ps, soft, sample(spar, s), 0.07, hue(baseHue + (float) s * 0.65F, 0.4F), 0.6F * body);
        }
    }

    private static Vec3 sample(Vec3[] line, double s) {
        double at = Mth.clamp(s, 0, 1) * (line.length - 1);
        int i = Math.min((int) at, line.length - 2);
        return line[i].lerp(line[i + 1], at - i);
    }

    // ----------------------------------------------------------------- LATTICE

    private static final Vec3 PLANE = new Vec3(0, 0, 1);

    /**
     * Pure prismatic energy on a lattice of light: a white-hot arm and six streaming rays fan from the wrist, and the
     * spaces between them are filled with soft veils of colour that flicker at their ragged trailing edge. Spectral colour
     * rolls through the wing, sparks of light run out along the rays, arcs jump between the tips, motes shed from them,
     * and in flight long streamers trail behind. A translucent body under the light keeps the shape readable by day.
     */
    private static void lattice(PoseStack ps, MultiBufferSource buffers, float open, float t, float seed) {
        double breath = 1 + 0.025 * Math.sin(t * 0.08 + seed);
        double length = Mth.lerp(open, 25, 42) * breath;
        float hue0 = t * 0.006F + seed * 0.11F;
        float body = 0.85F + 0.15F * open;
        Vec3 shoulder = p(0, 0, 0.4);
        Vec3 wrist = p(1.4, length * 0.36, 0.9 + 0.8 * open);
        int rays = 6;
        Vec3[] tips = new Vec3[rays];
        double[] ang = new double[rays];
        double[] len = new double[rays];
        for (int j = 0; j < rays; j++) {
            ang[j] = Mth.lerp(open, 0.07, 0.16) + j * Mth.lerp(open, 0.085, 0.33)
                    + Math.sin(t * 0.07 + j * 0.8 + seed) * 0.035 * (0.4 + open);
            len[j] = length * 0.68 * (1 - 0.085 * j);
            tips[j] = wrist.add(dir(ang[j]).scale(len[j] * PX))
                    .add(0, 0, ((0.6 + j * 0.7) * (0.3 + open) + 0.4 * Math.sin(t * 0.1 + j)) * PX);
        }
        Vec3 hip = p(-Mth.lerp(open, 2.5, 8.0), Mth.lerp(open, 3.0, 1.0), 1.0);

        VertexConsumer under = TertiaryFx.veilBody(buffers);
        VertexConsumer veil = TertiaryFx.veil(buffers);

        // Veils between the rays: strands fanning from the wrist, overlapping into one glowing membrane.
        int strands = 4;
        for (int j = 0; j < rays - 1; j++) {
            for (int m = 0; m < strands; m++) {
                double f = m / (double) strands;
                double a = Mth.lerp(f, ang[j], ang[j + 1]);
                double l = Mth.lerp(f, len[j], len[j + 1]) * ragged(t, j * strands + m, seed);
                double gap = (ang[j + 1] - ang[j]) / strands * l;
                Vec3 end = wrist.add(dir(a).scale(l * PX)).add(0, 0, Mth.lerp(f, tips[j].z, tips[j + 1].z) - wrist.z);
                float h = hue0 + (float) ((j + f) / rays) * 0.8F;
                membrane(ps, under, veil, wrist, end, Math.max(gap, 1.6) * 0.95, h, t, body);
            }
        }
        // The inner veil, strung from the arm back to the body.
        for (int k = 0; k <= 4; k++) {
            double f = k / 4.0;
            Vec3 from = shoulder.lerp(wrist, f);
            Vec3 to = hip.lerp(tips[rays - 1], f);
            to = from.add(to.subtract(from).scale(ragged(t, 40 + k, seed)));
            float h = hue0 + 0.8F + (float) f * 0.12F;
            membrane(ps, under, veil, from, to, Mth.lerp(f, 2.4, 3.2), h, t, body * 0.9F);
        }

        // Rays: white-hot cores in a coloured sheath, crossed so they read edge-on too.
        stream(ps, under, veil, shoulder, wrist, 2.6, 2.2, 0.75, hue0 + 0.5F, body * 1.1F);
        for (int j = 0; j < rays; j++) {
            stream(ps, under, veil, wrist, tips[j], 1.9, 0.6, 0.5, hue0 + j * 0.13F, body);
        }
        stream(ps, under, veil, shoulder, hip, 1.4, 0.6, 0.35, hue0 + 0.85F, body * 0.7F);

        VertexConsumer soft = TertiaryFx.soft(buffers);
        // Sparks of light running out along each ray.
        for (int j = 0; j < rays; j++) {
            for (int q = 0; q < 2; q++) {
                double s = frac(t * 0.045 + j * 0.21 + q * 0.5 + seed * 0.3);
                float a = (float) Math.sin(Math.PI * s);
                Vec3 at = wrist.lerp(tips[j], s);
                orb(ps, soft, at, (1.6 - 0.6 * s) * PX, hue(hue0 + j * 0.13F + 0.3F, 0.5F), 0.7F * a * body);
                orb(ps, soft, at, 0.7 * PX, 0xFFFFFF, 0.9F * a * body);
            }
        }
        // Hot nodes.
        orb(ps, soft, shoulder, 4.5 * PX, hue(hue0 + 0.5F, 0.6F), 0.8F * body);
        orb(ps, soft, shoulder, 2.0 * PX, 0xFFFFFF, 1.0F * body);
        orb(ps, soft, wrist, 5.0 * PX, hue(hue0 + 0.2F, 0.6F), 0.85F * body);
        orb(ps, soft, wrist, 2.2 * PX, 0xFFFFFF, 1.0F * body);
        for (int j = 0; j < rays; j++) {
            float pulse = 0.65F + 0.35F * Mth.sin(t * 0.3F + j * 1.4F + seed);
            orb(ps, soft, tips[j], (2.2 + 1.2 * pulse) * PX, hue(hue0 + j * 0.13F, 0.55F), 0.8F * pulse * body);
            orb(ps, soft, tips[j], 0.9 * PX, 0xFFFFFF, body);
        }

        // Arcs that jump between neighbouring tips, a few at a time.
        VertexConsumer light = TertiaryFx.light(buffers);
        int beat = (int) (t / 3);
        for (int j = 0; j < rays - 1; j++) {
            double roll = noise(beat * 7 + j * 13 + (int) (seed * 10));
            if (roll < 0.55) continue;
            Vec3 from = tips[j], to = tips[j + 1];
            Vec3 prev = from;
            int segs = 5;
            for (int k = 1; k <= segs; k++) {
                Vec3 next = from.lerp(to, k / (double) segs);
                if (k < segs) {
                    next = next.add((noise(beat * 31 + j * 5 + k) - 0.5) * 3.0 * PX, (noise(beat * 17 + j * 3 + k * 7) - 0.5) * 3.0 * PX,
                            (noise(beat * 11 + k + j) - 0.5) * 2.0 * PX);
                }
                beam(ps, light, prev, next, 0.55 * PX, hue(hue0 + j * 0.13F + 0.5F, 0.6F), 0.55F * body);
                beam(ps, light, prev, next, 0.2 * PX, 0xFFFFFF, 0.95F * body);
                prev = next;
            }
        }

        // Motes shed from the tips, drifting back and away.
        for (int j = 0; j < rays; j++) {
            for (int k = 0; k < 4; k++) {
                double ph = frac(t * 0.022 + k * 0.25 + j * 0.13 + seed * 0.3);
                double wob = Math.sin(t * 0.2 + k * 2.1 + j);
                Vec3 at = tips[j].add(p(-4.0 * ph + 0.8 * wob, (2.5 * open - 3.5 * (1 - open)) * ph, 7.0 * ph * (0.4 + open)));
                float a = (float) ((1 - ph) * Math.min(1, ph * 6)) * body;
                double r = (1.5 - 0.9 * ph) * PX;
                orb(ps, soft, at, r * 2, hue(hue0 + j * 0.13F + k * 0.2F, 0.6F), 0.6F * a);
                orb(ps, soft, at, r * 0.6, 0xFFFFFF, 0.9F * a);
            }
        }

        // In flight, streamers of colour pour back off every tip.
        if (open > 0.3F) {
            float flow = (open - 0.3F) / 0.7F;
            for (int j = 0; j < rays; j++) {
                int segs = 8;
                Vec3[] pts = new Vec3[segs + 1];
                double[] w = new double[segs + 1];
                int[] c = new int[segs + 1];
                float[] al = new float[segs + 1];
                for (int k = 0; k <= segs; k++) {
                    double u = k / (double) segs;
                    double wave = Math.sin(t * 0.25 - u * 5 + j * 1.1 + seed) * 2.2 * u;
                    pts[k] = tips[j].add(p(-5.0 * u * flow + wave * 0.5, wave, 15.0 * u * flow));
                    w[k] = (1.3 - 1.1 * u) * PX;
                    c[k] = TertiaryFx.mix(0xFFFFFF, hue(hue0 + j * 0.13F + (float) u * 0.25F, 0.85F), (float) Math.min(1, u * 3));
                    al[k] = (float) (0.75 * (1 - u)) * body * flow;
                }
                ribbon(ps, veil, pts, w, c, al, true);
            }
        }
    }

    /** One strand of veil from {@code from} to {@code to}: white near the root, spectral toward a soft, fading end. */
    private static void membrane(PoseStack ps, VertexConsumer under, VertexConsumer veil, Vec3 from, Vec3 to, double halfWidthPx,
                                 float h, float t, float body) {
        int segs = 6;
        Vec3[] pts = new Vec3[segs + 1];
        double[] w = new double[segs + 1];
        int[] c = new int[segs + 1];
        int[] deep = new int[segs + 1];
        float[] al = new float[segs + 1];
        float[] ul = new float[segs + 1];
        for (int k = 0; k <= segs; k++) {
            double u = k / (double) segs;
            pts[k] = from.lerp(to, u);
            w[k] = (0.5 + halfWidthPx * Math.pow(u, 0.85)) * PX;
            float roll = h + (float) u * 0.18F + 0.06F * Mth.sin(t * 0.16F - (float) u * 4.5F);
            c[k] = TertiaryFx.mix(0xFFFFFF, hue(roll, 0.8F), (float) Math.min(1, 0.25 + u * 1.3));
            deep[k] = TertiaryFx.hue(roll, 0.85F, 0.95F);
            float fade = (float) (u < 0.7 ? 1 : 1 - (u - 0.7) / 0.3);
            al[k] = (0.42F + 0.18F * (float) (1 - u)) * fade * body;
            ul[k] = 0.30F * fade * (float) Math.min(1, 0.4 + u) * body;
        }
        ribbon(ps, under, pts, w, deep, ul, false);
        ribbon(ps, veil, pts, w, c, al, false);
    }

    /** A ray of energy: a coloured sheath around a white-hot core, both crossed planes. Widths are half widths in pixels. */
    private static void stream(PoseStack ps, VertexConsumer under, VertexConsumer veil, Vec3 from, Vec3 to, double sheath0,
                               double sheath1, double core, float h, float body) {
        int segs = 4;
        Vec3[] pts = new Vec3[segs + 1];
        double[] ws = new double[segs + 1], wc = new double[segs + 1];
        int[] cs = new int[segs + 1], cw = new int[segs + 1], cd = new int[segs + 1];
        float[] as = new float[segs + 1], ac = new float[segs + 1], ad = new float[segs + 1];
        for (int k = 0; k <= segs; k++) {
            double u = k / (double) segs;
            pts[k] = from.lerp(to, u);
            ws[k] = Mth.lerp(u, sheath0, sheath1) * PX;
            wc[k] = core * (1 - 0.4 * u) * PX;
            cs[k] = hue(h + (float) u * 0.2F, 0.75F);
            cd[k] = TertiaryFx.hue(h + (float) u * 0.2F, 0.9F, 0.9F);
            cw[k] = 0xFFFFFF;
            as[k] = 0.85F * body;
            ac[k] = 1.0F * body;
            ad[k] = 0.35F * body;
        }
        ribbon(ps, under, pts, ws, cd, ad, true);
        ribbon(ps, veil, pts, ws, cs, as, true);
        ribbon(ps, veil, pts, wc, cw, ac, true);
    }

    /**
     * A soft ribbon through {@code pts}: half width {@code w}, colour and alpha per point, laid flat in the wing plane, and
     * a second plane at right angles when {@code crossed}.
     */
    private static void ribbon(PoseStack ps, VertexConsumer vc, Vec3[] pts, double[] w, int[] col, float[] al, boolean crossed) {
        int n = pts.length;
        Vec3[] across = new Vec3[n];
        Vec3[] deep = new Vec3[n];
        for (int i = 0; i < n; i++) {
            Vec3 tan = pts[Math.min(i + 1, n - 1)].subtract(pts[Math.max(i - 1, 0)]);
            if (tan.lengthSqr() < 1.0E-10) tan = new Vec3(0, 1, 0);
            tan = tan.normalize();
            Vec3 a = tan.cross(PLANE);
            if (a.lengthSqr() < 1.0E-6) a = tan.cross(new Vec3(1, 0, 0));
            across[i] = a.normalize();
            deep[i] = tan.cross(across[i]).normalize();
        }
        for (int i = 0; i < n - 1; i++) {
            Vec3 a0 = across[i].scale(w[i]), a1 = across[i + 1].scale(w[i + 1]);
            TertiaryFx.quad4(ps, vc, pts[i].subtract(a0), pts[i].add(a0), pts[i + 1].add(a1), pts[i + 1].subtract(a1),
                    col[i], col[i], col[i + 1], col[i + 1], al[i], al[i], al[i + 1], al[i + 1]);
            if (crossed) {
                Vec3 d0 = deep[i].scale(w[i]), d1 = deep[i + 1].scale(w[i + 1]);
                TertiaryFx.quad4(ps, vc, pts[i].subtract(d0), pts[i].add(d0), pts[i + 1].add(d1), pts[i + 1].subtract(d1),
                        col[i], col[i], col[i + 1], col[i + 1], al[i], al[i], al[i + 1], al[i + 1]);
            }
        }
    }

    /** How far a veil strand reaches this moment: a slow swell and a quick flicker, giving the trailing edge a living ragged line. */
    private static double ragged(float t, int i, float seed) {
        double slow = Math.sin(t * 0.11 + i * 2.3 + seed * 5);
        double quick = Math.sin(t * 0.53 + i * 4.1 + seed);
        return 0.86 + 0.09 * slow + 0.05 * quick;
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

    // ------------------------------------------------------------------ wiring

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model model : event.getSkins()) {
            EntityRenderer<? extends Player> renderer = event.getSkin(model);
            if (renderer instanceof PlayerRenderer player) player.addLayer(new PrismWingsLayer(player));
        }
    }
}
