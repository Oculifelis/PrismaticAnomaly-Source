package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.model.RefractedSentinelArmorModel;
import com.oculifelis.prismaticanomaly.entity.mob.RefractedSentinelEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The sentinel's crystal-spiked plate, drawn as real boxes over its body, with the crystals and visor lit, and the gold
 * halo that turns over its head. The halo rides the head, so it follows the head's turn and nod and the fall on death,
 * and sits above the horn tips instead of cutting through the horns.
 */
public class RefractedSentinelArmorLayer extends RenderLayer<RefractedSentinelEntity, HumanoidModel<RefractedSentinelEntity>> {
    private static final ResourceLocation TEX = PrismaticAnomalyMod.id("textures/entity/refracted_sentinel_armor.png");
    private static final ResourceLocation GLOW = PrismaticAnomalyMod.id("textures/entity/refracted_sentinel_armor_glow.png");
    /** Halo centre above the head pivot, in model pixels: the horn tips reach 15.8, the tube is 0.6 thick. */
    private static final float HALO_HEIGHT = 17.5F;
    /** Sizes in model blocks; the renderer scales the model by 1.18, so these match the old 0.55 and 0.045 in world. */
    private static final float HALO_RADIUS = 0.466F;
    private static final float HALO_TUBE = 0.038F;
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

        poseStack.pushPose();
        armor.head.translateAndRotate(poseStack);
        poseStack.translate(0.0F, -HALO_HEIGHT / 16.0F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 3.5F));
        PrismaticFxHelper.render3DTorusRing(poseStack, buffer, HALO_RADIUS, HALO_TUBE, 18, 5, PrismaticPalette.ASTRAL_GOLD, 0.90F);
        poseStack.popPose();
    }
}
