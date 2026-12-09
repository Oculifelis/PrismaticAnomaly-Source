package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.RiftJavelinProjectile;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

public class RiftJavelinRenderer extends EntityRenderer<RiftJavelinProjectile> {
    private static final Map<RiftJavelinProjectile, Deque<Vec3>> TRAILS = new WeakHashMap<>();

    public RiftJavelinRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RiftJavelinProjectile entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;

        if (entity.isRiftOpen()) {
            // Torn-open 3D Dimensional Rift Gyroscope + Singularity Sphere + crackling spatial fracture arcs!
            float pulse = 1.0F + 0.16F * (float) Math.sin(t * 0.75F);
            poseStack.pushPose();
            PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, 1.45F * pulse, 9, 16, PrismaticPalette.NEON_VIOLET, 0.52F);
            PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, 0.75F * pulse, 6, 12, 0xFFFFFF, 0.85F);

            // Dual counter-rotating TRUE 3D Torus Rings (zero flat 2D circles!)
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 14.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(72.0F));
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 2.35F * pulse, 0.14F, 24, 6, PrismaticPalette.ELECTRIC_CYAN, 0.92F);
            poseStack.popPose();

            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(-t * 18.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(64.0F));
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 1.85F * pulse, 0.11F, 22, 6, PrismaticPalette.ASTRAL_GOLD, 0.90F);
            poseStack.popPose();
            poseStack.popPose();

            for (int i = 0; i < 4; i++) {
                double a = (i * Math.PI * 0.5) + t * 0.18;
                float rx = (float) Math.cos(a) * 3.0F;
                float rz = (float) Math.sin(a) * 3.0F;
                PrismaticFxHelper.renderLightningBolt(poseStack, buffer, 0, 0, 0, rx, (i % 2 == 0 ? 1.4F : -1.1F), rz,
                        7, 0.45F, 0.08F, entity.getId() + entity.tickCount + i * 13, PrismaticFxHelper.rainbowRgb(t * 0.05F + i * 0.25F), 0.92F);
            }
            return;
        }

        if (entity.tickCount == 1) {
            PrismaticCameraShake.trigger(0.65F, 6);
            PrismaticScreenFx.triggerFlash(PrismaticPalette.NEON_VIOLET, 0.20F, 0.09F);
        }

        Vec3 pos = entity.getPosition(partialTick);
        Deque<Vec3> trail = TRAILS.computeIfAbsent(entity, k -> new ArrayDeque<>());
        if (trail.isEmpty() || trail.peekLast().distanceToSqr(pos) > 0.04) {
            trail.addLast(pos);
            while (trail.size() > 20) trail.pollFirst();
        }

        Vec3 releaseOffset = firstPersonReleaseOffset(entity, t);
        ArrayList<Vec3> visibleTrail = new ArrayList<>(trail);
        if (releaseOffset.lengthSqr() > 1.0E-6 && visibleTrail.size() >= 2) {
            visibleTrail.set(visibleTrail.size() - 1, pos.add(releaseOffset));
        }
        PrismaticFxHelper.renderRibbonTrail(poseStack, buffer, visibleTrail, pos, 0.32F, PrismaticPalette.NEON_VIOLET, 0.92F);
        PrismaticFxHelper.renderRibbonTrail(poseStack, buffer, visibleTrail, pos, 0.12F, PrismaticPalette.ELECTRIC_CYAN, 1.0F);

        Vec3 vel = entity.getDeltaMovement();
        float yaw = (float) (Mth.atan2(vel.x, vel.z) * (180.0 / Math.PI));
        float pitch = (float) -(Mth.atan2(vel.y, Math.sqrt(vel.x * vel.x + vel.z * vel.z)) * (180.0 / Math.PI));

        poseStack.pushPose();
        poseStack.translate(releaseOffset.x, releaseOffset.y, releaseOffset.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));

        // Sculpted 3D Fluted Dimensional Rift Lance
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(t * 14.0F));
        PrismaticFxHelper.renderSculptedSpear(poseStack, buffer, PrismaticPalette.NEON_VIOLET, PrismaticPalette.ELECTRIC_CYAN, 0.98F);
        poseStack.popPose();

        // True 3D Sculpted Torus Ring encircling the lance collar (NO flat 2D sprite!)
        poseStack.pushPose();
        poseStack.translate(0, 0, 0.25);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(-t * 22.0F));
        PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.56F, 0.055F, 18, 6, PrismaticPalette.ELECTRIC_CYAN, 0.92F);
        poseStack.popPose();

        poseStack.popPose();
    }

    private static Vec3 firstPersonReleaseOffset(RiftJavelinProjectile entity, float age) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.getCameraEntity() != client.player || entity.getOwner() != client.player
                || !client.options.getCameraType().isFirstPerson()) return Vec3.ZERO;
        float release = 1.0F - Mth.clamp(age / 8.0F, 0.0F, 1.0F);
        Vec3 heading = entity.getDeltaMovement();
        if (heading.horizontalDistanceSqr() < 1.0E-5) {
            heading = Vec3.directionFromRotation(0, client.player.getYRot());
        }
        float side = client.player.getMainArm() == HumanoidArm.LEFT ? -1.0F : 1.0F;
        Vec3 right = new Vec3(-heading.z, 0, heading.x).normalize();
        return right.scale(0.58F * side * release * release).add(0, -0.34F * release * release, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(RiftJavelinProjectile entity) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
