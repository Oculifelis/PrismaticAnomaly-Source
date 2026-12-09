package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.HyperfoldGeometry;
import com.oculifelis.prismaticanomaly.entity.boss.HyperfoldBossEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class HyperfoldBossRenderer extends EntityRenderer<HyperfoldBossEntity> {
    public HyperfoldBossRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HyperfoldBossEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.isDeadOrDying()) {
            renderDeath(entity, partialTick, poseStack, buffer);
            return;
        }
        float t = entity.tickCount + partialTick;
        PrismaticSkyAtmosphere.pulseSky(PrismaticFxHelper.rainbowRgb(t * 0.015F), 0.45F, 0.97F);
        poseStack.pushPose();
        poseStack.translate(0, HyperfoldGeometry.centerHeight(HyperfoldGeometry.BOSS_SCALE, t), 0);
        HyperfoldRenderHelper.renderHyperfold(poseStack, buffer, HyperfoldGeometry.BOSS_SCALE, t, 0.96F);
        poseStack.popPose();
    }

    private void renderDeath(HyperfoldBossEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        HyperfoldDeathFx.render(entity, partialTick, pose, buffers);
    }

    @Override
    public ResourceLocation getTextureLocation(HyperfoldBossEntity entity) {
        return PrismaticShaders.SINGULARITY_FALLBACK_TEXTURE;
    }
}
