package com.oculifelis.prismaticanomaly.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.renderer.SpectrumLongbowRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import org.joml.Vector3f;

/**
 * The third-person pose for a drawn Spectrum Longbow. The bow arm is held out like the vanilla bow pose; the other arm
 * is aimed from its shoulder straight at the string's nock, so its hand pulls the string at every draw stage.
 * Added to {@link HumanoidModel.ArmPose} through META-INF/enumextensions.json.
 */
public final class LongbowArmPose {
    public static final EnumProxy<HumanoidModel.ArmPose> PROXY = new EnumProxy<>(
            HumanoidModel.ArmPose.class, true, (IArmPoseTransformer) LongbowArmPose::apply);

    public static HumanoidModel.ArmPose get() {
        return PROXY.getValue();
    }

    /** {@code bowSide} is the arm holding the bow. */
    private static void apply(HumanoidModel<?> model, LivingEntity entity, HumanoidArm bowSide) {
        boolean right = bowSide == HumanoidArm.RIGHT;
        ModelPart bowArm = right ? model.rightArm : model.leftArm;
        ModelPart pullArm = right ? model.leftArm : model.rightArm;
        float i = right ? 1.0F : -1.0F;
        // the vanilla bow pose first, so the result is never worse than vanilla's
        bowArm.yRot = i * -0.1F + model.head.yRot;
        pullArm.yRot = i * 0.5F + model.head.yRot;
        bowArm.xRot = -Mth.HALF_PI + model.head.xRot;
        pullArm.xRot = -Mth.HALF_PI + model.head.xRot;
        bowArm.zRot = 0.0F;
        pullArm.zRot = 0.0F;

        ItemStack stack = entity.getUseItem();
        float[] nock = SpectrumLongbowRenderer.nock(stack, entity);
        if (nock == null) {
            return;
        }
        // the nock in model space: the bow arm, the held-item offset (ItemInHandLayer), then the item's display transform
        BakedModel item = Minecraft.getInstance().getItemRenderer().getItemModelShaper().getItemModel(stack);
        PoseStack pose = new PoseStack();
        bowArm.translateAndRotate(pose);
        pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.translate(i / 16.0F, 0.125F, -0.625F);
        item.applyTransform(right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, pose, !right);
        Vector3f at = pose.last().pose().transformPosition(nock[0] / 16.0F - 0.5F, nock[1] / 16.0F - 0.5F, nock[2] / 16.0F - 0.5F, new Vector3f());

        // aim the pulling arm's length (its local +y, shoulder to hand) at the nock; ModelPart turns Z, then Y, then X
        Vector3f d = at.sub(pullArm.x / 16.0F, pullArm.y / 16.0F, pullArm.z / 16.0F);
        if (d.lengthSquared() < 1.0E-6F) {
            return;
        }
        d.normalize();
        pullArm.xRot = -(float) Math.acos(Mth.clamp(d.y, -1.0F, 1.0F));
        pullArm.yRot = (float) Mth.atan2(-d.x, -d.z);
    }

    private LongbowArmPose() {}
}
