package com.oculifelis.prismaticanomaly.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public final class SpearArmPose implements IClientItemExtensions {
    public static final EnumProxy<HumanoidModel.ArmPose> PROXY =
            new EnumProxy<>(HumanoidModel.ArmPose.class, false, (IArmPoseTransformer) SpearArmPose::charge);

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (entity.isUsingItem() && entity.getUsedItemHand() == hand && !entity.isShiftKeyDown()) return PROXY.getValue();
        return null;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                            float partialTick, float equipProgress, float swingProgress) {
        boolean charging = player.isUsingItem() && player.getUseItem() == stack && !player.isShiftKeyDown();
        if (!charging && (player.isUsingItem() || swingProgress <= 0)) return false;
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float thrust = charging ? Math.min(1, (player.getTicksUsingItem() + partialTick) / 10F)
                : Mth.sin(Mth.PI * Mth.sqrt(swingProgress));
        pose.translate(side * (0.55 - 0.13 * thrust), -0.54 - equipProgress * 0.60, -0.68 - 0.31 * thrust);
        pose.mulPose(Axis.YP.rotationDegrees(side * (16 - 10 * thrust)));
        pose.mulPose(Axis.XP.rotationDegrees(-47 - 40 * thrust));
        return true;
    }

    private static void charge(HumanoidModel<?> model, LivingEntity entity, HumanoidArm side) {
        var arm = side == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        float ready = Math.min(1, entity.getTicksUsingItem() / 10F);
        arm.xRot = -0.57F - 0.77F * ready + model.head.xRot * 0.32F;
        arm.yRot = model.head.yRot * 0.65F + (side == HumanoidArm.RIGHT ? -0.15F : 0.15F);
        arm.zRot = 0;
    }
}
