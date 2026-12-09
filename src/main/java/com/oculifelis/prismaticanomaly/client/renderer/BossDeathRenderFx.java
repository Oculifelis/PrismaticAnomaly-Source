package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper.clamp01;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.diamond;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.halo;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.light;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.polar;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.quad;

public final class BossDeathRenderFx {
    private BossDeathRenderFx() {}

    public static int budget(int count) {
        ParticleStatus particles = Minecraft.getInstance().options.particles().get();
        double setting = switch (particles) {
            case ALL -> 1;
            case DECREASED -> 0.54;
            case MINIMAL -> 0.24;
        };
        return (int) Math.round(count * setting * PrismaticClientConfig.BOSS_DEATH_FX_MULTIPLIER.get());
    }

    static void buildup(PoseStack pose, MultiBufferSource buffers, PrismaticBossEntity boss, float time, float span) {
        int start = PrismaticBossEntity.buildupStarts();
        float charge = clamp01((time - start) / (PrismaticBossEntity.blastTick() - start));
        int stage = (int) time / 3;
        RandomSource random = RandomSource.create(311L * boss.getId() + stage);
        var output = light(buffers);

        int count = budget(PrismaticClientConfig.BOSS_DEATH_BEAMS.get());
        float stroke = (float) (0.40 + 0.60 * Math.pow(Math.sin(time * 1.07), 2));
        for (int i = 0; i < count; i++) {
            Vec3 unit = direction(random);
            Vec3 next = unit.scale((2.1 + random.nextDouble() * 8.4) * (0.58 + stroke * 0.42) * span);
            float alpha = stroke * (1 - charge * 0.83F);
            int color = SPECTRUM[(stage + i) % 7];
            Vec3 middle = next.scale(0.43).add(direction(random).scale(0.35));
            beam(pose, output, unit.scale(span * 0.32), middle, 0.043 + 0.054 * stroke, color, 0.80F * alpha);
            beam(pose, output, middle, next, 0.027 + 0.027 * stroke, color, 0.72F * alpha);
        }

        int cracks = Math.min(count, 14);
        for (int i = 0; i < cracks; i++) {
            double angle = i * 2.39996 + stage * 0.29;
            double y = (i % 5 - 2) * 0.37 * span;
            Vec3 from = polar(span * 0.56, angle, y);
            Vec3 joint = polar(span * 0.72, angle + 0.16, y + 0.13);
            Vec3 to = polar(span * 0.47, angle + 0.23, y + 0.35 * span);
            beam(pose, output, from, joint, 0.043, SPECTRUM[(i + stage) % 7], 0.95F);
            beam(pose, output, joint, to, 0.027, SPECTRUM[(i + stage) % 7], 0.81F);
            beam(pose, output, joint, joint.lerp(to, 0.6).add(0.13, -0.12, 0.09), 0.017, 0xFFF8E9, 0.82F);
        }

        if (charge > 0) {
            int shards = budget(PrismaticClientConfig.BOSS_DEATH_VORTEX.get());
            for (int i = 0; i < shards; i++) {
                double window = 1 - Mth.frac(time * (0.055 + 0.0013 * (i % 17)) + i * 0.61803398875);
                double angle = i * 2.39996 + time * (0.09 + 0.19 * charge) + window * 3.4;
                double radius = Math.pow(window, 1.35) * (4.6 + 3.8 * charge);
                double height = Math.sin(i * 7.3 + angle * 0.39) * radius * 0.72;
                Vec3 at = polar(radius, angle, height);
                Vec3 tail = polar(radius + 0.25 + window * 0.55, angle - 0.16, height + window * 0.32);
                int color = SPECTRUM[(i + stage / 3) % 7];
                beam(pose, output, tail, at, 0.024, color, 0.60F * charge);
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                pose.mulPose(Axis.YP.rotationDegrees(i * 42 + time * 8));
                pose.mulPose(Axis.XP.rotationDegrees(i * 223 - time * 13));
                diamond(pose, output, 0.046 + (i % 3) * 0.027, 0.083 + (i % 4) * 0.047, color, 0.34F + 0.60F * charge);
                pose.popPose();
            }
            for (int i = 0; i < 7; i++) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(i * 24 + time * 2.5F));
                pose.mulPose(Axis.XP.rotationDegrees(i * 53 - time * 4));
                double radius = (1 - charge) * (2.4 + i * 0.43) + 0.26;
                halo(pose, output, radius, 0.04 + charge * 0.13, 0, 36, SPECTRUM[i], charge * 0.72F);
                pose.popPose();
            }
        }

        pose.pushPose();
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        PrismaticLightGeometry.glow(pose, buffers, 1.15F + 3.9F * charge, SPECTRUM[stage % 7], 0.37F + charge * 0.55F);
        PrismaticLightGeometry.glow(pose, buffers, 0.45F + 1.45F * charge, 0xFFFFFF, charge * charge * 0.82F);
        pose.popPose();
    }

    static Vec3 direction(RandomSource random) {
        double y = random.nextDouble() * 2 - 1;
        double a = random.nextDouble() * Math.TAU;
        return polar(Math.sqrt(1 - y * y), a, y);
    }

    static void sphereBands(PoseStack pose, VertexConsumer output, float radius, float age, float alpha) {
        int segments = 60;
        for (int band = 0; band < 7; band++) {
            float latitude = (band - 3) * 0.40F;
            double spread = 0.075 + 0.025 * Math.sin(age * 0.20 + band);
            for (int i = 0; i < segments; i++) {
                double a = i * Math.TAU / segments;
                double b = (i + 1) * Math.TAU / segments;
                Vec3 first = spherical(radius, latitude - spread, a);
                Vec3 second = spherical(radius, latitude + spread, a);
                Vec3 third = spherical(radius, latitude + spread, b);
                Vec3 fourth = spherical(radius, latitude - spread, b);
                quad(pose, output, first, second, third, fourth, SPECTRUM[band], alpha * 0.72F);
                beam(pose, output, first, fourth, 0.03 + radius * 0.005, 0xFFF8EB, alpha * 0.39F);
            }
        }
        for (int i = 0; i < 14; i++) {
            double angle = i * Math.TAU / 14;
            Vec3 point = spherical(radius, -1.3, angle);
            for (int j = 1; j <= 12; j++) {
                Vec3 next = spherical(radius, -1.3 + 2.6 * j / 12, angle);
                beam(pose, output, point, next, 0.021, SPECTRUM[i % 7], alpha * 0.23F);
                point = next;
            }
        }
    }

    private static Vec3 spherical(float radius, double latitude, double longitude) {
        return polar(radius * Math.cos(latitude), longitude, radius * Math.sin(latitude));
    }
}
