package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.ChromaticMendingEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class ChromaticMendingRenderer extends EntityRenderer<ChromaticMendingEntity> {
    public ChromaticMendingRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ChromaticMendingEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        float progress = t / 36.0F;
        float fade = Math.min(1.0F, t / 6.0F) * Math.max(0.0F, 1.0F - Math.max(0.0F, (t - 24.0F) / 12.0F));

        // Gentle rising radiant healing pillar
        PrismaticFxHelper.renderShaderCylinder(poseStack, buffer, 14.0F, 1.65F * fade, PrismaticPalette.ASTRAL_GOLD, 0.42F * fade, t * 5.0F);
        PrismaticFxHelper.renderShaderCylinder(poseStack, buffer, 14.0F, 0.72F * fade, PrismaticPalette.ELECTRIC_CYAN, 0.55F * fade, -t * 9.0F);

        // 3 Rising Golden & Viridian Lotus Rings
        for (int i = 0; i < 3; i++) {
            float y = ((t * 0.14F + i * 1.4F) % 4.2F);
            float r = 1.8F + progress * 3.7F; // ends at the 5.5 block heal radius
            poseStack.pushPose();
            poseStack.translate(0.0, y, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(t * (5.0F + i * 2.0F) * (i % 2 == 0 ? 1 : -1)));
            int col = (i == 0) ? PrismaticPalette.ASTRAL_GOLD : (i == 1 ? PrismaticPalette.ACID_GREEN : PrismaticPalette.ELECTRIC_CYAN);
            PrismaticFxHelper.renderRing(poseStack, buffer, r * 0.75F, r, 32, col, 0.85F * fade);
            com.oculifelis.prismaticanomaly.client.circle.SpellCircleRenderer.drawRing(poseStack, buffer, "prismatic_anomaly:chromatic_mending", i, r * 1.25F, t, col, 0.9F * fade, PrismaticFxHelper.clamp01(t / 14.0F));
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(ChromaticMendingEntity entity) {
        return PrismaticShaders.GLOW_RING_TEXTURE;
    }
}
