package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossDeathBurstEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper.clamp01;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper.easeOutCubic;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.halo;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.light;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.polar;

/**
 * The Choir's eclipse: a black sun that light and space fall into, its gold corona tearing open into rifts, tendrils of
 * light and a ring of opening eyes round it; then it cracks, collapses and lets go, and a gold rune wave rolls over the
 * ground. Everything is drawn from the death or burst age, so it looks the same on every client.
 */
public final class ChoirEclipseFx {
    static final int SUN_BLACK = 0x07020D;
    static final float SUN_RADIUS = 2.2F;
    private static final ResourceLocation WHITE = PrismaticAnomalyMod.id("textures/fx/white.png");
    private static final ResourceLocation MOTE_STAR = PrismaticAnomalyMod.id("textures/fx/mote_star.png");
    private static final int GOLD = PrismaticPalette.ASTRAL_GOLD;
    private static final int VIOLET = PrismaticPalette.NEON_VIOLET;
    private static final int MAGENTA = PrismaticPalette.FESTIVAL_MAGENTA;
    /** Counts at the All particle setting; Decreased and Minimal scale them down. */
    private static final int TENDRILS = 7, EYES = 8, CORONA = 56, WISPS = 22, RAYS = 30;
    /** Sky layers are drawn this far from the camera, scaled so they look the same, so terrain never slices them. */
    private static final float SKY_DISTANCE = 0.8F;

    private ChoirEclipseFx() {}

    /**
     * Moves everything drawn after this toward the camera and scales it down by the same amount, so it covers the same
     * part of the screen but sits in front of the ground instead of being cut off where it meets it.
     */
    static void nearCamera(PoseStack pose) {
        Matrix4f matrix = pose.last().pose();
        float distance = matrix.getTranslation(new Vector3f()).length();
        if (distance > SKY_DISTANCE) matrix.scaleLocal(SKY_DISTANCE / distance);
    }

    /** Radius of the dark disc over the eye while the halo tightens. */
    static float eyeDisc(float tighten) {
        return 0.10F + 0.32F * tighten * tighten;
    }

    /** Sun radius at a given age into the black-sun beat. */
    static float sunRadius(float sunAge, float age) {
        float grow = easeOutCubic(sunAge / 18F);
        return (eyeDisc(1) + (SUN_RADIUS - eyeDisc(1)) * grow) * (1 + 0.04F * (float) Math.sin(age * 0.33F));
    }

    /** A camera-facing black disc. The pose must already be at its centre. */
    static void darkDisc(PoseStack pose, MultiBufferSource buffers, float radius, float alpha) {
        pose.pushPose();
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        PrismaticLightGeometry.disc(pose, buffers.getBuffer(PrismaticRenderTypes.translucentGlow(WHITE)), radius,
                40, SUN_BLACK, alpha);
        pose.popPose();
    }

