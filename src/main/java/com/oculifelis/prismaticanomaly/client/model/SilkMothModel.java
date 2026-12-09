package com.oculifelis.prismaticanomaly.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

public final class SilkMothModel {
    private final ModelPart root = layer().bakeRoot();
    private final ModelPart rightForewing = root.getChild("right_forewing");
    private final ModelPart leftForewing = root.getChild("left_forewing");
    private final ModelPart rightHindwing = root.getChild("right_hindwing");
    private final ModelPart leftHindwing = root.getChild("left_hindwing");

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("thorax", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1, -1, -1, 2, 2, 2), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(8, 0)
                .addBox(-1, -0.5F, -1, 2, 1, 1), PartPose.offset(0, 0.2F, -1));
        root.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(0, 4)
                .addBox(-0.5F, -0.5F, 0, 1, 1, 3), PartPose.offsetAndRotation(0, 0.2F, 1, -0.2F, 0, 0));
        root.addOrReplaceChild("right_antenna", CubeListBuilder.create().texOffs(16, 0)
                .addBox(0, -3, -1, 0, 3, 2), PartPose.offsetAndRotation(-0.5F, -0.2F, -1.5F, 0.6F, 0.35F, 0));
        root.addOrReplaceChild("left_antenna", CubeListBuilder.create().texOffs(16, 0).mirror()
                .addBox(0, -3, -1, 0, 3, 2), PartPose.offsetAndRotation(0.5F, -0.2F, -1.5F, 0.6F, -0.35F, 0));
        root.addOrReplaceChild("right_forewing", CubeListBuilder.create().texOffs(0, 8)
                .addBox(-6, 0, -2, 6, 0, 5), PartPose.offsetAndRotation(-1, -1, -0.5F, 0, -0.15F, 0));
        root.addOrReplaceChild("left_forewing", CubeListBuilder.create().texOffs(0, 8).mirror()
                .addBox(0, 0, -2, 6, 0, 5), PartPose.offsetAndRotation(1, -1, -0.5F, 0, 0.15F, 0));
        root.addOrReplaceChild("right_hindwing", CubeListBuilder.create().texOffs(0, 14)
                .addBox(-5, 0, -0.5F, 5, 0, 4), PartPose.offsetAndRotation(-1, -0.7F, 0.5F, 0, 0.6F, 0));
        root.addOrReplaceChild("left_hindwing", CubeListBuilder.create().texOffs(0, 14).mirror()
                .addBox(0, 0, -0.5F, 5, 0, 4), PartPose.offsetAndRotation(1, -0.7F, 0.5F, 0, -0.6F, 0));
        return LayerDefinition.create(mesh, 32, 32);
    }

    public void render(PoseStack pose, MultiBufferSource buffers, RenderType bodyType, RenderType glowType,
                       float time, int rgb, int light) {
        float flap = -0.15F + 1.45F * (0.5F + 0.5F * Mth.sin(time * 1.7F));
        float trailing = -0.10F + 1.25F * (0.5F + 0.5F * Mth.sin(time * 1.7F - 0.45F));
        rightForewing.zRot = flap;
        leftForewing.zRot = -flap;
        rightHindwing.zRot = trailing;
        leftHindwing.zRot = -trailing;
        root.getChild("right_antenna").xRot = 0.6F + 0.08F * Mth.sin(time * 0.35F);
        root.getChild("left_antenna").xRot = root.getChild("right_antenna").xRot;
        pose.pushPose();
        pose.translate(0, 0.015 * Mth.sin(time * 1.7F + Mth.PI), 0);
        pose.scale(0.4F, -0.4F, 0.4F);
        var body = buffers.getBuffer(bodyType);
        for (var name : new String[]{"thorax", "head", "abdomen", "left_antenna", "right_antenna"}) {
            root.getChild(name).render(pose, body, light, OverlayTexture.NO_OVERLAY, 0xFF000000 | rgb);
        }
        for (ModelPart wing : new ModelPart[]{rightForewing, leftForewing, rightHindwing, leftHindwing}) {
            wing.render(pose, body, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFF000000 | rgb);
        }
        var glow = buffers.getBuffer(glowType);
        for (ModelPart wing : new ModelPart[]{rightForewing, leftForewing, rightHindwing, leftHindwing}) {
            wing.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0x55000000 | rgb);
        }
        pose.popPose();
    }
}
