package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.model.RefractedSentinelArmorModel;
import com.oculifelis.prismaticanomaly.entity.mob.RefractedSentinelEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** The sentinel's crystal-spiked plate, drawn as real boxes over its body, with the crystals and visor lit. */
public class RefractedSentinelArmorLayer extends RenderLayer<RefractedSentinelEntity, HumanoidModel<RefractedSentinelEntity>> {
    private static final ResourceLocation TEX = PrismaticAnomalyMod.id("textures/entity/refracted_sentinel_armor.png");
    private static final ResourceLocation GLOW = PrismaticAnomalyMod.id("textures/entity/refracted_sentinel_armor_glow.png");
    private final HumanoidModel<RefractedSentinelEntity> armor;

    public RefractedSentinelArmorLayer(RenderLayerParent<RefractedSentinelEntity, HumanoidModel<RefractedSentinelEntity>> parent) {
        super(parent);
        this.armor = new HumanoidModel<>(RefractedSentinelArmorModel.createLayer().bakeRoot());
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, RefractedSentinelEntity entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) return;
        getParentModel().copyPropertiesTo(armor);
        armor.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEX)), packedLight,
                OverlayTexture.NO_OVERLAY);
        armor.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)), 0xF000F0, OverlayTexture.NO_OVERLAY);
    }
}