    /**
     * The black sun. Light falls in from every side while space ripples inward round it; a ragged gold corona burns at
     * its rim and tears open into long magenta rifts; tendrils of light writhe out of the tears; a ring of eyes opens one
     * by one round the corona and stares at the viewer. In the last five ticks the eyes slam shut, the tendrils are
     * dragged back in and gold cracks run across the disc. Pose at the sun's centre.
     */
    static void blackSun(PoseStack pose, MultiBufferSource buffers, int seed, float age, float sunAge, float sunLength) {
        float radius = sunRadius(sunAge, age);
        float crack = clamp01((sunAge - (sunLength - 5)) / 5F);
        float fadeIn = clamp01(sunAge / 8F);
        float tear = clamp01((sunAge - 12) / 18F);

        pose.pushPose();
        nearCamera(pose);
        var output = light(buffers);
        int count = BossDeathRenderFx.budget(PrismaticClientConfig.CHOIR_ECLIPSE_STREAKS.get());
        for (int i = 0; i < count; i++) {
            RandomSource random = RandomSource.create(seed * 7919L + i * 104729L);
            Vec3 dir = BossDeathRenderFx.direction(random);
            double start = 6 + random.nextDouble() * 8;
            double period = 16 + random.nextDouble() * 12;
            double u = Mth.frac(sunAge / period + random.nextDouble());
            double distance = radius + (start - radius) * (1 - u * u);
            double length = 0.22 + 1.5 * (1 - u);
            float alpha = fadeIn * (1 - crack) * (float) Math.min(1, u / 0.12) * 0.85F;
            if (alpha <= 0.01F) continue;
            int color = i % 3 == 0 ? GOLD : SPECTRUM[i % 7];
            Vec3 head = dir.scale(distance);
            beam(pose, output, head, dir.scale(distance + length), 0.028 + 0.022 * random.nextDouble(), color, alpha);
        }

        pose.pushPose();
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.translate(0, 0, -0.4);
        warp(pose, output, radius, sunAge, fadeIn * (1 - 0.6F * crack));
        PrismaticLightGeometry.glow(pose, buffers, radius * 2.4F, VIOLET, 0.30F * fadeIn * (1 - crack));
        PrismaticLightGeometry.glow(pose, buffers, radius * 1.75F, GOLD, 0.42F * fadeIn + 0.35F * crack);
        PrismaticLightGeometry.disc(pose, buffers.getBuffer(PrismaticRenderTypes.translucentGlow(WHITE)), radius,
                48, SUN_BLACK, 0.95F);
        output = light(buffers);
        corona(pose, output, seed, radius, age, tear, fadeIn);
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(90));
        halo(pose, output, radius * 0.985, Math.max(0.045, radius * 0.045), 0, 64, GOLD, 0.92F);
        halo(pose, output, radius * 1.03, radius * 0.06, 0, 64, 0xFFF3C4, 0.22F + 0.3F * crack);
        pose.popPose();

