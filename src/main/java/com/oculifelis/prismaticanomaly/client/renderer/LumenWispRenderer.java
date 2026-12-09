package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.mob.LumenWispEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class LumenWispRenderer extends EntityRenderer<LumenWispEntity> {
    public LumenWispRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LumenWispEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        int col = PrismaticFxHelper.rainbowRgb((entity.getId() * 0.19F) + t * 0.03F);
        poseStack.pushPose();
        poseStack.translate(0.0, 0.45 + Math.sin(t * 0.18F) * 0.12F, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 8.0F));
        PrismaticFxHelper.renderHexPrism(poseStack, buffer, 0.22F, 0.34F, col, 0.94F);
        poseStack.mulPose(Axis.XP.rotationDegrees(62.0F));
        PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.44F, 0.032F, 14, 4, PrismaticPalette.ASTRAL_GOLD, 0.85F);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(LumenWispEntity entity) {
        return PrismaticShaders.STAR_GLOW_TEXTURE;
    }
}
