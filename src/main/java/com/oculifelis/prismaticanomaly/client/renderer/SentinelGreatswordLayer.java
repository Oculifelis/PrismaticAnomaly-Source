package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.entity.mob.RefractedSentinelEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.phys.Vec3;

/**
 * The sentinel's prismatic greatsword for the cleave: a long blade of light that forms in its hands as they go up, is
 * swung down two-handed, and breaks into light after the follow-through. The blade leaves the fists along the arm and
 * forwards, so it hangs back over the head in the wind-up and points down at the target on the strike.
 */
public class SentinelGreatswordLayer extends RenderLayer<RefractedSentinelEntity, HumanoidModel<RefractedSentinelEntity>> {
    private static final double GRIP = 0.62, LENGTH = 1.75;
    private static final Vec3 AXIS = new Vec3(0, 0.55, -1).normalize();

    public SentinelGreatswordLayer(RenderLayerParent<RefractedSentinelEntity, HumanoidModel<RefractedSentinelEntity>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, RefractedSentinelEntity mob,
                       float limbSwing, float limbSwingAmount, float pt, float ageInTicks, float netHeadYaw, float headPitch) {
        if (mob.isInvisible() || mob.shownMove() != RefractedSentinelEntity.MOVE_CLEAVE) return;
        float a = mob.shownAge(pt);
        int h = RefractedSentinelEntity.CLEAVE_HIT;
        if (a < 0 || a > h + 10) return;
        float form = PrismaticFxHelper.clamp01(a / 4F);
        float gone = PrismaticFxHelper.clamp01((a - (h + 5)) / 5F);
        float alpha = form * (1 - gone);
        if (alpha <= 0.01F) return;
        float flash = Math.max(0, 1 - Math.abs(a - h) / 3F);

        pose.pushPose();
        getParentModel().rightArm.translateAndRotate(pose);
        Vec3 grip = new Vec3(0.06, GRIP, -0.05);
        // the blade grows out from the fists while it forms
        double len = LENGTH * (0.25 + 0.75 * form);
        Vec3 tip = grip.add(AXIS.scale(len));
        Vec3 guard = new Vec3(0.3, 0, 0);
        var out = PrismaticLightGeometry.light(buffers);
        int[] spec = PrismaticLightGeometry.SPECTRUM;
        int edge = spec[((int) (ageInTicks / 2)) % spec.length];
        PrismaticLightGeometry.beam(pose, out, grip, tip, 0.13, edge, 0.45F * alpha + 0.3F * flash);
        PrismaticLightGeometry.beam(pose, out, grip, tip, 0.06, 0xEAF6FF, 0.85F * alpha);
        PrismaticLightGeometry.beam(pose, out, grip.subtract(guard), grip.add(guard), 0.05, 0xFFD86B, 0.9F * alpha);
        PrismaticLightGeometry.beam(pose, out, grip.subtract(AXIS.scale(0.3)), grip, 0.045, 0xFFD86B, 0.8F * alpha);
        // a band of spectrum light running up the blade, so it reads as prism glass rather than a plain beam
        float run = (ageInTicks * 0.12F) % 1F;
        Vec3 b0 = grip.add(AXIS.scale(len * run * 0.8)), b1 = grip.add(AXIS.scale(len * (run * 0.8 + 0.2)));
        PrismaticLightGeometry.beam(pose, out, b0, b1, 0.1, spec[(int) (ageInTicks / 3 + 3) % spec.length], 0.7F * alpha);
        pose.popPose();
    }
}
