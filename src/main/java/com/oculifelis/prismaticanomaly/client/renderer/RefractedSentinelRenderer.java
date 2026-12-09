package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.mob.RefractedSentinelEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RefractedSentinelRenderer extends HumanoidMobRenderer<RefractedSentinelEntity, HumanoidModel<RefractedSentinelEntity>> {
    private static final ResourceLocation TEX = PrismaticAnomalyMod.id("textures/entity/refracted_sentinel.png");

    public RefractedSentinelRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.65F);
        addLayer(new RefractedSentinelArmorLayer(this));
    }

    @Override
    protected void scale(RefractedSentinelEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.18F, 1.18F, 1.18F);
    }

    @Override
    public void render(RefractedSentinelEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        float t = entity.tickCount + partialTick;
        // Floating crystalline shoulder-blades & 3D gold crown torus
        poseStack.pushPose();
        poseStack.translate(0.0, 2.55, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 3.5F));
        PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.55F, 0.045F, 18, 5, PrismaticPalette.ASTRAL_GOLD, 0.90F);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(RefractedSentinelEntity entity) {
        return TEX;
    }
}
