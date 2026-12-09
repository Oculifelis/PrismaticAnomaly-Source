package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.ChoirSlashEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class ChoirSlashRenderer extends EntityRenderer<ChoirSlashEntity> {
    public ChoirSlashRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ChoirSlashEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = (entity.tickCount + partialTick) / 14.0F;
        if (entity.tickCount == 1) {
            PrismaticCameraShake.trigger(0.95F, 8);
            PrismaticScreenFx.triggerFlash(PrismaticPalette.FESTIVAL_MAGENTA, 0.28F, 0.14F);
        }
        float grow = PrismaticFxHelper.easeOutCubic((entity.tickCount + partialTick) / 3.0F);
        float alpha = grow * Math.max(0.0F, 1.0F - t * t);
        float r = entity.getRadius() * (0.78F + 0.65F * t) * (0.4F + 0.6F * grow);

        // Twin Crossing Diagonal 3D Swept Crescent Blade-Arcs (X-Cleave!)
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot() - 90.0F));
        poseStack.translate(t * 2.2F, 0.25, 0);

        // Primary diagonal crimson-magenta crescent wave
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(22.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees((t - 0.5F) * 65.0F));
        PrismaticFxHelper.renderCrescentArc(poseStack, buffer, r, 1.45F, 0.34F, 155.0F, PrismaticPalette.FESTIVAL_MAGENTA, alpha);
        PrismaticFxHelper.renderCrescentArc(poseStack, buffer, r * 1.06F, 0.55F, 0.16F, 145.0F, PrismaticPalette.ASTRAL_GOLD, alpha);
        poseStack.popPose();

        // Counter-diagonal electric-cyan crescent wave (delayed slightly for combo feel)
        if (t > 0.12F) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(-24.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(-(t - 0.5F) * 65.0F));
            PrismaticFxHelper.renderCrescentArc(poseStack, buffer, r * 0.94F, 1.25F, 0.28F, 150.0F, PrismaticPalette.ELECTRIC_CYAN, alpha * 0.92F);
            poseStack.popPose();
        }

        // Crackling lightning arcs tearing along the crescent edge
        for (int i = 0; i < 4; i++) {
            double a0 = -1.1 + i * 0.65;
            double a1 = a0 + 0.6;
            PrismaticFxHelper.renderLightningBolt(poseStack, buffer,
                    (float) Math.cos(a0) * r, 0, (float) Math.sin(a0) * r,
                    (float) Math.cos(a1) * r * 1.08F, 0.35F, (float) Math.sin(a1) * r * 1.08F,
                    5, 0.42F, 0.11F, entity.tickCount + i * 11, PrismaticFxHelper.rainbowRgb(t + i * 0.25F), alpha);
        }
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(ChoirSlashEntity entity) {
        return PrismaticShaders.PLASMA_BEAM_TEXTURE;
    }
}
