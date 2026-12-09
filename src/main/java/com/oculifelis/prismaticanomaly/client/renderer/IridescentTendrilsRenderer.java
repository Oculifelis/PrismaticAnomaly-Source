package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.entity.spell.IridescentTendrilsEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class IridescentTendrilsRenderer extends EntityRenderer<IridescentTendrilsEntity> {
    public IridescentTendrilsRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(IridescentTendrilsEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        int rel = entity.getReleaseTick();
        float tail = rel < 0 ? 0.0F : PrismaticFxHelper.clamp01((t - rel) / IridescentTendrilsEntity.FADE_TICKS);
        float extend = PrismaticFxHelper.easeOutCubic(t / 12.0F) * (1.0F - tail * tail);
        float fade = PrismaticFxHelper.clamp01(t / 8.0F) * (1.0F - tail);
        float hue = t * 0.012F;

        if (entity.tickCount == 1) {
            PrismaticCameraShake.trigger(0.45F, 5);
        }
        poseStack.pushPose();

        // Follow the caster's smoothed eye and view, not the entity's per-tick copy, so nothing jitters.
        Vec3 originWorld = entity.getPosition(partialTick);
        float yawDeg = entity.getYRot(), pitchDeg = entity.getXRot();
        if (entity.level().getEntity(entity.getOwnerId()) instanceof LivingEntity owner) {
            Vec3 eye = owner.getEyePosition(partialTick);
            Vec3 smooth = new Vec3(eye.x, eye.y - 0.25, eye.z);
            poseStack.translate(smooth.x - originWorld.x, smooth.y - originWorld.y, smooth.z - originWorld.z);
            originWorld = smooth;
            yawDeg = owner.getViewYRot(partialTick);
            pitchDeg = owner.getViewXRot(partialTick);
        }
        float yawRad = (float) Math.toRadians(-yawDeg);
        float pitchRad = (float) Math.toRadians(pitchDeg);
        Vec3 forward = new Vec3(
                Math.sin(yawRad) * Math.cos(pitchRad),
                -Math.sin(pitchRad),
                Math.cos(yawRad) * Math.cos(pitchRad)
        ).normalize();
        Vec3 worldUp = new Vec3(0, 1, 0);
        Vec3 right = forward.cross(worldUp);
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(forward).normalize();

        // Collect all live locked targets (in local space relative to originWorld)
        List<Vec3> lockedTargetOffsets = new ArrayList<>();
        for (int k = 0; k < 3; k++) {
            int tid = entity.getTargetId(k);
            if (tid >= 0) {
                Entity target = entity.level().getEntity(tid);
                if (target != null && target.isAlive()) {
                    Vec3 targetCenter = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.55, 0);
                    lockedTargetOffsets.add(targetCenter.subtract(originWorld));
                }
            }
        }

        // Each tendril opens its own aperture around the caster.
        Vec3 bodyForward = Vec3.directionFromRotation(0, yawDeg);
        Vec3 bodyRight = bodyForward.cross(worldUp);
        if (fade <= 0.0F) {
            poseStack.popPose();
            return;
        }
        int count = 6;
        for (int i = 0; i < count; i++) {
            double ringAng = (i * Math.PI * 2.0 / count) + Math.PI / 6.0;
            Vec3 outward = bodyRight.scale(Math.cos(ringAng)).add(bodyForward.scale(Math.sin(ringAng)));
            Vec3 rootOffset = outward.scale(0.92).add(0, -0.28 - (i % 2) * 0.26, 0);
            float tendrilHue = hue + i / (float) count;
            int rim = PrismaticFxHelper.rainbowRgb(tendrilHue);
            float circleYaw = (float) Math.toDegrees(Math.atan2(outward.x, outward.z));
            poseStack.pushPose();
            poseStack.translate(rootOffset.x, rootOffset.y, rootOffset.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(circleYaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 6.0F + i * 30.0F));
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.28F * fade, 0.026F * fade, 16, 5, rim, 0.88F * fade);
            for (int rune = 0; rune < 4; rune++) {
                poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
                poseStack.pushPose();
                poseStack.translate(0, 0, 0.31F * fade);
                PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.038F * fade, 0.03F * fade, 0.057F * fade, rim, 0.9F * fade);
                poseStack.popPose();
            }
            poseStack.popPose();

            Vec3 endPoint;
            if (!lockedTargetOffsets.isEmpty()) {
                // Contort directly toward assigned target, coiling around its body!
                Vec3 tgt = lockedTargetOffsets.get(i % lockedTargetOffsets.size());
                double coilAng = t * 0.25 + i * 2.1;
                Vec3 gripOffset = new Vec3(Math.cos(coilAng) * 0.42, Math.sin(coilAng * 0.8) * 0.35, Math.sin(coilAng) * 0.42);
                endPoint = rootOffset.lerp(tgt.add(gripOffset), extend);
            } else {
                // Open-air organic writhing reach
                double swayX = Math.sin(t * 0.16 + i * 1.4) * 2.8 + Math.cos(ringAng) * 2.4;
                double swayY = Math.cos(t * 0.14 + i * 1.1) * 1.9 + Math.sin(ringAng) * 1.8;
                endPoint = rootOffset.lerp(forward.scale(entity.getLength()).add(right.scale(swayX)).add(up.scale(swayY)), extend);
            }

            // Build dramatic arched Cubic Bezier control points (p1 flares outward, p2 hooks inward toward target!)
            double dist = endPoint.distanceTo(rootOffset);
            Vec3 flareDir = right.scale(Math.cos(ringAng)).add(up.scale(Math.sin(ringAng)));
            Vec3 p1 = rootOffset.add(outward.scale(Math.min(dist * 0.65, 2.4)))
                    .add(worldUp.scale(Math.min(dist * 0.18, 0.6)));
            Vec3 p2 = endPoint.subtract(forward.scale(dist * 0.22))
                    .add(flareDir.scale(-0.75 + Math.cos(t * 0.21 + i * 1.3) * 0.65));

            PrismaticFxHelper.renderModeledTentacleBezier(
                    poseStack, buffer,
                    rootOffset, p1, p2, endPoint,
                    0.22F * fade, 0.03F * fade,
                    t + i * 2.3F, tendrilHue,
                    packedLight
            );
        }
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(IridescentTendrilsEntity entity) {
        return PrismaticFxHelper.TENTACLE_SKIN_TEXTURE;
    }
}
