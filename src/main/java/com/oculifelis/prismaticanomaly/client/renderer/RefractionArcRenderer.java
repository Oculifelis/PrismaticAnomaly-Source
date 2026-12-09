package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionArcEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class RefractionArcRenderer extends EntityRenderer<RefractionArcEntity> {
    public RefractionArcRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RefractionArcEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = (entity.tickCount + partialTick) / 10.0F;
        float alpha = Math.min(1.0F, t * 5.0F) * Math.max(0.0F, 1.0F - t);
        int segs = PrismaticClientConfig.LIGHTNING_SEGMENTS.get();
        int seed = entity.getId() + entity.tickCount;
        float dx = entity.getDx(), dy = entity.getDy(), dz = entity.getDz();
        if (entity.isSpectrum()) {
            renderSpectrum(entity, partialTick, poseStack, buffer, dx, dy, dz, segs, seed, alpha);
            return;
        }
        PrismaticFxHelper.renderLightningBolt(poseStack, buffer, 0, 0, 0, entity.getDx(), entity.getDy(), entity.getDz(), segs, 0.55F, 0.16F, seed, PrismaticPalette.ELECTRIC_CYAN, alpha);
        PrismaticFxHelper.renderLightningBolt(poseStack, buffer, 0, 0, 0, entity.getDx(), entity.getDy(), entity.getDz(), segs, 0.35F, 0.08F, seed + 7, 0xFFFFFF, alpha);
    }

    /** Seven hue bolts share the bow end and fan apart toward the target, like light leaving a prism. */
    private static void renderSpectrum(RefractionArcEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                                       float dx, float dy, float dz, int segs, int seed, float alpha) {
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-3F) return;
        // Spread axis: perpendicular to the shot, level with the ground where possible.
        float px = -dz, pz = dx, py = 0.0F;
        float pl = Mth.sqrt(px * px + pz * pz);
        if (pl < 1.0E-3F) { px = 1.0F; pz = 0.0F; pl = 1.0F; }
        float fan = Math.min(0.9F, 0.035F * len);
        float spin = (entity.tickCount + partialTick) * 0.04F;
        int bands = 7;
        for (int i = 0; i < bands; i++) {
            float k = (i - (bands - 1) / 2.0F) / ((bands - 1) / 2.0F);
            float ox = px / pl * fan * k, oz = pz / pl * fan * k;
            int rgb = Mth.hsvToRgb(((float) i / bands + spin) % 1.0F, 0.85F, 1.0F);
            PrismaticFxHelper.renderLightningBolt(poseStack, buffer, 0, 0, 0, dx + ox, dy + py, dz + oz, segs, 0.22F, 0.07F, seed, rgb, alpha * 0.9F);
        }
        PrismaticFxHelper.renderLightningBolt(poseStack, buffer, 0, 0, 0, dx, dy, dz, segs, 0.22F, 0.05F, seed, 0xFFFFFF, alpha);
    }

    @Override
    public ResourceLocation getTextureLocation(RefractionArcEntity entity) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
