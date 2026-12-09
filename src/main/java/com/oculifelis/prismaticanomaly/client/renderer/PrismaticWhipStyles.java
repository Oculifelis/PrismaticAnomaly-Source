package com.oculifelis.prismaticanomaly.client.renderer;

import com.fundamentum.whip.WhipStyle;
import com.fundamentum.whip.WhipsClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.item.PrismaticWhips;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class PrismaticWhipStyles {
    private PrismaticWhipStyles() {}

    public static void register() {
        WhipsClient.style(PrismaticAnomalyMod.id("starthread_whip"), new WhipStyle() {
            @Override
            public void draw(Cord cord, PoseStack pose, MultiBufferSource buffers) {
                if (!cord.swinging()) return;
                Vec3 tip = cord.points()[cord.points().length - 1];
                pose.pushPose();
                pose.translate(tip.x, tip.y, tip.z);
                pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
                PrismaticLightGeometry.diamond(pose, PrismaticLightGeometry.light(buffers), 0.055, 0.18, 0xD9F4FF, 1);
                pose.mulPose(Axis.ZP.rotationDegrees(90));
                PrismaticLightGeometry.diamond(pose, PrismaticLightGeometry.light(buffers), 0.042, 0.15, 0xFFF7CD, 1);
                PrismaticLightGeometry.glow(pose, buffers, 0.32F, 0xB9D9FF, 0.8F);
                pose.popPose();
            }

            @Override
            public void crack(ClientLevel level, Player player, Vec3 tip, RandomSource random) {
                sparks(level, tip, random, 14, false);
            }
        });
        WhipsClient.style(PrismaticAnomalyMod.id("prism_chain_whip"), new WhipStyle() {
            @Override
            public void crack(ClientLevel level, Player player, Vec3 tip, RandomSource random) {
                sparks(level, tip, random, 20, true);
            }
        });
        WhipsClient.style(PrismaticAnomalyMod.id("choir_lash_whip"), new WhipStyle() {
            @Override
            public void draw(Cord cord, PoseStack pose, MultiBufferSource buffers) {
                if (!cord.swinging()) return;
                var points = cord.points();
                var output = PrismaticLightGeometry.light(buffers);
                for (int i = 1; i < points.length; i++) {
                    PrismaticLightGeometry.beam(pose, output, points[i - 1], points[i], 0.014,
                            PrismaticWhips.COLORS[(i + 2 * cord.strand()) % 7], 0.64F);
                }
            }

            @Override
            public void crack(ClientLevel level, Player player, Vec3 tip, RandomSource random) {
                for (int i = 0; i < 7; i++) {
                    double angle = i * Math.TAU / 7;
                    Vec3 direction = new Vec3(Math.sin(angle), 0.35, Math.cos(angle)).scale(0.17);
                    for (int j = 1; j <= 4; j++) {
                        double f = j * 0.64;
                        level.addParticle(ModParticles.RAINBOW_SPARK.get(), tip.x, tip.y, tip.z,
                                direction.x * f, direction.y * f, direction.z * f);
                    }
                }
            }
        });
    }

    private static void sparks(ClientLevel level, Vec3 tip, RandomSource random, int count, boolean rainbow) {
        for (int i = 0; i < count; i++) {
            level.addParticle(rainbow ? ModParticles.RAINBOW_SPARK.get() : ModParticles.STAR_SPARK.get(),
                    tip.x, tip.y, tip.z, random.nextGaussian() * 0.17, random.nextGaussian() * 0.14,
                    random.nextGaussian() * 0.17);
        }
    }
}
