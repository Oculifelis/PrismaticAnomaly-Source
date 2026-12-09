package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticAfterburnEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class PrismaticAfterburnRenderer extends EntityRenderer<PrismaticAfterburnEntity> {
    public PrismaticAfterburnRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PrismaticAfterburnEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        if (entity.getStyle() == PrismaticAfterburnEntity.STYLE_ARC_BURST) {
            float progress = PrismaticFxHelper.clamp01(t / entity.getDuration());
            float expansion = PrismaticFxHelper.easeOutCubic(progress);
            float fade = (1.0F - progress) * (1.0F - progress);
            float radius = entity.getRadius() * (0.15F + expansion * 0.85F);
            PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, radius, 10, 18, entity.getColorRgb(), fade * 0.87F);
            PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, radius * 0.73F, 8, 14, 0xFFFFFF, fade * 0.65F);
            return;
        }
        float dur = Math.max(40.0F, entity.getDuration());
        float fadeIn = Math.min(1.0F, t / 8.0F);
        float coolDown = Math.max(0.0F, 1.0F - (t / dur));
        float alpha = fadeIn * (float) Math.pow(coolDown, 0.72);
        // the scorch spreads out from the impact instead of appearing at full size
        float r = entity.getRadius() * (0.25F + 0.75F * PrismaticFxHelper.easeOutCubic(Math.min(1.0F, t / 10.0F)));
        int style = entity.getStyle();

        // 1. Terrain-Conforming Top+Side Ground Burn (with style-varied color & intensity)
        boolean useRift = (style == PrismaticAfterburnEntity.STYLE_RIFT_TEAR);
        PrismaticFxHelper.renderTerrainConformingDisk(
                entity.level(), entity.position(), poseStack, buffer,
                r, entity.getColorRgb(), 0.95F * alpha, !useRift
        );

        // 2. Style-Specific Lingering 3D Aftermath Details (makes every spell's burn unmistakable!)
        // STYLE_ARC_SCORCH (and any unknown style) draws the ground burn only, no beam or column.
        if (style == PrismaticAfterburnEntity.STYLE_HEX_CRYSTAL) {
            // Residual cooling hexagonal prism needles jutting out of the scorched ground
            for (int i = 0; i < 6; i++) {
                double ang = i * (Math.PI / 3.0) + (entity.getId() % 7) * 0.4;
                float dist = r * (0.42F + (i % 2) * 0.26F);
                poseStack.pushPose();
                poseStack.translate(Math.cos(ang) * dist, 0.35F * coolDown, Math.sin(ang) * dist);
                poseStack.mulPose(Axis.YP.rotationDegrees((float) (ang * 57.3)));
                poseStack.mulPose(Axis.XP.rotationDegrees(18.0F));
                PrismaticFxHelper.renderHexPrism(poseStack, buffer, 0.14F * coolDown, 0.55F * coolDown, entity.getColorRgb(), 0.75F * alpha);
                poseStack.popPose();
            }
        } else if (style == PrismaticAfterburnEntity.STYLE_MIRROR_SHATTER) {
            // Slowly drifting reflective glass shards hovering & spinning above the shattered crater
            for (int i = 0; i < 8; i++) {
                double ang = i * (Math.PI * 0.25) + t * 0.012;
                float dist = r * (0.28F + (i % 3) * 0.24F);
                float hoverY = 0.45F + (1.0F - coolDown) * 1.8F + (float) Math.sin(t * 0.09 + i) * 0.25F;
                poseStack.pushPose();
                poseStack.translate(Math.cos(ang) * dist, hoverY, Math.sin(ang) * dist);
                poseStack.mulPose(Axis.YP.rotationDegrees(t * 4.5F + i * 45.0F));
                poseStack.mulPose(Axis.XP.rotationDegrees(t * 3.0F + i * 30.0F));
                PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.24F * coolDown, 0.05F, 0.36F * coolDown, PrismaticFxHelper.rainbowRgb(i * 0.125F + t * 0.01F), 0.80F * alpha);
                poseStack.popPose();
            }
        } else if (style == PrismaticAfterburnEntity.STYLE_NUCLEAR_MELT) {
            // Rising heat-haze ember column & slowly fading golden scorch ring for Supernova aftermath!
            poseStack.pushPose();
            poseStack.translate(0.0, 0.12, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 0.5F));
            PrismaticFxHelper.renderRing(poseStack, buffer, r * 0.75F, r * 1.05F, 40, PrismaticPalette.ASTRAL_GOLD, 0.52F * alpha);
            poseStack.popPose();
            PrismaticFxHelper.renderTaperedBeamCylinder(poseStack, buffer, 18.0F * coolDown, r * 0.28F * coolDown, r * 0.55F * coolDown, entity.getColorRgb(), 0.22F * alpha, t * 2.0F);
        } else if (style == PrismaticAfterburnEntity.STYLE_STARLIGHT_CRATER) {
            // Celestial golden-cyan shockwave ripple ring
            poseStack.pushPose();
            poseStack.translate(0.0, 0.08, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(-t * 1.2F));
            PrismaticFxHelper.renderRing(poseStack, buffer, r * 0.62F, r * 0.92F, 32, PrismaticPalette.ASTRAL_GOLD, 0.58F * alpha);
            poseStack.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(PrismaticAfterburnEntity entity) {
        return PrismaticShaders.AFTERBURN_FALLBACK_TEXTURE;
    }
}
