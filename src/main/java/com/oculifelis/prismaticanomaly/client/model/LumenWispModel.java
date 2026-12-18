package com.oculifelis.prismaticanomaly.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * The Lumen Wisp's cut core and its three sparks, one pixel per 1/16 block. Model space is y down with the ground at
 * y = 24, like a vanilla entity model. The flame round the core is drawn by the renderer as a camera-facing ribbon.
 */
public final class LumenWispModel {
    /** One idle loop, in seconds. */
    public static final float LOOP = 2.4F;
    /** Height of the body joint above the ground, in pixels. */
    public static final float BODY_Y = 8.0F;
    private static final float SPARK_R = 6.0F;

    private final ModelPart root = layer().bakeRoot();
    private final ModelPart body = root.getChild("body");
    private final ModelPart core = body.getChild("core");
    private final ModelPart[] sparks = {body.getChild("spark0"), body.getChild("spark1"), body.getChild("spark2")};

    private static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0, 24 - BODY_Y, 0));
        // a stepped cut gem: point, crown, girdle, pavilion, point
        body.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-0.5F, 3, -0.5F, 1, 1, 1)
                .texOffs(43, 0).addBox(-1, 2, -1, 2, 1, 2)
                .texOffs(17, 0).addBox(-1.5F, 0, -1.5F, 3, 2, 3)
                .texOffs(0, 0).addBox(-2, -1, -2, 4, 1, 4)
                .texOffs(30, 0).addBox(-1.5F, -3, -1.5F, 3, 2, 3)
                .texOffs(57, 0).addBox(-0.5F, -4, -0.5F, 1, 1, 1),
                PartPose.rotation(0, Mth.PI / 4, 0));
        int[] u = {62, 67, 72};
        for (int k = 0; k < 3; k++) {
            body.addOrReplaceChild("spark" + k, CubeListBuilder.create().texOffs(u[k], 0)
                    .addBox(-0.5F, -0.5F, -0.5F, 1, 1, 1), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 16);
    }

    /** Pose the idle loop. seconds: entity age in seconds; phase: a per-entity offset so wisps never move in step. */
    public void pose(float seconds, float phase) {
        float a = Mth.TWO_PI * seconds / LOOP + phase;
        body.y = 24 - BODY_Y - Mth.sin(a);
        core.yRot = Mth.PI / 4 + a;
        for (int k = 0; k < 3; k++) {
            float b = a + k * Mth.TWO_PI / 3;
            ModelPart s = sparks[k];
            s.x = SPARK_R * Mth.sin(b);
            s.z = SPARK_R * Mth.cos(b);
            s.y = -1.5F * Mth.sin(2 * a + k);
        }
    }

    /** Body y of the current pose, in pixels above the ground. */
    public float bodyHeight() {
        return 24 - body.y;
    }

    public void render(PoseStack pose, VertexConsumer buffer, int light, int argb) {
        root.render(pose, buffer, light, OverlayTexture.NO_OVERLAY, argb);
    }
}
