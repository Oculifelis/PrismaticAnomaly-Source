package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.mob.PrismweaverAcolyteEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class PrismweaverAcolyteRenderer extends HumanoidMobRenderer<PrismweaverAcolyteEntity, HumanoidModel<PrismweaverAcolyteEntity>> {
    private static final ResourceLocation TEX = PrismaticAnomalyMod.id("textures/entity/prismweaver_acolyte.png");

    public PrismweaverAcolyteRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public void render(PrismweaverAcolyteEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        float t = entity.tickCount + partialTick;
        // Floating Astral Gold acolyte halo behind the wizard's head
        poseStack.pushPose();
        poseStack.translate(0.0, 2.25, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 4.5F));
        PrismaticFxHelper.renderRing(poseStack, buffer, 0.35F, 0.58F, 20, PrismaticPalette.ASTRAL_GOLD, 0.85F);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(PrismweaverAcolyteEntity entity) {
        return TEX;
    }
}
