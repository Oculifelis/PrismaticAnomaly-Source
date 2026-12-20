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
        super(context, new com.oculifelis.prismaticanomaly.client.model.PosedHumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER),
                RefractedSentinelRenderer::poseMove), 0.65F);
        addLayer(new RefractedSentinelArmorLayer(this));
        addLayer(new SentinelGreatswordLayer(this));
    }

    /**
     * The cleave: both hands take the sword up over the head with the body leaning back (the wind-up the player can read),
     * then bring it down and across as the body folds forward on CLEAVE_HIT, follow through low and come back up. The
     * aegis: the arms draw back, then thrust out flat on AEGIS_RAISE as the barrier stands, and hold a moment.
     */
    private static void poseMove(com.oculifelis.prismaticanomaly.client.model.PosedHumanoidModel<RefractedSentinelEntity> m,
            RefractedSentinelEntity mob, float pt) {
        int kind = mob.shownMove();
        float a = mob.shownAge(pt);
        if (kind == RefractedSentinelEntity.MOVE_CLEAVE) {
            int h = RefractedSentinelEntity.CLEAVE_HIT;
            if (a < 0 || a >= h + 10) return;
            float w = key(a, 0, 0, 2, 1, h + 6, 1, h + 10, 0);
            float arms = key(a, 0, 0, h - 2, -3.0F, h, -0.55F, h + 3, -0.35F, h + 10, 0);
            m.rightArm.xRot = mix(m.rightArm.xRot, arms, w);
            m.leftArm.xRot = mix(m.leftArm.xRot, arms, w);
            m.rightArm.yRot = mix(m.rightArm.yRot, key(a, 0, 0, h - 2, -0.2F, h, 0.35F, h + 10, 0), w);
            m.leftArm.yRot = mix(m.leftArm.yRot, key(a, 0, 0, h - 2, 0.2F, h, 0.55F, h + 10, 0), w);
            m.rightArm.zRot = mix(m.rightArm.zRot, key(a, 0, 0, h - 2, 0.25F, h, -0.1F, h + 10, 0), w);
            m.leftArm.zRot = mix(m.leftArm.zRot, key(a, 0, 0, h - 2, -0.25F, h, 0.1F, h + 10, 0), w);
            m.body.xRot = mix(m.body.xRot, key(a, 0, 0, h - 2, -0.12F, h, 0.32F, h + 3, 0.28F, h + 10, 0), w);
            m.body.yRot = mix(m.body.yRot, key(a, 0, 0, h - 2, 0.15F, h, -0.3F, h + 10, 0), w);
            m.head.xRot += key(a, 0, 0, h - 2, -0.15F, h, 0.2F, h + 10, 0);
        } else if (kind == RefractedSentinelEntity.MOVE_AEGIS) {
            int h = RefractedSentinelEntity.AEGIS_RAISE;
            if (a < 0 || a >= h + 8) return;
            float w = key(a, 0, 0, 2, 1, h + 4, 1, h + 8, 0);
            float arms = key(a, 0, 0, h - 2, 0.45F, h, -1.6F, h + 4, -1.45F, h + 8, 0);
            m.rightArm.xRot = mix(m.rightArm.xRot, arms, w);
            m.leftArm.xRot = mix(m.leftArm.xRot, arms, w);
            m.rightArm.zRot = mix(m.rightArm.zRot, key(a, 0, 0, h - 2, 0.3F, h, -0.15F, h + 8, 0), w);
            m.leftArm.zRot = mix(m.leftArm.zRot, key(a, 0, 0, h - 2, -0.3F, h, 0.15F, h + 8, 0), w);
            m.body.xRot = mix(m.body.xRot, key(a, 0, 0, h - 2, -0.1F, h, 0.2F, h + 8, 0), w);
        }
    }

    private static float key(float t, float... kv) {
        return com.oculifelis.prismaticanomaly.client.model.PosedHumanoidModel.key(t, kv);
    }

    private static float mix(float from, float to, float w) {
        return com.oculifelis.prismaticanomaly.client.model.PosedHumanoidModel.mix(from, to, w);
    }

    /** Light gathering over the raised hands through the cleave's wind-up. */
    @Override
    public void render(RefractedSentinelEntity mob, float yaw, float pt, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        super.render(mob, yaw, pt, pose, buffers, light);
        if (mob.shownMove() != RefractedSentinelEntity.MOVE_CLEAVE || mob.isInvisible() || mob.deathTime > 0) return;
        float a = mob.shownAge(pt);
        int h = RefractedSentinelEntity.CLEAVE_HIT;
        if (a < 0 || a > h + 1) return;
        float grow = key(a, 0, 0.05F, h - 1, 0.45F, h, 0.6F, h + 1, 0);
        double by = Math.toRadians(net.minecraft.util.Mth.rotLerp(pt, mob.yBodyRotO, mob.yBodyRot));
        double up = 1.18 * (1.5 + 1.0 * key(a, 0, 0, h - 2, 1, h, 0.2F));
        double fwd = 0.2 + 0.6 * key(a, 0, 0, h - 2, 0, h, 1);
        pose.pushPose();
        pose.translate(-Math.sin(by) * fwd, up, Math.cos(by) * fwd);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        int c = PrismaticLightGeometry.SPECTRUM[((int) (a / 2)) % PrismaticLightGeometry.SPECTRUM.length];
        PrismaticLightGeometry.glow(pose, buffers, grow, c, 0.7F);
        PrismaticLightGeometry.glow(pose, buffers, grow * 0.4F, 0xFFFFFF, 0.8F);
        pose.popPose();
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
