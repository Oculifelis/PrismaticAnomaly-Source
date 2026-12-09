package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.model.SilkMothModel;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticSpellEffectEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper.clamp01;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper.easeOutCubic;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.diamond;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.halo;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.light;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.polar;

public final class PrismaticSpellEffectRenderer extends EntityRenderer<PrismaticSpellEffectEntity> {
    private static final ResourceLocation MOTH_TEXTURE = PrismaticAnomalyMod.id("textures/entity/silk_moth.png");
    private static final RenderType MOTH_BODY = RenderType.entityCutoutNoCull(MOTH_TEXTURE);
    private static final RenderType MOTH_WINGS = PrismaticRenderTypes.softAdditiveGlow(MOTH_TEXTURE);
    private final SilkMothModel moth = new SilkMothModel();

    public PrismaticSpellEffectRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PrismaticSpellEffectEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        float time = entity.age() + partialTick;
        var owner = entity.owner();
        var target = entity.target();
        var anchor = interpolated(entity, partialTick);
        switch (entity.kind()) {
            case ROSE -> {
                if (owner != null) rose(pose, buffers, owner, partialTick, interpolated(owner, partialTick).subtract(anchor), time, entity.duration());
            }
            case WARD -> {
                if (target != null) ward(pose, buffers, owner, target, partialTick, anchor, time, entity.detail(), entity.duration());
            }
            case SHATTER -> shatter(pose, buffers, time / entity.duration(), entity.detail() == 0);
            case REEL_MOB, REEL_BLOCK, REEL_MISS -> {
                if (owner != null) hook(pose, buffers, owner, target, anchor, partialTick, time, entity.kind());
            }
            case MOTHS -> {
                if (owner != null) moths(pose, buffers, entity, owner, target, anchor, partialTick, time, packedLight);
            }
        }
    }

    private static void rose(PoseStack pose, MultiBufferSource buffers, LivingEntity owner, float partial,
                             Vec3 origin, float time, int duration) {
        float opening = easeOutCubic(time / 26);
        float shatter = clamp01((time - 42) / (duration - 42));
        // the rose opens flat on the ground around the caster's feet, out of the camera's way
        pose.pushPose();
        pose.translate(origin.x, origin.y + 0.06, origin.z);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, owner.yRotO, owner.getYRot())));
        halo(pose, light(buffers), 2.1 * opening, 0.045, 0, 63, PrismaticPalette.ASTRAL_GOLD, 0.8F * (1 - shatter));
        halo(pose, light(buffers), 2.32 * opening, 0.035, 0, 63, 0xFFF2BD, 0.55F * (1 - shatter));
        pose.mulPose(Axis.XP.rotationDegrees(90));
        for (int i = 0; i < 7; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 360F / 7 + time * 2.5F));
            pose.translate(0, 1.17 * opening + 2.4 * shatter, 0.16 * shatter * (i - 3));
            pose.mulPose(Axis.XP.rotationDegrees((1 - opening) * 78 + shatter * 100));
            diamond(pose, light(buffers), 0.46 * opening, 0.94 * opening, SPECTRUM[i], 0.95F * (1 - shatter));
            pose.translate(0, 0.90 * opening, 0);
            diamond(pose, light(buffers), 0.11, 0.17, 0xFFF2BA, 0.8F * (1 - shatter));
            pose.popPose();
        }
        pose.popPose();
    }

    private static void ward(PoseStack pose, MultiBufferSource buffers, LivingEntity owner, LivingEntity target,
                             float partial, Vec3 anchor, float time, int chips, int duration) {
        float opening = easeOutCubic((time - 9) / 15);
        // a small crown of diamonds above the head, leaving the chest to Ocular Ward's eyes
        Vec3 origin = interpolated(target, partial).subtract(anchor).add(0, target.getBbHeight() + 0.16, 0);
        if (owner != null && owner != target && time < 28) {
            Vec3 source = interpolated(owner, partial).subtract(anchor).add(0, owner.getBbHeight() * 0.72, 0);
            for (int i = 0; i < 7; i++) {
                Vec3 offset = polar(0.22, i * Math.TAU / 7, 0.05 * i);
                beam(pose, light(buffers), source.add(offset), origin.subtract(offset), 0.032,
                        SPECTRUM[i], 0.6F * (1 - time / 28));
            }
        }
        for (int i = Math.min(chips, 7); i < 7; i++) {
            double angle = i * Math.TAU / 7 + time * 0.025;
            Vec3 at = origin.add(polar(target.getBbWidth() * 0.42 + 0.06, angle, 0.03 * Math.sin(time * 0.12 + i)));
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation((float) -angle));
            pose.mulPose(Axis.ZP.rotationDegrees(-8));
            diamond(pose, light(buffers), 0.07 * opening, 0.17 * opening, SPECTRUM[i],
                    opening * clamp01((duration - time) / 20));
            pose.popPose();
        }
    }

    private static void shatter(PoseStack pose, MultiBufferSource buffers, float progress, boolean deathSave) {
        float fade = 1 - clamp01(progress);
        double radius = easeOutCubic(progress) * (deathSave ? 4.8 : 1.5);
        for (int i = 0; i < 7; i++) {
            halo(pose, light(buffers), radius * (0.75 + i * 0.047), 0.055, 0.07, 36, SPECTRUM[i], fade);
            if (!deathSave) continue;
            double angle = i * Math.TAU / 7;
            Vec3 foot = polar(0.17 + radius * 0.06, angle, 0.05);
            beam(pose, light(buffers), foot, foot.add(polar(radius * 0.31, angle, 4.0 + radius * 0.5)),
                    0.11 + 0.1 * fade, SPECTRUM[i], fade * fade);
        }
        if (!deathSave) return;
        for (int i = 0; i < 35; i++) {
            double angle = i * 2.39996;
            Vec3 point = polar(radius * (0.35 + 0.13 * (i % 5)), angle, 0.9 + Math.sin(i * 17) * radius * 0.55);
            pose.pushPose();
            pose.translate(point.x, point.y, point.z);
            pose.mulPose(Axis.XP.rotationDegrees(i * 38 + progress * 480));
            pose.mulPose(Axis.YP.rotationDegrees(i * 97 - progress * 600));
            diamond(pose, light(buffers), 0.065 + i % 3 * 0.022, 0.20, SPECTRUM[i % 7], fade);
            pose.popPose();
        }
    }

    private void hook(PoseStack pose, MultiBufferSource buffers, LivingEntity owner, LivingEntity target, Vec3 anchor,
                      float partial, float time, PrismaticSpellEffectEntity.Kind kind) {
        Vec3 forward = owner.getViewVector(partial);
        Vec3 hand = owner.getEyePosition(partial).subtract(anchor).add(forward.scale(0.42))
                .add(forward.cross(new Vec3(0, 1, 0)).scale(0.26)).add(0, -0.24, 0);
        Vec3 end = target == null ? Vec3.ZERO : interpolated(target, partial).subtract(anchor).add(0, target.getBbHeight() * 0.53, 0);
        boolean missed = kind == PrismaticSpellEffectEntity.Kind.REEL_MISS;
        float launch = clamp01(time / PrismaticSpellEffectEntity.REEL_HIT);
        float retract = easeOutCubic((time - (missed ? 9 : PrismaticSpellEffectEntity.REEL_RELEASE)) / 8);
        end = hand.lerp(end, launch * (1 - retract));
        Vec3 axis = end.subtract(hand);
        Vec3 across = axis.cross(new Vec3(0, 1, 0)).normalize();
        double length = axis.length();
        float sag = time < PrismaticSpellEffectEntity.REEL_HIT || missed ? (float) Math.min(1.25, length * 0.10) : 0.07F;
        int segments = 26;
        for (int strand = 0; strand < 2; strand++) {
            Vec3 previous = hand;
            for (int i = 1; i <= segments; i++) {
                float f = i / (float) segments;
                double envelope = Math.sin(Math.PI * f);
                double twist = f * 20 + time * 0.9 + strand * Math.PI;
                double wave = Math.max(0, 1 - Math.abs(f - (1 - (time - PrismaticSpellEffectEntity.REEL_HIT) / 8.0)) * 7);
                Vec3 point = hand.add(axis.scale(f)).add(across.scale(envelope * (0.045 * Math.cos(twist) + wave * 0.23)))
                        .add(0, envelope * (0.045 * Math.sin(twist) - sag), 0);
                int color = wave > 0.45 ? 0xFFECAC : (strand == 0 ? PrismaticPalette.FESTIVAL_MAGENTA : PrismaticPalette.ELECTRIC_CYAN);
                beam(pose, light(buffers), previous, point, 0.018 + wave * 0.032, color, 0.9F * (1 - retract));
                previous = point;
            }
        }
        for (int i = 0; i < 6; ++i) {
            double f = (i / 6.0 + time * 0.105) % 1;
            Vec3 at = hand.add(axis.scale(f)).add(0, -sag * Math.sin(f * Math.PI), 0);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            diamond(pose, light(buffers), 0.024, 0.045, 0xFFF1CA, 0.8F * (1 - retract));
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(end.x, end.y, end.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees(-25 + time * (1 + 12 * retract)));
        var light = light(buffers);
        Vec3 previous = new Vec3(0, 0.20, 0);
        for (int i = 0; i <= 9; i++) {
            double angle = Math.PI + i * Math.PI * 1.52 / 9;
            Vec3 next = new Vec3(Math.cos(angle) * 0.13 + 0.13, Math.sin(angle) * 0.13 - 0.09, 0);
            beam(pose, light, previous, next, 0.026, PrismaticPalette.ASTRAL_GOLD, 1 - retract);
            previous = next;
        }
        PrismaticLightGeometry.glow(pose, buffers, 0.52F, PrismaticPalette.ASTRAL_GOLD, 0.7F * (1 - retract));
        pose.popPose();
        if (retract > 0.02F) {
            pose.pushPose();
            pose.translate(hand.x, hand.y, hand.z);
            pose.mulPose(Axis.ZP.rotationDegrees(time * 24));
            halo(pose, light(buffers), 0.22 * (1 - retract), 0.024, 0, 24, PrismaticPalette.ELECTRIC_CYAN, 1 - retract);
            halo(pose, light(buffers), 0.32 * (1 - retract), 0.022, 0.07, 24, PrismaticPalette.FESTIVAL_MAGENTA, 1 - retract);
            pose.popPose();
        }
    }

    private void moths(PoseStack pose, MultiBufferSource buffers, PrismaticSpellEffectEntity entity, LivingEntity owner,
                       LivingEntity target, Vec3 anchor, float partial, float time, int lightLevel) {
        Vec3 source = interpolated(owner, partial).subtract(anchor).add(0, owner.getBbHeight() * 0.68, 0);
        Vec3 destination = target == null ? source.add(0, 1.6, 0) : interpolated(target, partial).subtract(anchor).add(0, target.getBbHeight() * 0.51, 0);
        float width = target == null ? 1.1F : Math.max(0.45F, target.getBbWidth() * 0.72F);
        float height = target == null ? 1.0F : target.getBbHeight() * 0.62F;
        long seed = (long) entity.getId() * 6827;
        int count = entity.detail();
        float opacity = clamp01((entity.duration() - time + 5) / 10);
        int arrival = entity.arrival();
        float shell = target == null ? 0 : easeOutCubic((time - arrival) / 22) * opacity;
        if (shell > 0) {
            var ribbon = light(buffers);
            for (int wrap = 0; wrap < 9; wrap++) {
                Vec3 previous = null;
                for (int i = 0; i <= 24; i++) {
                    double u = i / 24.0;
                    double a = u * Math.TAU * 1.7 + wrap * Math.TAU / 9 + time * 0.016 * (wrap % 2 == 0 ? 1 : -1);
                    Vec3 point = destination.add(polar(width * (0.33 + 0.67 * Math.sin(Math.PI * u)), a, (2 * u - 1) * height));
                    if (previous != null) beam(pose, ribbon, previous, point, 0.017 + width * 0.016,
                            SPECTRUM[wrap % 7], shell * 0.55F);
                    previous = point;
                }
            }
        }
        for (int i = 0; i < count; i++) {
            int index = (int) (seed % 61) + i;
            int rgb = SPECTRUM[Math.floorMod(index, 7)];
            Vec3 at = mothPosition(source, destination, width, height, time, index, i, arrival, target != null);
            Vec3 behind = mothPosition(source, destination, width, height, time - 1, index, i, arrival, target != null);
            Vec3 motion = at.subtract(behind);
            var trail = light(buffers);
            Vec3 current = at;
            for (int step = 1; step <= 5; step++) {
                Vec3 earlier = mothPosition(source, destination, width, height, time - step * 0.85F, index, i, arrival, target != null);
                beam(pose, trail, current, earlier, 0.012, rgb, opacity * (1 - step / 6F));
                current = earlier;
            }
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(-motion.x, -motion.z)));
            pose.mulPose(Axis.XP.rotation((float) Math.atan2(motion.y, motion.horizontalDistance())));
            moth.render(pose, buffers, MOTH_BODY, MOTH_WINGS, time * 0.8F + index * 3.1F, rgb, lightLevel);
            pose.mulPose(Axis.YP.rotationDegrees(time * 14 + i * 77));
            Vec3 glitter = new Vec3(0.04, -0.02, 0.07);
            beam(pose, light(buffers), glitter.subtract(0.02, 0, 0), glitter.add(0.02, 0, 0), 0.013, 0xFFF9E6, opacity);
            pose.popPose();
        }
    }

    /**
     * One moth's place at a moment. Moths flutter out around the caster for a moment, then set off in small
     * groups a few ticks apart and fly a gently curved path to the target at moth speed, wobbling as they go,
     * and finally circle it slowly. Everything is a smooth function of time, so partial ticks stay smooth.
     */
    private static Vec3 mothPosition(Vec3 source, Vec3 destination, float width, float height, float time,
                                     int index, int slot, int arrival, boolean hasTarget) {
        time = Math.max(0, time);
        double phase = index * 2.39996;
        // Unhurried flutter: two slow sines per axis, different for every moth.
        Vec3 wobble = new Vec3(
                0.16 * Math.sin(time * 0.31 + phase) + 0.06 * Math.sin(time * 0.83 + index),
                0.13 * Math.sin(time * 0.27 + phase * 1.7) + 0.05 * Math.sin(time * 0.91 + index * 0.5),
                0.16 * Math.cos(time * 0.29 + phase * 0.6) + 0.06 * Math.cos(time * 0.77 + index * 1.3));

        // Brief hover around the caster while the swarm gathers.
        float gather = easeOutCubic(time / 10);
        double hoverAngle = phase + time * 0.06;
        Vec3 atCast = source.add(polar(1.1 * gather, hoverAngle, gather * (0.2 + 0.45 * Math.sin(phase * 0.7))));

        if (!hasTarget) {
            // Nobody to chase: the swarm drifts up and away and scatters.
            double drift = Math.max(0, time - 10);
            return atCast.add(polar(drift * 0.06, phase, drift * 0.025)).add(wobble.scale(gather));
        }

        int lastLaunch = PrismaticSpellEffectEntity.MOTH_LAST_LAUNCH;
        int groups = 1 + lastLaunch / PrismaticSpellEffectEntity.MOTH_GROUP_GAP - 2;
        int launch = lastLaunch - (slot % groups) * PrismaticSpellEffectEntity.MOTH_GROUP_GAP;
        float flightTicks = Math.max(1, arrival - lastLaunch);
        float u = clamp01((time - launch) / flightTicks);
        float eased = u * u * (3 - 2 * u);

        // Circling the cocooned target once there.
        double circle = phase - (time - launch) * 0.11;
        Vec3 atTarget = destination.add(polar(width * (0.95 + 0.2 * Math.sin(circle * 1.3)), circle,
                height * 0.7 * Math.sin(circle * 0.8 + index)));

        // Curved flight path: arcs up and out to one side, different per moth.
        Vec3 start = source.add(polar(1.1, phase + launch * 0.06, 0.2 + 0.45 * Math.sin(phase * 0.7)));
        Vec3 chord = atTarget.subtract(start);
        Vec3 side = new Vec3(-chord.z, 0, chord.x);
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 control = start.lerp(atTarget, 0.5)
                .add(side.scale((index % 2 == 0 ? 1 : -1) * (0.8 + 0.6 * Math.sin(phase))))
                .add(0, 1.0 + 0.5 * Math.cos(phase), 0);
        Vec3 inFlight = start.scale((1 - eased) * (1 - eased)).add(control.scale(2 * (1 - eased) * eased)).add(atTarget.scale(eased * eased));

        Vec3 path = time < launch ? atCast : inFlight;
        return path.add(wobble.scale(gather));
    }

    private static Vec3 interpolated(net.minecraft.world.entity.Entity entity, float partial) {
        return new Vec3(Mth.lerp(partial, entity.xOld, entity.getX()), Mth.lerp(partial, entity.yOld, entity.getY()),
                Mth.lerp(partial, entity.zOld, entity.getZ()));
    }

    @Override public ResourceLocation getTextureLocation(PrismaticSpellEffectEntity entity) { return PrismaticShaders.FALLBACK_TEXTURE; }
}
