package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.StarlightCanopyEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class StarlightCanopyRenderer extends EntityRenderer<StarlightCanopyEntity> {
    public StarlightCanopyRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(StarlightCanopyEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        int rel = entity.getReleaseTick();
        float fadeIn = PrismaticFxHelper.easeOutCubic(t / 10.0F);
        float fadeOut = rel < 0 ? 1.0F : Math.max(0.0F, 1.0F - (t - rel) / StarlightCanopyEntity.FADE_TICKS);
        float fade = fadeIn * fadeOut;
        float r = entity.getRadius() * (0.55F + 0.45F * fadeIn);

        if (entity.tickCount == 1) {
            PrismaticCameraShake.trigger(1.3F, 14);
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.ASTRAL_GOLD, 0.58F, 0.992F);
            PrismaticScreenFx.triggerFlash(PrismaticPalette.ASTRAL_GOLD, 0.36F, 0.16F);
        } else if (entity.tickCount % 10 == 0 && rel < 0) {
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.ASTRAL_GOLD, 0.48F, 0.992F);
        }

        // The ring of small gates is the whole canopy; the large central portal was cut.
        int portalCount = 12;
        for (int i = 0; i < portalCount; i++) {
            float gatePop = PrismaticFxHelper.easeOutBack((t - i * 0.9F) / 5.0F);
            if (gatePop <= 0.01F) continue;
            double ang = (i * Math.PI * 2.0 / portalCount) + t * 0.022;
            float px = (float) (Math.cos(ang) * r * 0.88F);
            float pz = (float) (Math.sin(ang) * r * 0.88F);
            float py = -1.8F + (float) Math.sin(t * 0.14 + i * 1.3) * 0.85F;
            int col = (i % 3 == 0) ? PrismaticPalette.ASTRAL_GOLD
                    : ((i % 3 == 1) ? PrismaticPalette.ELECTRIC_CYAN : PrismaticPalette.FESTIVAL_MAGENTA);

            poseStack.pushPose();
            poseStack.translate(px, py, pz);
            poseStack.mulPose(Axis.YP.rotationDegrees((float) (-ang * 180.0 / Math.PI) + 90.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(68.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 9.0F * (i % 2 == 0 ? 1 : -1)));
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 1.45F * gatePop * (0.45F + 0.55F * fadeOut), 0.11F * gatePop, 20, 5, col, 0.92F * fade);
            poseStack.popPose();

        }
    }

    @Override
    public ResourceLocation getTextureLocation(StarlightCanopyEntity entity) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
