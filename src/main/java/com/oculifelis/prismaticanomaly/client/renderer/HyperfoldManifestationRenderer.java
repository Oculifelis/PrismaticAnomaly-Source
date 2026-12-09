package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.HyperfoldGeometry;
import com.oculifelis.prismaticanomaly.entity.spell.HyperfoldManifestationEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class HyperfoldManifestationRenderer extends EntityRenderer<HyperfoldManifestationEntity> {
    public HyperfoldManifestationRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HyperfoldManifestationEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        float fade = PrismaticFxHelper.clamp01(t / HyperfoldManifestationEntity.FIRST_PULSE) * PrismaticFxHelper.clamp01(
                (HyperfoldManifestationEntity.MAX_TICKS - t) / HyperfoldManifestationEntity.FADE_TICKS);

        if (entity.tickCount == 1) {
            PrismaticCameraShake.trigger(1.5F, 15);
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.NEON_VIOLET, 0.62F, 0.98F);
            PrismaticScreenFx.triggerFlash(PrismaticPalette.NEON_VIOLET, 0.42F, 0.18F);
        }

        poseStack.pushPose();
        poseStack.translate(0, HyperfoldGeometry.centerHeight(HyperfoldGeometry.AVATAR_SCALE, t), 0);
        HyperfoldRenderHelper.renderHyperfold(poseStack, buffer, HyperfoldGeometry.AVATAR_SCALE * (0.4F + 0.6F * fade), t, 0.95F * fade);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(HyperfoldManifestationEntity entity) {
        return PrismaticShaders.SINGULARITY_FALLBACK_TEXTURE;
    }
}
