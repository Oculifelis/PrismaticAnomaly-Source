package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import com.oculifelis.prismaticanomaly.entity.HyperfoldGeometry;
import com.oculifelis.prismaticanomaly.entity.boss.BossDeathStyle;
import com.oculifelis.prismaticanomaly.entity.boss.HyperfoldBossEntity;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossDeathBurstEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper.clamp01;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper.easeOutCubic;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.light;

/**
 * The Hyperfold slips out of space: its spin slows while thinner purple copies trail off one side, the copies thin
 * out, the cube flattens to a square and turns edge-on into a line of light, and the line closes. Its two rune rings
 * drop flat and gold below it, then break and fall to the ground.
 */
public final class HyperfoldDeathFx {
    private static final int GOLD = PrismaticPalette.ASTRAL_GOLD;
    private static final int VIOLET = PrismaticPalette.NEON_VIOLET;
    private static final ResourceLocation MOTE_STAR = PrismaticAnomalyMod.id("textures/fx/mote_star.png");
    private static final float SCALE = HyperfoldGeometry.BOSS_SCALE;
    private static final float HALF = 3.0F;
    private static final float FALL = 0.02F;

    private HyperfoldDeathFx() {}

    /** The dying boss. The pose is at the boss's feet. */
    static void render(HyperfoldBossEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        float age = entity.deathTime + partialTick;
        int slow = BossDeathStyle.hyperfoldEdgeOnStart();
        int line = BossDeathStyle.hyperfoldLineStart();
        int end = BossDeathStyle.HYPERFOLD.endTick();
        float start = entity.tickCount - entity.deathTime;
        float time = age < slow ? start + age - age * age / (2F * slow) : start + slow / 2F;
        float e = clamp01((age - slow) / (float) (line - slow));
        float flat = clamp01(e / 0.45F);
        float turn = smooth(clamp01((e - 0.45F) / 0.55F));
        float face = 180 - Minecraft.getInstance().getEntityRenderDispatcher().camera.getYRot();

        pose.pushPose();
        pose.translate(0, entity.deathCore().y - entity.getY(), 0);

        rings(pose, buffers, time, smooth(e), 1);

        if (age < line) {
            if (flat < 1) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(face));
                pose.scale(1, 1, Math.max(0.02F, 1 - flat));
                pose.mulPose(Axis.YP.rotationDegrees(-face));
                HyperfoldRenderHelper.renderHyperfold(pose, buffers, SCALE, time, 0.96F * (1 - flat), false);
                pose.popPose();
            }
            slices(pose, buffers, entity.getId(), age, time, face, slow, e);
            if (flat > 0) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(face + 90 * turn));
                square(pose, light(buffers), HALF, VIOLET, 0.9F * flat, 0.07);
                square(pose, light(buffers), HALF, 0xF4E8FF, 0.6F * flat * turn, 0.025);
                pose.popPose();
            }
        } else {
            float l = clamp01((age - line) / (float) (end - line));
            float height = HALF * (1 - l * l);
            int color = lerpRgb(0xE6D2FF, 0xFFFFFF, clamp01(l * 2));
            var output = light(buffers);
            if (height > 0.02F) {
                beam(pose, output, new Vec3(0, -height, 0), new Vec3(0, height, 0), 0.06, color, 0.95F);
                beam(pose, output, new Vec3(0, -height * 1.1, 0), new Vec3(0, height * 1.1, 0), 0.2, VIOLET, 0.25F * (1 - l));
            }
            pose.pushPose();
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            PrismaticLightGeometry.glow(pose, buffers, 0.5F + 0.8F * (1 - l), 0xFFFFFF, 0.55F * (1 - l));
            pose.popPose();
        }
        pose.popPose();
    }

    /** Purple copies of the cube trailing off one side, lagging behind it, then thinning out farthest first. */
    private static void slices(PoseStack pose, MultiBufferSource buffers, int seed, float age, float time, float face,
                               int slow, float e) {
        int count = Math.max(1, BossDeathRenderFx.budget(PrismaticClientConfig.HYPERFOLD_SLICES.get()));
        float gap = 0.9F * easeOutCubic(age / slow) + 1.2F * easeOutCubic(e);
        var output = light(buffers);
        for (int i = 0; i < count; i++) {
            float fadeStart = (count - 1 - i) / (float) count * 0.55F;
            float thin = clamp01((e - fadeStart) / 0.45F);
            float alpha = 0.5F * (1 - i / (float) (count + 1)) * (1 - thin) * clamp01(age / 4F);
            if (alpha <= 0.01F) continue;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(face));
            pose.translate((i + 1) * gap, 0, 0);
            pose.scale(Math.max(0.05F, 1 - 0.95F * thin), 1, 1);
            pose.mulPose(Axis.YP.rotationDegrees(-face));
            HyperfoldRenderHelper.renderWireframe(pose, output, SCALE, time - (i + 1) * 3, VIOLET, alpha, 0.04);
            pose.popPose();
        }
    }

    /** A square outline in the pose's XY plane. */
    private static void square(PoseStack pose, VertexConsumer output, float half, int color, float alpha, double width) {
        Vec3 a = new Vec3(-half, -half, 0), b = new Vec3(half, -half, 0), c = new Vec3(half, half, 0), d = new Vec3(-half, half, 0);
        beam(pose, output, a, b, width, color, alpha);
        beam(pose, output, b, c, width, color, alpha);
        beam(pose, output, c, d, width, color, alpha);
        beam(pose, output, d, a, width, color, alpha);
    }

    /** The two rune rings, drawn as the live boss draws them, then laid flat, lowered and turned gold by {@code settle}. */
    private static void rings(PoseStack pose, MultiBufferSource buffers, float time, float settle, float alpha) {
        float ringY = HyperfoldRenderHelper.deathRingY();
        for (int i = 0; i < 2; i++) {
            float tilt = 62.0F * (i + 1) + (float) Math.sin(time * 0.08F) * 24.0F;
            float flat = Math.round(tilt / 180F) * 180F;
            int live = HyperfoldRenderHelper.nearestStop(PrismaticFxHelper.rainbowRgb(time * 0.03F + i * 0.5F));
            int color = HyperfoldRenderHelper.dim(lerpRgb(live, GOLD, settle), HyperfoldRenderHelper.RING_K * alpha);
            pose.pushPose();
            pose.translate(0, ringY * settle, 0);
            pose.mulPose(Axis.YP.rotationDegrees(time * (4.0F + i * 3.0F) * (i == 0 ? 1 : -1)));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(settle, tilt, flat)));
            PrismaticFxHelper.renderRing(pose, buffers, HyperfoldRenderHelper.RUNE_RING_TEXTURE, SCALE * 1.1F, SCALE * 1.65F, color, 1F);
            pose.popPose();
        }
    }

    /** How many pieces the ring breaks into. */
    public static int pieces() {
        return Math.max(4, BossDeathRenderFx.budget(PrismaticClientConfig.HYPERFOLD_RING_PIECES.get()));
    }

    /** Where a fallen piece comes to rest, relative to the burst centre. */
    private static float floor(PrismaticBossDeathBurstEntity entity) {
        float ringY = HyperfoldRenderHelper.deathRingY();
        float ground = entity.ground();
        return Float.isFinite(ground) && ground < ringY ? ground + 0.03F : ringY - 4;
    }

    private static float upward(int seed, int piece) {
        return 0.04F + RandomSource.create(seed * 9173L + piece * 31L).nextFloat() * 0.12F;
    }

    /** Ticks after the burst a piece lands. */
    public static float landTick(PrismaticBossDeathBurstEntity entity, int piece) {
        float drop = HyperfoldRenderHelper.deathRingY() - floor(entity);
        float up = upward(entity.getId(), piece);
        return (up + (float) Math.sqrt(up * up + 4 * FALL * drop)) / (2 * FALL);
    }

    /** Where piece {@code piece} lands, relative to the burst centre. */
    public static Vec3 landPoint(PrismaticBossDeathBurstEntity entity, int piece) {
        int count = pieces();
        double mid = (piece + 0.5) * Math.TAU / count;
        double r = SCALE * 1.4 + 0.02 * landTick(entity, piece);
        return new Vec3(Math.cos(mid) * r, floor(entity), Math.sin(mid) * r);
    }

    /** The ring broken into arcs that drop, tumble and land flat, glint, then fade. */
    static void burst(PoseStack pose, MultiBufferSource buffers, PrismaticBossDeathBurstEntity entity, float age) {
        int life = entity.lifetime();
        float fade = 1 - clamp01((age - 0.55F * life) / (0.45F * life));
        if (fade <= 0.01F) return;
        int count = pieces();
        float ringY = HyperfoldRenderHelper.deathRingY();
        float outer = SCALE * 1.65F;
        float inner = outer * 0.55F;
        float rim = outer * 0.98F;
        float floor = floor(entity);
        int color = HyperfoldRenderHelper.dim(GOLD, HyperfoldRenderHelper.RING_K * fade);
        double arc = Math.TAU / count;

        for (int piece = 0; piece < count; piece++) {
            RandomSource random = RandomSource.create(entity.getId() * 9173L + piece * 31L);
            float up = random.nextFloat() * 0.12F + 0.04F;
            float land = landTick(entity, piece);
            float t = Math.min(age, land);
            double y = Math.max(floor, ringY + up * t - FALL * t * t);
            double mid = (piece + 0.5) * arc;
            double drift = 0.02 * t;
            float tumble = (float) ((random.nextFloat() - 0.5) * 140 * Math.sin(Math.PI * Math.min(1, age / land)));

            pose.pushPose();
            pose.translate(Math.cos(mid) * drift, y, Math.sin(mid) * drift);
            pose.mulPose(Axis.YP.rotation((float) -mid));
            double centre = (inner + rim) / 2;
            pose.translate(centre, 0, 0);
            pose.mulPose(Axis.XP.rotationDegrees(tumble));
            pose.mulPose(Axis.ZP.rotationDegrees(tumble * 0.6F));
            pose.translate(-centre, 0, 0);
            pose.mulPose(Axis.YP.rotation((float) mid));
            double gap = arc * 0.04;
            // Fetched per piece: the glint below switches buffers, which ends this one.
            VertexConsumer runes = buffers.getBuffer(PrismaticRenderTypes.additiveGlow(HyperfoldRenderHelper.RUNE_RING_TEXTURE));
            for (int step = 0; step < 4; step++) {
                double a0 = mid - arc / 2 + gap + (arc - 2 * gap) * step / 4;
                double a1 = mid - arc / 2 + gap + (arc - 2 * gap) * (step + 1) / 4;
                Vec3 p0 = point(inner, a0), p1 = point(rim, a0), p2 = point(rim, a1), p3 = point(inner, a1);
                PrismaticLightGeometry.mappedQuad(pose, runes, new Vec3[]{p0, p1, p2, p3}, outer, color, 1);
            }
            pose.popPose();

            float since = age - land;
            if (since >= 0 && since < 8) {
                Vec3 at = landPoint(entity, piece);
                pose.pushPose();
                pose.translate(at.x, at.y + 0.1, at.z);
                pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
                float glint = (1 - since / 8F) * fade;
                PrismaticLightGeometry.quad(pose, buffers.getBuffer(PrismaticRenderTypes.softAdditiveGlow(MOTE_STAR)),
                        new Vec3(-0.35, -0.35, 0), new Vec3(0.35, -0.35, 0), new Vec3(0.35, 0.35, 0), new Vec3(-0.35, 0.35, 0),
                        0xFFF1C9, glint);
                pose.popPose();
            }
        }
    }

    private static Vec3 point(double radius, double angle) {
        return new Vec3(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    static int lerpRgb(int from, int to, float t) {
        int r = Math.round(Mth.lerp(t, (from >> 16) & 0xFF, (to >> 16) & 0xFF));
        int g = Math.round(Mth.lerp(t, (from >> 8) & 0xFF, (to >> 8) & 0xFF));
        int b = Math.round(Mth.lerp(t, from & 0xFF, to & 0xFF));
        return r << 16 | g << 8 | b;
    }
}
