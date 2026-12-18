package com.oculifelis.prismaticanomaly.client.model;

import java.util.EnumSet;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;

/** Refracted Sentinel's crystal-spiked plate. Built by tools/retexture/sentinel_armor.py; edit that, not this. */
public final class RefractedSentinelArmorModel {
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.7F))
                .texOffs(32, 0).addBox(-4.0F, -5.3F, -5.6F, 8.0F, 1.0F, 1.0F)
                .texOffs(64, 0).addBox(4.15F, -4.2F, -4.9F, 1.0F, 4.0F, 5.0F)
                .texOffs(64, 0).addBox(-5.15F, -4.2F, -4.9F, 1.0F, 4.0F, 5.0F)
                .texOffs(76, 0).addBox(4.2F, -6.6F, -1.6F, 2.0F, 2.0F, 3.0F)
                .texOffs(76, 0).addBox(-6.2F, -6.6F, -1.6F, 2.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        head.addOrReplaceChild("bevor_2", CubeListBuilder.create()
                .texOffs(50, 0).addBox(-3.0F, 0.0F, -0.5F, 6.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -2.6F, -4.6F, -0.2094F, 0.0F, -0.0F));
        head.addOrReplaceChild("horn0_7", CubeListBuilder.create()
                .texOffs(86, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(5.6F, -5.6F, 0.0F, -0.0F, 0.0F, 0.6109F));
        head.addOrReplaceChild("horn0_8", CubeListBuilder.create()
                .texOffs(86, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(-5.6F, -5.6F, 0.0F, -0.0F, 0.0F, -0.6109F));
        head.addOrReplaceChild("horn1_9", CubeListBuilder.create()
                .texOffs(94, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(7.3207F, -8.0575F, 0.0F, -0.0F, 0.0F, 0.2618F));
        head.addOrReplaceChild("horn1_10", CubeListBuilder.create()
                .texOffs(94, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(-7.3207F, -8.0575F, 0.0F, -0.0F, 0.0F, -0.2618F));
        head.addOrReplaceChild("horn2_11", CubeListBuilder.create()
                .texOffs(102, 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(8.0972F, -10.9552F, 0.0F, -0.0F, 0.0F, -0.0873F));
        head.addOrReplaceChild("horn2_12", CubeListBuilder.create()
                .texOffs(102, 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(-8.0972F, -10.9552F, 0.0F, -0.0F, 0.0F, 0.0873F));
        head.addOrReplaceChild("horn3_13", CubeListBuilder.create()
                .texOffs(106, 0).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(7.8357F, -13.9438F, 0.0F, -0.0F, 0.0F, -0.4363F));
        head.addOrReplaceChild("horn3_14", CubeListBuilder.create()
                .texOffs(106, 0).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(-7.8357F, -13.9438F, 0.0F, -0.0F, 0.0F, 0.4363F));
        head.addOrReplaceChild("crown_15", CubeListBuilder.create()
                .texOffs(110, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -8.4F, -2.5F, 0.2618F, 0.0F, -0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.8F))
                .texOffs(88, 16).addBox(-4.0F, 10.0F, -2.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.95F))
                .texOffs(30, 32).addBox(-3.0F, 2.0F, 2.6F, 6.0F, 4.0F, 1.0F, new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("breast_17", CubeListBuilder.create()
                .texOffs(24, 16).addBox(-4.0F, -6.0F, -0.5F, 8.0F, 6.0F, 1.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, 6.0F, -3.1F, 0.1396F, 0.0F, -0.0F));
        body.addOrReplaceChild("lame1_18", CubeListBuilder.create()
                .texOffs(42, 16).addBox(-4.0F, 0.0F, -0.5F, 8.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 6.4F, -2.9F, 0.0698F, 0.0F, -0.0F));
        body.addOrReplaceChild("lame2_19", CubeListBuilder.create()
                .texOffs(60, 16).addBox(-3.0F, 0.0F, -0.5F, 6.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 8.1F, -2.75F, 0.0349F, 0.0F, -0.0F));
        body.addOrReplaceChild("gem_set_20", CubeListBuilder.create()
                .texOffs(74, 16).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 2.9F, -4.0F, -0.0F, 0.0F, -0.7854F));
        body.addOrReplaceChild("gem_21", CubeListBuilder.create()
                .texOffs(82, 16).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 2.9F, -4.4F, -0.0F, 0.0F, -0.7854F));
        body.addOrReplaceChild("tasset_b_25", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4.0F, -0.25F, -0.5F, 8.0F, 5.0F, 1.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(0.0F, 12.25F, 2.7F, 0.2094F, 0.0F, -0.0F));
        body.addOrReplaceChild("tasset_s_26", CubeListBuilder.create()
                .texOffs(18, 32).addBox(-0.5F, 0.0F, -2.5F, 1.0F, 5.0F, 5.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(4.8F, 12.5F, 0.0F, -0.0F, 0.0F, -0.384F));
        body.addOrReplaceChild("tasset_s_27", CubeListBuilder.create()
                .texOffs(18, 32).addBox(-0.5F, 0.0F, -2.5F, 1.0F, 5.0F, 5.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(-4.8F, 12.5F, 0.0F, -0.0F, 0.0F, 0.384F));
        body.addOrReplaceChild("shard_c_29", CubeListBuilder.create()
                .texOffs(44, 32).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 4.5F, 3.9F, -0.4887F, 0.0F, -0.0F));
        body.addOrReplaceChild("shard_s_30", CubeListBuilder.create()
                .texOffs(52, 32).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(2.6F, 4.5F, 3.9F, -0.0F, 0.0F, 0.384F));
        body.addOrReplaceChild("shard_s_31", CubeListBuilder.create()
                .texOffs(52, 32).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(-2.6F, 4.5F, 3.9F, -0.0F, 0.0F, -0.384F));
        PartDefinition right_arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(60, 32).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.45F))
                .texOffs(70, 43).addBox(-3.0F, 5.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.6F))
                .texOffs(86, 43).addBox(-4.0F, 4.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(110, 43).addBox(-6.4F, 4.5F, 0.0F, 3.0F, 6.0F, 0.0F, EnumSet.of(Direction.NORTH)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        right_arm.addOrReplaceChild("pauldron_35", CubeListBuilder.create()
                .texOffs(76, 32).addBox(-6.0F, 0.0F, -3.5F, 6.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(2.0F, -3.2F, 0.0F, -0.0F, 0.0F, -0.1745F));
        right_arm.addOrReplaceChild("plame1_37", CubeListBuilder.create()
                .texOffs(102, 32).addBox(-6.0F, 0.0F, -3.5F, 6.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(1.5F, 0.0F, 0.0F, -0.0F, 0.0F, -0.3142F));
        right_arm.addOrReplaceChild("plame2_39", CubeListBuilder.create()
                .texOffs(0, 43).addBox(-6.0F, 0.0F, -3.25F, 6.0F, 1.0F, 7.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(1.5F, 1.1F, 0.0F, -0.0F, 0.0F, -0.4712F));
        right_arm.addOrReplaceChild("plame3_41", CubeListBuilder.create()
                .texOffs(26, 43).addBox(-6.0F, 0.0F, -3.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(1.5F, 2.1F, 0.0F, -0.0F, 0.0F, -0.6283F));
        right_arm.addOrReplaceChild("pspike0_43", CubeListBuilder.create()
                .texOffs(50, 43).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(-1.6F, -2.3F, -0.4F, -0.0F, 0.0F, -0.384F));
        right_arm.addOrReplaceChild("pspike1_45", CubeListBuilder.create()
                .texOffs(58, 43).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-2.7238F, -5.0816F, -0.4F, -0.0F, 0.0F, -0.1396F));
        right_arm.addOrReplaceChild("pspike_b0_47", CubeListBuilder.create()
                .texOffs(62, 43).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-0.2F, -2.6F, 2.2F, -0.3491F, 0.0F, -0.2094F));
        right_arm.addOrReplaceChild("pspike_f0_49", CubeListBuilder.create()
                .texOffs(66, 43).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-0.2F, -2.6F, -2.6F, 0.3491F, 0.0F, -0.2094F));
        PartDefinition left_arm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(60, 32).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.45F))
                .texOffs(70, 43).addBox(-1.0F, 5.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.6F))
                .texOffs(86, 43).addBox(-2.0F, 4.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(110, 43).addBox(3.4F, 4.5F, 0.0F, 3.0F, 6.0F, 0.0F, EnumSet.of(Direction.NORTH)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        left_arm.addOrReplaceChild("pauldron_34", CubeListBuilder.create()
                .texOffs(76, 32).addBox(0.0F, 0.0F, -3.5F, 6.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(-2.0F, -3.2F, 0.0F, -0.0F, 0.0F, 0.1745F));
        left_arm.addOrReplaceChild("plame1_36", CubeListBuilder.create()
                .texOffs(102, 32).addBox(0.0F, 0.0F, -3.5F, 6.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(-1.5F, 0.0F, 0.0F, -0.0F, 0.0F, 0.3142F));
        left_arm.addOrReplaceChild("plame2_38", CubeListBuilder.create()
                .texOffs(0, 43).addBox(0.0F, 0.0F, -3.25F, 6.0F, 1.0F, 7.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(-1.5F, 1.1F, 0.0F, -0.0F, 0.0F, 0.4712F));
        left_arm.addOrReplaceChild("plame3_40", CubeListBuilder.create()
                .texOffs(26, 43).addBox(0.0F, 0.0F, -3.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(-1.5F, 2.1F, 0.0F, -0.0F, 0.0F, 0.6283F));
        left_arm.addOrReplaceChild("pspike0_42", CubeListBuilder.create()
                .texOffs(50, 43).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(1.6F, -2.3F, -0.4F, -0.0F, 0.0F, 0.384F));
        left_arm.addOrReplaceChild("pspike1_44", CubeListBuilder.create()
                .texOffs(58, 43).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(2.7238F, -5.0816F, -0.4F, -0.0F, 0.0F, 0.1396F));
        left_arm.addOrReplaceChild("pspike_b0_46", CubeListBuilder.create()
                .texOffs(62, 43).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.2F, -2.6F, 2.2F, -0.3491F, 0.0F, 0.2094F));
        left_arm.addOrReplaceChild("pspike_f0_48", CubeListBuilder.create()
                .texOffs(66, 43).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.2F, -2.6F, -2.6F, 0.3491F, 0.0F, 0.2094F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.44F))
                .texOffs(16, 52).addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.59F))
                .texOffs(32, 52).addBox(-3.0F, 4.95F, -3.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.06F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        right_leg.addOrReplaceChild("tasset_f_24", CubeListBuilder.create()
                .texOffs(112, 16).addBox(-2.0F, -1.25F, -0.5F, 4.0F, 5.0F, 1.0F, new CubeDeformation(-0.31F)),
                PartPose.offsetAndRotation(-0.35F, 0.25F, -2.7F, -0.2094F, 0.0F, -0.0F));
        right_leg.addOrReplaceChild("knee_63", CubeListBuilder.create()
                .texOffs(56, 52).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.06F)),
                PartPose.offsetAndRotation(0.0F, 6.1F, -3.15F, 0.1745F, 0.0F, -0.0F));
        right_leg.addOrReplaceChild("knee_gem_65", CubeListBuilder.create()
                .texOffs(64, 52).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(0.0F, 6.1F, -3.75F, -0.0F, 0.0F, 0.7854F));
        right_leg.addOrReplaceChild("sabaton_67", CubeListBuilder.create()
                .texOffs(70, 52).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F, new CubeDeformation(-0.06F)),
                PartPose.offsetAndRotation(0.0F, 12.6F, -3.2F, 0.1396F, 0.0F, -0.0F));
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.5F))
                .texOffs(16, 52).addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.65F))
                .texOffs(32, 52).addBox(-3.0F, 4.95F, -3.0F, 6.0F, 1.0F, 6.0F),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        left_leg.addOrReplaceChild("tasset_f_23", CubeListBuilder.create()
                .texOffs(112, 16).addBox(-2.0F, -1.25F, -0.5F, 4.0F, 5.0F, 1.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(0.35F, 0.25F, -2.7F, -0.2094F, 0.0F, -0.0F));
        left_leg.addOrReplaceChild("knee_62", CubeListBuilder.create()
                .texOffs(56, 52).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 6.1F, -3.15F, 0.1745F, 0.0F, -0.0F));
        left_leg.addOrReplaceChild("knee_gem_64", CubeListBuilder.create()
                .texOffs(64, 52).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, 6.1F, -3.75F, -0.0F, 0.0F, -0.7854F));
        left_leg.addOrReplaceChild("sabaton_66", CubeListBuilder.create()
                .texOffs(70, 52).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 12.6F, -3.2F, 0.1396F, 0.0F, -0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private RefractedSentinelArmorModel() {}
}
