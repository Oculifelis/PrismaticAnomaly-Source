package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class PrismaticLightGeometry {
    static final int[] SPECTRUM = {0xFFD86B, 0xFF7940, 0xFF3C69, 0xFF58CF, 0x9A5AFF, 0x35DDFF, 0x55FF9C};

    private PrismaticLightGeometry() {}

    static VertexConsumer light(MultiBufferSource buffers) {
        return buffers.getBuffer(PrismaticRenderTypes.softAdditiveGlow(PrismaticAnomalyMod.id("textures/fx/white.png")));
    }

    static void beam(PoseStack pose, VertexConsumer light, Vec3 from, Vec3 to, double width, int color, float alpha) {
        Vec3 axis = to.subtract(from).normalize();
        Vec3 normal = axis.cross(Math.abs(axis.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize().scale(width);
        Vec3 perpendicular = axis.cross(normal);
        quad(pose, light, from.subtract(normal), from.add(normal), to.add(normal), to.subtract(normal), color, alpha);
        quad(pose, light, from.subtract(perpendicular), from.add(perpendicular), to.add(perpendicular), to.subtract(perpendicular), color, alpha);
    }

    static void diamond(PoseStack pose, VertexConsumer light, double width, double height, int color, float alpha) {
        Vec3 a = new Vec3(0, height, 0);
        Vec3 b = new Vec3(width, 0, 0);
        Vec3 c = new Vec3(0, -height, 0);
        Vec3 d = new Vec3(-width, 0, 0);
        quad(pose, light, a, b, c, d, color, alpha * 0.40F);
        beam(pose, light, a, b, 0.013, color, alpha);
        beam(pose, light, b, c, 0.013, color, alpha);
        beam(pose, light, c, d, 0.013, color, alpha);
        beam(pose, light, d, a, 0.013, color, alpha);
    }

    static void halo(PoseStack pose, VertexConsumer light, double radius, double width, double y, int steps, int color, float alpha) {
        for (int index = 0; index < steps; index++) {
            double a = index * Math.TAU / steps;
            double b = (index + 1) * Math.TAU / steps;
            quad(pose, light, polar(radius, a, y), polar(radius + width, a, y),
                    polar(radius + width, b, y), polar(radius, b, y), color, alpha);
        }
    }

    static Vec3 polar(double radius, double angle, double y) {
        return new Vec3(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    static void glow(PoseStack pose, MultiBufferSource buffers, float radius, int color, float alpha) {
        var glow = buffers.getBuffer(PrismaticRenderTypes.softAdditiveGlow(PrismaticShaders.STAR_GLOW_TEXTURE));
        quad(pose, glow, new Vec3(-radius, -radius, 0), new Vec3(radius, -radius, 0),
                new Vec3(radius, radius, 0), new Vec3(-radius, radius, 0), color, alpha);
    }

    static void quad(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float alpha) {
        quadUv(pose, out, a, b, c, d, 0, 0, 1, 1, color, alpha);
    }

    /** A quad showing only the texture area from (u0, v0) to (u1, v1). */
    static void quadUv(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                       float u0, float v0, float u1, float v1, int color, float alpha) {
        var matrix = pose.last();
        int argb = Mth.clamp(Math.round(alpha * 255), 0, 255) << 24 | (color & 0xFFFFFF);
        vertex(matrix, out, a, u0, v0, argb);
        vertex(matrix, out, b, u1, v0, argb);
        vertex(matrix, out, c, u1, v1, argb);
        vertex(matrix, out, d, u0, v1, argb);
    }

    /** A filled disc in the pose's XY plane, built from thin wedges. */
    static void disc(PoseStack pose, VertexConsumer out, double radius, int steps, int color, float alpha) {
        Vec3 center = Vec3.ZERO;
        for (int i = 0; i < steps; i++) {
            double a = i * Math.TAU / steps;
            double b = (i + 1) * Math.TAU / steps;
            Vec3 first = new Vec3(Math.cos(a) * radius, Math.sin(a) * radius, 0);
            Vec3 second = new Vec3(Math.cos(b) * radius, Math.sin(b) * radius, 0);
            quad(pose, out, center, first, second, center, color, alpha);
        }
    }

    /** A flat quad in the pose's XZ plane whose texture is laid over a square of half-size {@code half}, as rings are. */
    static void mappedQuad(PoseStack pose, VertexConsumer out, Vec3[] corners, double half, int color, float alpha) {
        var matrix = pose.last();
        int argb = Mth.clamp(Math.round(alpha * 255), 0, 255) << 24 | (color & 0xFFFFFF);
        for (Vec3 v : corners) {
            vertex(matrix, out, v, (float) (0.5 + v.x / (2 * half)), (float) (0.5 + v.z / (2 * half)), argb);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vec3 v, float u, float w, int argb) {
        out.addVertex(pose.pose(), (float) v.x, (float) v.y, (float) v.z)
                .setColor(argb).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
