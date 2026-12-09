package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.BlinkAfterimageEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class BlinkAfterimageRenderer extends EntityRenderer<BlinkAfterimageEntity> {
    public BlinkAfterimageRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BlinkAfterimageEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = (entity.tickCount + partialTick) / (entity.isTrailOnly() ? 8.0F : 18.0F);
        if (entity.isTrailOnly()) {
            poseStack.pushPose();
            poseStack.translate(0, 0.85, 0);
            poseStack.mulPose(Axis.YP.rotationDegrees(entity.getYRot()));
            PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.27F, 0.73F, 0.16F,
                    PrismaticFxHelper.rainbowRgb(entity.getId() * 0.13F), Math.max(0, 0.65F * (1 - t)));
            poseStack.popPose();
            return;
        }
        float alpha = Math.max(0.0F, 1.0F - t * t);

        if (entity.tickCount == 1) {
            PrismaticScreenFx.triggerFlash(PrismaticPalette.ELECTRIC_CYAN, 0.25F, 0.20F);
        }

        int rainbow = PrismaticFxHelper.rainbowRgb(t * 1.4F);

        // 1. Vertical Dimensional Tear Rift where the caster phased out/in
        poseStack.pushPose();
        poseStack.translate(0, 1.05, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getYRot() + t * 40.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        PrismaticFxHelper.renderSingularityDisk(poseStack, buffer, 1.45F * (1.0F + t * 0.45F), PrismaticPalette.ELECTRIC_CYAN, alpha * 0.92F);
        poseStack.popPose();

        // 2. Holographic Prismatic Humanoid Silhouette (Head, Torso, Outstretched Arms, Halo Crown)
        poseStack.pushPose();
        poseStack.translate(0, 0.15 + t * 0.45F, 0);
        // Torso crystal
        poseStack.pushPose();
        poseStack.translate(0, 0.95, 0);
        PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.30F, 0.52F, 0.20F, rainbow, alpha * 0.92F);
        poseStack.popPose();
        // Head crystal + crown halo
        poseStack.pushPose();
        poseStack.translate(0, 1.68, 0);
        PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.22F, 0.24F, 0.22F, 0xFFFFFF, alpha);
        poseStack.translate(0, 0.26, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 240.0F));
        PrismaticFxHelper.renderRing(poseStack, buffer, 0.25F, 0.55F, 20, PrismaticPalette.ASTRAL_GOLD, alpha);
        poseStack.popPose();
        // Expanding floor shockwave ring
        poseStack.mulPose(Axis.YP.rotationDegrees(-t * 180.0F));
        PrismaticFxHelper.renderRing(poseStack, buffer, 0.5F + t * 3.8F, 0.95F + t * 4.2F, 28, rainbow, alpha);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BlinkAfterimageEntity entity) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
