package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.mob.RefractedSentinelEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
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
    public ResourceLocation getTextureLocation(RefractedSentinelEntity entity) {
        return TEX;
    }
}
