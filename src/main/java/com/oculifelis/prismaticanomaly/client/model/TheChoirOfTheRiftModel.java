package com.oculifelis.prismaticanomaly.client.model;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.boss.TheChoirOfTheRiftEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

import java.util.Map;
import java.util.WeakHashMap;

public class TheChoirOfTheRiftModel extends GeoModel<TheChoirOfTheRiftEntity> {
    private static final float MAX_YAW = 32.0F;
    private static final float MAX_PITCH = 22.0F;
    private static final float WATCH_RANGE = 48.0F;
    /** 22.5 degrees a second, whatever animation is playing */
    private static final float WHEEL_DEG_PER_TICK = 1.125F;

    /** last yaw and pitch per entity, eased toward the target so the eye glides instead of snapping */
    private final Map<TheChoirOfTheRiftEntity, float[]> gaze = new WeakHashMap<>();

    @Override
    public ResourceLocation getModelResource(TheChoirOfTheRiftEntity animatable) {
        return PrismaticAnomalyMod.id("geo/the_choir_of_the_rift.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(TheChoirOfTheRiftEntity animatable) {
        return PrismaticAnomalyMod.id("textures/entity/the_choir_of_the_rift.png");
    }

    @Override
    public ResourceLocation getAnimationResource(TheChoirOfTheRiftEntity animatable) {
        return PrismaticAnomalyMod.id("animations/the_choir_of_the_rift.animation.json");
    }

    /** The eyeball rolls in its socket to watch the nearest player's eyes, and the wheel behind turns on its own clock. */
    @Override
    public void setCustomAnimations(TheChoirOfTheRiftEntity entity, long instanceId, AnimationState<TheChoirOfTheRiftEntity> state) {
        super.setCustomAnimations(entity, instanceId, state);
        if (entity.isDeadOrDying()) return;
        float ticks = entity.tickCount + state.getPartialTick();
        getBone("halo_wheel").ifPresent(bone -> bone.setRotZ((ticks * WHEEL_DEG_PER_TICK % 360.0F) * Mth.DEG_TO_RAD));
        getBone("eye_look").ifPresent(bone -> {
            float pt = state.getPartialTick();
            float targetYaw = 0.0F;
            float targetPitch = 0.0F;
            LocalPlayer player = Minecraft.getInstance().player;
            Vec3 eye = entity.getEyePosition(pt);
            if (player != null && !player.isSpectator() && player.getEyePosition(pt).distanceTo(eye) < WATCH_RANGE) {
                Vec3 d = player.getEyePosition(pt).subtract(eye);
                double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
                float lookYaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
                float lookPitch = (float) (-(Mth.atan2(d.y, horiz) * Mth.RAD_TO_DEG));
                float bodyYaw = Mth.rotLerp(pt, entity.yBodyRotO, entity.yBodyRot);
                targetYaw = Mth.clamp(Mth.wrapDegrees(lookYaw - bodyYaw), -MAX_YAW, MAX_YAW);
                targetPitch = Mth.clamp(lookPitch, -MAX_PITCH, MAX_PITCH);
            }
            float[] g = gaze.computeIfAbsent(entity, e -> new float[2]);
            g[0] += (targetYaw - g[0]) * 0.18F;
            g[1] += (targetPitch - g[1]) * 0.18F;
            bone.setRotY(g[0] * Mth.DEG_TO_RAD);
            bone.setRotX(g[1] * Mth.DEG_TO_RAD);
        });
    }
}
