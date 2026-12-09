package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;

public final class PrismaticRiftRenderHelper {
    public static void renderHorizontalRift(PoseStack poseStack, MultiBufferSource bufferSource, float radius, int rgb, float alpha) {
        boolean customShader = PrismaticShaders.shouldUseCustomShader();
        VertexConsumer vc = bufferSource.getBuffer(PrismaticShaders.getRiftRenderType());
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();

        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int a = Math.max(0, Math.min(255, (int) (alpha * 255.0F)));

        emitVertex(vc, mat, pose, -radius, 0.0F, -radius, 0.0F, 0.0F, r, g, b, a, customShader);
        emitVertex(vc, mat, pose, -radius, 0.0F,  radius, 0.0F, 1.0F, r, g, b, a, customShader);
        emitVertex(vc, mat, pose,  radius, 0.0F,  radius, 1.0F, 1.0F, r, g, b, a, customShader);
        emitVertex(vc, mat, pose,  radius, 0.0F, -radius, 1.0F, 0.0F, r, g, b, a, customShader);
    }

    private static void emitVertex(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                                   float x, float y, float z, float u, float v,
                                   int r, int g, int b, int a, boolean customShader) {
        if (customShader) {
            vc.addVertex(mat, x, y, z).setUv(u, v).setColor(r, g, b, a);
        } else {
            vc.addVertex(mat, x, y, z)
                    .setColor(r, g, b, a)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
    }

    private PrismaticRiftRenderHelper() {}
}