        float writhe = fadeIn * (1 - crack);
        int tendrils = BossDeathRenderFx.budget(TENDRILS);
        for (int i = 0; i < tendrils; i++) {
            float grow = clamp01((sunAge - 4 - i * 1.3F) / 14F);
            float reach = radius * (0.4F + 2.1F * easeOutCubic(grow)) * (1 - crack * crack);
            tendril(pose, buffers, seed * 31 + i, i * (float) Math.TAU / tendrils + 0.3F, radius * 0.9F, reach, age,
                    0.30F, writhe * grow);
        }
        int eyes = BossDeathRenderFx.budget(EYES);
        for (int i = 0; i < eyes; i++) {
            RandomSource random = RandomSource.create(seed * 4409L + i * 7727L);
            double angle = (i + 0.5) * Math.TAU / eyes + (random.nextDouble() - 0.5) * 0.3;
            double ring = radius * (1.6 + 0.4 * random.nextDouble());
            float open = easeOutCubic((sunAge - 4 - (i * 5 % eyes) * 2.2F) / 9F);
            open *= 1 - blink(age, i);
            open *= 1 - clamp01(crack * 3F);
            pose.pushPose();
            pose.translate(Math.cos(angle) * ring, Math.sin(angle) * ring, -0.1);
            eye(pose, buffers, 0.55F + 0.3F * random.nextFloat(), open, SPECTRUM[(i * 3) % 7],
                    fadeIn * clamp01((sunAge - 3 - (i * 5 % eyes) * 2.2F) / 3F), age + i * 13);
            pose.popPose();
        }
        output = light(buffers);
        if (crack > 0) cracks(pose, output, seed, radius, crack);
        pose.popPose();
        pose.popPose();
    }

    /** While the halo tightens, thin spectral wisps spiral into the darkening eye and space puckers round it. */
    static void gather(PoseStack pose, MultiBufferSource buffers, int seed, float age, float tighten) {
        if (tighten <= 0.02F) return;
        pose.pushPose();
        nearCamera(pose);
        var output = light(buffers);
        warp(pose, output, 0.25F + 0.4F * tighten, age, tighten * 0.8F);
        int wisps = BossDeathRenderFx.budget(WISPS);
        for (int i = 0; i < wisps; i++) {
            RandomSource random = RandomSource.create(seed * 1709L + i * 3571L);
            double period = 10 + random.nextDouble() * 8;
            double u = Mth.frac(age / period + random.nextDouble());
            double r = 0.3 + 2.6 * (1 - u) * (1 - u);
            double a = random.nextDouble() * Math.TAU + u * 2.6;
            double r2 = r + 0.35 + 0.4 * (1 - u);
            double a2 = a - 0.45;
            float alpha = tighten * (float) Math.min(1, u / 0.15) * (float) (1 - u * u) * 0.8F;
            if (alpha <= 0.01F) continue;
            beam(pose, output, new Vec3(Math.cos(a) * r, Math.sin(a) * r, 0), new Vec3(Math.cos(a2) * r2, Math.sin(a2) * r2, 0),
                    0.018 + 0.012 * random.nextDouble(), SPECTRUM[i % 7], alpha);
        }
        pose.popPose();
    }

    /** Space falling in: faint lens rings that shrink toward the rim, one after another. XY plane. */
    private static void warp(PoseStack pose, VertexConsumer output, float radius, float age, float alpha) {
        if (alpha <= 0.01F) return;
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(90));
        for (int k = 0; k < 4; k++) {
            float u = Mth.frac(age / 22F + k / 4F);
            double r = radius * (1.15 + 2.8 * (1 - u));
            float a = alpha * (float) Math.sin(Math.PI * u) * 0.22F;
            halo(pose, output, r, radius * (0.05 + 0.10 * (1 - u)), 0, 64, k % 2 == 0 ? VIOLET : MAGENTA, a);
            halo(pose, output, r + radius * 0.02, radius * 0.015, 0, 64, 0xF4E9FF, a * 0.8F);
        }
        pose.popPose();
    }

    /**
     * A ragged gold corona of flickering tongues at the rim. Where it tears, the tongues give way to long jagged
     * magenta rifts with white-hot cores. XY plane.
     */
    private static void corona(PoseStack pose, VertexConsumer output, int seed, float radius, float age, float tear, float alpha) {
        int tongues = BossDeathRenderFx.budget(CORONA);
        RandomSource tears = RandomSource.create(seed * 9173L);
        double[] rifts = {tears.nextDouble() * Math.TAU, tears.nextDouble() * Math.TAU, tears.nextDouble() * Math.TAU};
        double spin = age * 0.012;
        for (int i = 0; i < tongues; i++) {
            double a = i * Math.TAU / tongues + spin;
            double gap = 1;
            for (double rift : rifts) gap = Math.min(gap, Math.abs(Mth.wrapDegrees((a - rift) * Mth.RAD_TO_DEG)) / 22.0);
            float keep = (float) Mth.clamp(1 - tear * (1 - gap), 0, 1);
            float flicker = 0.55F + 0.45F * (float) Math.sin(age * 0.9F + i * 2.17F);
            double len = radius * (0.10 + 0.22 * flicker + 0.08 * Math.sin(i * 1.3));
            Vec3 dir = new Vec3(Math.cos(a), Math.sin(a), 0);
            Vec3 base = dir.scale(radius * 0.98);
            beam(pose, output, base, dir.scale(radius + len * 0.55), 0.045, GOLD, 0.75F * alpha * keep);
            beam(pose, output, base, dir.scale(radius + len), 0.016, 0xFFF3C4, 0.65F * alpha * keep);
        }
        if (tear <= 0.01F) return;
        for (int k = 0; k < rifts.length; k++) {
            RandomSource random = RandomSource.create(seed * 613L + k * 29L);
            double reach = radius * (0.3 + 2.0 * easeOutCubic(tear));
            Vec3 point = new Vec3(Math.cos(rifts[k]), Math.sin(rifts[k]), 0).scale(radius * 0.9);
            int steps = 7;
            for (int s = 1; s <= steps; s++) {
                double f = s / (double) steps;
                double jag = (random.nextDouble() - 0.5) * 0.5 + 0.12 * Math.sin(age * 0.6 + s * 1.9 + k);
                double a = rifts[k] + jag * (0.25 + f);
                double r = radius * 0.9 + reach * f;
                Vec3 next = new Vec3(Math.cos(a) * r, Math.sin(a) * r, 0);
                float w = (float) (1 - f * 0.8);
                beam(pose, output, point, next, 0.11 * w, MAGENTA, 0.55F * alpha * tear);
                beam(pose, output, point, next, 0.05 * w, VIOLET, 0.6F * alpha * tear);
                beam(pose, output, point, next, 0.016 * w, 0xFFF6FF, 0.95F * alpha * tear);
                point = next;
            }
        }
    }

    /**
     * A thick tendril of light writhing out from the rim: a soft glowing ribbon that tapers to a point, violet at the root
     * and spectrum at the tip, with a white-hot core and pulses of light running out along it. XY plane.
     */
    static void tendril(PoseStack pose, MultiBufferSource buffers, int seed, float angle, float from, float reach, float age,
                        float width, float alpha) {
        if (alpha <= 0.01F || reach <= 0.02F || width <= 0.005F) return;
        RandomSource random = RandomSource.create(seed * 2654435761L);
        float curl = (random.nextFloat() - 0.5F) * 2.6F;
        float phase = random.nextFloat() * 6.28F;
        int tip = SPECTRUM[Math.floorMod(seed, 7)];
        int segments = 18;
        Vec3[] at = new Vec3[segments + 1];
        for (int s = 0; s <= segments; s++) {
            float f = s / (float) segments;
            double sway = f * (0.45 * Math.sin(age * 0.23 + phase + f * 6.0) + 0.2 * Math.sin(age * 0.41 + phase * 2 + f * 11.0));
            double a = angle + curl * f * f + sway;
            double r = from + reach * f * (1 + 0.06 * Math.sin(age * 0.3 + phase));
            at[s] = new Vec3(Math.cos(a) * r, Math.sin(a) * r, 0);
        }
        var soft = buffers.getBuffer(PrismaticRenderTypes.softAdditiveGlow(PrismaticShaders.STAR_GLOW_TEXTURE));
        for (int s = 0; s < segments; s++) {
            float f0 = s / (float) segments, f1 = (s + 1) / (float) segments;
            Vec3 n0 = side(at, s), n1 = side(at, s + 1);
            float w0 = width * (float) Math.pow(1 - f0, 0.75) + 0.01F, w1 = width * (float) Math.pow(1 - f1, 0.75) + 0.01F;
            float pulse = 0.5F + 0.5F * (float) Math.sin(f0 * 10 - age * 0.55F + phase);
            float fade = alpha * (1 - f0 * f0 * 0.6F);
            int body = lerpColor(VIOLET, f0 < 0.5F ? MAGENTA : tip, f0 < 0.5F ? f0 * 2 : (f0 - 0.5F) * 2);
            ribbon(pose, soft, at[s], at[s + 1], n0, n1, w0 * 2.4F, w1 * 2.4F, body, 0.28F * fade);
            ribbon(pose, soft, at[s], at[s + 1], n0, n1, w0, w1, body, (0.75F + 0.25F * pulse) * fade);
            ribbon(pose, soft, at[s], at[s + 1], n0, n1, w0 * 0.38F, w1 * 0.38F, 0xFFF4FF, (0.45F + 0.45F * pulse) * fade);
        }
    }

    /** Unit side vector of a polyline at point {@code i}, in the XY plane. */
    private static Vec3 side(Vec3[] points, int i) {
        Vec3 t = points[Math.min(points.length - 1, i + 1)].subtract(points[Math.max(0, i - 1)]);
        double len = Math.sqrt(t.x * t.x + t.y * t.y);
        return len < 1e-6 ? new Vec3(0, 1, 0) : new Vec3(-t.y / len, t.x / len, 0);
    }

    /** One ribbon segment whose texture runs across its width, so a soft glow texture gives it soft edges. */
    private static void ribbon(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 na, Vec3 nb, float wa, float wb,
                               int color, float alpha) {
        if (alpha <= 0.01F) return;
        PrismaticLightGeometry.quadUv(pose, out, a.add(na.scale(wa)), a.subtract(na.scale(wa)), b.subtract(nb.scale(wb)),
                b.add(nb.scale(wb)), 0, 0.5F, 1, 0.5F, color, alpha);
    }

    private static int lerpColor(int a, int b, float t) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) Mth.lerp(t, a & 255, b & 255);
        return r << 16 | g << 8 | bl;
    }

    /** 0..1 lid closure: each eye blinks every couple of seconds on its own beat, slow enough to see. */
    private static float blink(float age, int i) {
        float t = Mth.frac((age + i * 7.3F) / (30F + i % 4 * 6F));
        return t > 0.78F ? (float) Math.sin((t - 0.78F) / 0.22F * Math.PI) : 0F;
    }

    /**
     * One large eye in the pose's XY plane: a magenta bloom, a pale veined almond, thick glowing gold lids with lashes,
     * a spectrum iris that looks about and a black slit pupil that pulses. {@code open} 0..1 lifts the lids; while it is
     * shut a hot slit still glows along the seam.
     */
    static void eye(PoseStack pose, MultiBufferSource buffers, float width, float open, int iris, float alpha, float age) {
        if (alpha <= 0.01F) return;
        float h = width * 0.62F * open;
        PrismaticLightGeometry.glow(pose, buffers, width * 2.6F, MAGENTA, (0.18F + 0.30F * open) * alpha);
        PrismaticLightGeometry.glow(pose, buffers, width * 1.3F, iris, 0.25F * open * alpha);
        var output = light(buffers);
        int steps = 10;
        Vec3 upPrev = null, downPrev = null;
        for (int s = 0; s <= steps; s++) {
            double x = -width + 2 * width * s / steps;
            double k = 1 - (x / width) * (x / width);
            Vec3 up = new Vec3(x, h * Math.pow(k, 0.8), 0), down = new Vec3(x, -h * 0.75 * Math.pow(k, 0.8), 0);
            if (upPrev != null) {
                if (open > 0.03F) PrismaticLightGeometry.quad(pose, output, downPrev, down, up, upPrev, 0xF3D9F0, 0.32F * alpha);
                beam(pose, output, upPrev, up, width * 0.075, GOLD, 0.95F * alpha);
                beam(pose, output, upPrev, up, width * 0.03, 0xFFF6DA, 0.95F * alpha);
                beam(pose, output, downPrev, down, width * 0.05, GOLD, 0.85F * alpha);
            }
            if (s > 1 && s < steps - 1 && s % 2 == 0) {
                double lift = width * (0.22 + 0.1 * Math.sin(s * 1.7));
                Vec3 tipAt = up.add(x * 0.25, lift + h * 0.15, 0);
                beam(pose, output, up, tipAt, width * 0.035, GOLD, 0.8F * alpha);
            }
            upPrev = up;
            downPrev = down;
        }
        if (open <= 0.03F) {
            beam(pose, output, new Vec3(-width * 0.8, 0, 0), new Vec3(width * 0.8, 0, 0), width * 0.06, 0xFF5AC8, 0.9F * alpha);
            return;
        }
        for (int v = 0; v < 4; v++) {
            double side = v < 2 ? -1 : 1;
            double y0 = (v % 2 == 0 ? 0.12 : -0.1) * h;
            beam(pose, output, new Vec3(side * width * 0.9, y0 * 0.3, 0), new Vec3(side * width * 0.5, y0, 0),
                    width * 0.018, 0xFF2B55, 0.55F * alpha * open);
        }
        float ir = Math.min(h * 0.92F, width * 0.46F);
        float lookX = (float) Math.sin(age * 0.07F) * width * 0.28F;
        float lookY = (float) Math.sin(age * 0.05F + 1.3F) * Math.max(0, h - ir) * 0.5F;
        pose.pushPose();
        pose.translate(lookX, lookY, -0.01);
        PrismaticLightGeometry.disc(pose, output, ir, 20, iris, 0.95F * alpha);
        PrismaticLightGeometry.disc(pose, output, ir * 0.7F, 16, 0xFFFFFF, 0.25F * alpha);
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(90));
        halo(pose, output, ir * 0.92, ir * 0.12, 0, 24, 0xFFE7A8, 0.7F * alpha);
        pose.popPose();
        pose.translate(0, 0, -0.01);
        float pw = ir * (0.16F + 0.10F * (0.5F + 0.5F * (float) Math.sin(age * 0.3F))), ph = ir * 0.88F;
        PrismaticLightGeometry.quad(pose, buffers.getBuffer(PrismaticRenderTypes.translucentGlow(WHITE)),
                new Vec3(0, -ph, 0), new Vec3(pw, 0, 0), new Vec3(0, ph, 0), new Vec3(-pw, 0, 0), SUN_BLACK, 0.97F * alpha);
        pose.translate(-ir * 0.38F, ir * 0.38F, -0.01);
        PrismaticLightGeometry.disc(pose, light(buffers), ir * 0.14F, 10, 0xFFFFFF, 0.9F * alpha);
        pose.popPose();
    }

    /** Jagged gold lines across the disc, in the pose's XY plane. */
    static void cracks(PoseStack pose, VertexConsumer output, int seed, float radius, float crack) {
        RandomSource random = RandomSource.create(seed * 3301L);
        for (int line = 0; line < 6; line++) {
            double angle = line * Math.TAU / 6 + random.nextDouble() * 0.6;
            Vec3 point = new Vec3(0, 0, -0.02);
            double reach = radius * (0.35 + 0.67 * crack);
            for (int step = 1; step <= 3; step++) {
                double r = reach * step / 3;
                double a = angle + (random.nextDouble() - 0.5) * 0.5;
                Vec3 next = new Vec3(Math.cos(a) * r, Math.sin(a) * r, -0.02);
                beam(pose, output, point, next, 0.05 - step * 0.008, GOLD, 0.95F);
                beam(pose, output, point, next, 0.018, 0xFFFBEA, 0.9F);
                point = next;
            }
        }
    }

    /** The burst left by the Choir: the sun collapsing to a point, the release, the rune wave and one falling halo fragment. */
    static void burst(PoseStack pose, MultiBufferSource buffers, PrismaticBossDeathBurstEntity entity, float age) {
        int life = entity.lifetime();
        var camera = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();

        pose.pushPose();
        nearCamera(pose);
        if (age < 6) {
            float shrink = clamp01(age / 5F);
            float radius = SUN_RADIUS * (1 - shrink * shrink);
            if (radius > 0.02F) {
                pose.pushPose();
                pose.mulPose(camera);
                PrismaticLightGeometry.disc(pose, buffers.getBuffer(PrismaticRenderTypes.translucentGlow(WHITE)),
                        radius, 40, SUN_BLACK, 0.95F);
                var output = light(buffers);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                halo(pose, output, radius, Math.max(0.04, radius * 0.06), 0, 48, GOLD, 0.95F);
                pose.popPose();
            }
        }
        int seed = entity.getId();
        if (age < 16) {
            float pop = age / 16F;
            pose.pushPose();
            pose.mulPose(camera);
            PrismaticLightGeometry.glow(pose, buffers, 0.6F + 5.4F * easeOutCubic(pop), GOLD, 0.70F * (1 - pop));
            PrismaticLightGeometry.glow(pose, buffers, 0.4F + 3.4F * easeOutCubic(pop), MAGENTA, 0.55F * (1 - pop));
            PrismaticLightGeometry.glow(pose, buffers, 0.5F + 1.6F * easeOutCubic(pop), 0xFFFFFF, 1.0F * (1 - pop * pop));
            PrismaticLightGeometry.glow(pose, buffers, 0.3F + 0.8F * easeOutCubic(pop), 0xFFFFFF, 1.0F * (1 - pop * pop));
            pose.popPose();
        }
        if (age >= 2 && age < 24) release(pose, buffers, seed, age - 2, camera);
        pose.popPose();

        float floor = Float.isFinite(entity.ground()) ? entity.ground() : -4F;
        runeWave(pose, buffers, entity.getId(), age, life, floor);
        haloFragment(pose, light(buffers), age, life, floor);
    }

    /**
     * The release: a white-gold shock ring and a violet one behind it, spokes of light thrown out in every direction,
     * the tendrils whipped outward as they come apart, and for a moment a wide ring of eyes all open at once.
     */
    private static void release(PoseStack pose, MultiBufferSource buffers, int seed, float t,
                                org.joml.Quaternionf camera) {
        float p = clamp01(t / 22F);
        float fade = 1 - p;
        pose.pushPose();
        pose.mulPose(camera);
        pose.translate(0, 0, -0.3);
        var output = light(buffers);
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(90));
        float ring = 0.5F + 11F * easeOutCubic(t / 14F);
        halo(pose, output, ring, 0.35 * fade + 0.04, 0, 96, 0xFFF1C9, 0.85F * fade);
        halo(pose, output, ring - 0.5, 0.5 * fade, 0, 96, GOLD, 0.35F * fade);
        float ring2 = 0.4F + 8F * easeOutCubic(Math.max(0, t - 3) / 14F);
        if (t > 3) halo(pose, output, ring2, 0.45 * fade, 0, 96, VIOLET, 0.55F * fade);
        pose.popPose();

        int rays = BossDeathRenderFx.budget(RAYS);
        for (int i = 0; i < rays; i++) {
            RandomSource random = RandomSource.create(seed * 5003L + i * 811L);
            double a = i * Math.TAU / rays + random.nextDouble() * 0.2 + t * 0.006;
            double len = (3 + random.nextDouble() * 7) * easeOutCubic(t / 8F);
            double start = 0.3 + 2.5 * easeOutCubic(t / 18F);
            Vec3 dir = new Vec3(Math.cos(a), Math.sin(a), 0);
            int color = i % 2 == 0 ? GOLD : SPECTRUM[i % 7];
            beam(pose, output, dir.scale(start), dir.scale(start + len), 0.09 * fade + 0.01, color, 0.55F * fade);
            beam(pose, output, dir.scale(start), dir.scale(start + len * 0.7), 0.025, 0xFFFBEA, 0.7F * fade);
        }

        int tendrils = BossDeathRenderFx.budget(TENDRILS);
        for (int i = 0; i < tendrils; i++) {
            tendril(pose, buffers, seed * 31 + i, i * (float) Math.TAU / tendrils + 0.3F + t * 0.03F,
                    0.4F + 4F * easeOutCubic(t / 12F), 1.5F + 4F * easeOutCubic(t / 10F), t * 3, 0.38F * fade, fade);
        }

        float look = clamp01(t / 3F) * (1 - clamp01((t - 10) / 6F));
        if (look > 0.02F) {
            int eyes = BossDeathRenderFx.budget(EYES);
            for (int i = 0; i < eyes; i++) {
                double a = (i + 0.5) * Math.TAU / eyes;
                double r = 4.4 + 0.6 * Math.sin(i * 2.1);
                pose.pushPose();
                pose.translate(Math.cos(a) * r, Math.sin(a) * r, -0.1);
                eye(pose, buffers, 0.75F, easeOutCubic(look), SPECTRUM[(i * 3) % 7], Math.min(1, look * 1.5F), t + i * 13);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private static void runeWave(PoseStack pose, MultiBufferSource buffers, int seed, float age, int life, float floor) {
        float roll = 0.6F * life;
        float radius = 0.6F + 11.4F * easeOutCubic(age / roll);
        float alpha = clamp01(age / 3F) * (1 - clamp01((age - roll) / (life - roll))) * (1 - 0.25F * clamp01(age / roll));
        if (alpha <= 0.01F) return;
        double y = floor + 0.04;

        var output = light(buffers);
        halo(pose, output, radius - 0.06, 0.12, y, 120, GOLD, 0.55F * alpha);
        halo(pose, output, radius - 0.35, 0.29, y - 0.005, 120, GOLD, 0.16F * alpha);
        halo(pose, output, radius + 0.06, 0.29, y - 0.005, 120, GOLD, 0.12F * alpha);

        int glyphs = BossDeathRenderFx.budget(PrismaticClientConfig.CHOIR_RUNE_WAVE_GLYPHS.get());
        VertexConsumer runes = buffers.getBuffer(PrismaticRenderTypes.softAdditiveGlow(HyperfoldRenderHelper.RUNE_RING_TEXTURE));
        float size = 0.34F;
        for (int i = 0; i < glyphs; i++) {
            double angle = i * Math.TAU / Math.max(1, glyphs) + age * 0.004;
            int spot = Math.floorMod(i * 5 + seed, 8);
            double spotAngle = spot * Math.TAU / 8 - Math.PI / 2;
            float cu = 0.5F + 0.34F * (float) Math.cos(spotAngle);
            float cv = 0.5F + 0.34F * (float) Math.sin(spotAngle);
            float flicker = 0.75F + 0.25F * (float) Math.sin(age * 0.5F + i * 1.7F);
            pose.pushPose();
            Vec3 at = polar(radius + 0.25, angle, y + 0.01);
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation((float) (-angle - Math.PI / 2)));
            PrismaticLightGeometry.quadUv(pose, runes, new Vec3(-size, 0, -size), new Vec3(size, 0, -size),
                    new Vec3(size, 0, size), new Vec3(-size, 0, size), cu - 0.1F, cv - 0.1F, cu + 0.1F, cv + 0.1F,
                    GOLD, alpha * flicker);
            pose.popPose();
        }

        VertexConsumer stars = buffers.getBuffer(PrismaticRenderTypes.softAdditiveGlow(MOTE_STAR));
        for (int i = 0; i < glyphs; i += 3) {
            double angle = (i + 0.5) * Math.TAU / Math.max(1, glyphs);
            float twinkle = Math.max(0, (float) Math.sin(age * 0.7F + i * 2.3F));
            if (twinkle <= 0.05F) continue;
            Vec3 at = polar(radius - 0.1, angle, y + 0.02);
            float s = 0.22F * twinkle;
            PrismaticLightGeometry.quad(pose, stars, at.add(-s, 0, -s), at.add(s, 0, -s), at.add(s, 0, s), at.add(-s, 0, s),
                    0xFFF1C9, alpha * twinkle);
        }
    }

    private static void haloFragment(PoseStack pose, VertexConsumer output, float age, int life, float floor) {
        float fade = 1 - clamp01(age / life);
        if (fade <= 0.01F) return;
        double fall = Math.max(floor + 0.08, -0.5 * 0.035 * age * age);
        boolean landed = fall <= floor + 0.08;
        pose.pushPose();
        pose.translate(0.3, fall, 0.1);
        pose.mulPose(Axis.YP.rotationDegrees(age * (landed ? 0 : 9)));
        pose.mulPose(Axis.XP.rotationDegrees(landed ? 0 : 35 + age * 6));
        for (int step = 0; step < 7; step++) {
            double a0 = step * 0.16;
            Vec3 from = polar(0.42, a0, 0);
            Vec3 to = polar(0.42, a0 + 0.16, 0);
            beam(pose, output, from, to, 0.05, GOLD, 0.9F * fade);
            beam(pose, output, from.scale(0.92), to.scale(0.92), 0.018, 0xFFF6DA, 0.8F * fade);
        }
        pose.popPose();
    }
}
