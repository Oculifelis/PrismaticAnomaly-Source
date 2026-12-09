package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.model.TheThousandFacetsModel;
import com.oculifelis.prismaticanomaly.datamap.FacetsFightData;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossEntity;
import com.oculifelis.prismaticanomaly.entity.boss.TheThousandFacetsEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Thousand Facets. The model draws the heart gem and the phase 3 giant; this renderer adds everything made of loose
 * shards: the swarm around the heart (phases 1 and 2), the phase 2 fists, the attack warnings on the ground and the
 * death (the shards or the giant fall as glass rain, then the heart charges and leaves a white point).
 */
public class TheThousandFacetsRenderer extends GeoEntityRenderer<TheThousandFacetsEntity> {
    private static final ResourceLocation GEO = com.oculifelis.prismaticanomaly.PrismaticAnomalyMod.id("geo/the_thousand_facets.geo.json");
    private static final int SWARM = 72;
    private static final float SWARM_RADIUS = 1.4F;
    private static final double[][] BAND_TILTS = {{0.35, 0.2}, {-0.5, -0.4}, {1.2, 0.6}};
    private static List<Vec3> giantPieces;
    /** Bones of the giant whose cubes each drift, orbit and turn on their own. The heart is animated as one gem. */
    private static final Set<String> LOOSE_BONES = Set.of("torso", "arm_left", "arm_right", "fist_left", "fist_right", "legs");
    /** Per cube: centre (blocks), drift phases and speeds, spin axis and rate. Built once per baked cube. */
    private static final Map<GeoCube, float[]> CUBE_MOTION = new IdentityHashMap<>();
    private float motionTime;
    private boolean looseBone;

    public TheThousandFacetsRenderer(EntityRendererProvider.Context context) {
        super(context, new TheThousandFacetsModel());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 1.4F;
    }

    @Override
    protected float getDeathMaxRotation(TheThousandFacetsEntity entity) {
        return 0;
    }

    @Override
    public int getPackedOverlay(TheThousandFacetsEntity entity, float u, float partialTick) {
        return entity.isDeadOrDying() ? OverlayTexture.NO_OVERLAY : super.getPackedOverlay(entity, u, partialTick);
    }

    @Override
    public void render(TheThousandFacetsEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        this.motionTime = entity.tickCount + partialTick + entity.getId() * 37;
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
        float t = entity.tickCount + partialTick;
        Vec3 origin = entity.getPosition(partialTick);
        Vec3 heart = entity.heartPosition().subtract(entity.position());
        if (entity.isDeadOrDying()) {
            renderDeath(entity, partialTick, pose, buffers, heart);
            return;
        }
        int phase = entity.getPhase();
        if (phase < 3) {
            renderSwarm(entity, t, partialTick, pose, buffers, heart, packedLight);
            if (phase == 2) renderFists(entity, t, partialTick, pose, buffers, heart, origin, packedLight);
        } else {
            renderGiantDust(entity, t, partialTick, pose, buffers, heart, packedLight);
        }
        renderTelegraphs(entity, partialTick, pose, buffers, origin);
    }

    // ---------------------------------------------------------------- giant: every cube moves on its own

    @Override
    public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer buffer, int light, int overlay, int colour) {
        this.looseBone = LOOSE_BONES.contains(bone.getName());
        super.renderCubesOfBone(pose, bone, buffer, light, overlay, colour);
        this.looseBone = false;
    }

    @Override
    public void renderCube(PoseStack pose, GeoCube cube, VertexConsumer buffer, int light, int overlay, int colour) {
        if (this.looseBone) {
            float[] m = cubeMotion(cube);
            float t = this.motionTime;
            // drift (about 1.5 px each way), a small orbit (1 px) and a steady turn about the cube's own axis
            float dx = m[3] * (float) Math.sin(t * m[6] + m[9]) + m[12] * (float) Math.cos(t * m[13] + m[14]);
            float dy = m[4] * (float) Math.sin(t * m[7] + m[10]);
            float dz = m[5] * (float) Math.sin(t * m[8] + m[11]) + m[12] * (float) Math.sin(t * m[13] + m[14]);
            pose.translate(m[0] + dx, m[1] + dy, m[2] + dz);
            pose.mulPose(new Quaternionf().rotationAxis(t * m[18] + m[19], m[15], m[16], m[17]));
            pose.translate(-m[0], -m[1], -m[2]);
        }
        super.renderCube(pose, cube, buffer, light, overlay, colour);
    }

    private static float[] cubeMotion(GeoCube cube) {
        float[] m = CUBE_MOTION.get(cube);
        if (m != null) return m;
        if (CUBE_MOTION.size() > 4096) CUBE_MOTION.clear(); // a resource reload baked new cubes
        float x = 0, y = 0, z = 0;
        int n = 0;
        for (GeoQuad quad : cube.quads()) {
            if (quad == null) continue;
            for (GeoVertex v : quad.vertices()) {
                x += v.position().x();
                y += v.position().y();
                z += v.position().z();
                n++;
            }
        }
        if (n > 0) {
            x /= n;
            y /= n;
            z /= n;
        }
        RandomSource r = RandomSource.create(Float.floatToIntBits(x) * 31L + Float.floatToIntBits(y) * 7919L + Float.floatToIntBits(z));
        final float px = 1 / 16F;
        Vector3f axis = new Vector3f(r.nextFloat() - 0.5F, r.nextFloat() - 0.5F, r.nextFloat() - 0.5F);
        if (axis.lengthSquared() < 1.0E-4F) axis.set(0, 1, 0);
        axis.normalize();
        float spin = (float) Math.toRadians(1.0 + r.nextFloat() * 1.6) * (r.nextBoolean() ? 1 : -1);
        m = new float[] {x, y, z,
                (1.0F + r.nextFloat()) * px, (0.8F + r.nextFloat()) * px, (1.0F + r.nextFloat()) * px,
                0.04F + r.nextFloat() * 0.05F, 0.04F + r.nextFloat() * 0.05F, 0.04F + r.nextFloat() * 0.05F,
                r.nextFloat() * 6.283F, r.nextFloat() * 6.283F, r.nextFloat() * 6.283F,
                (0.6F + r.nextFloat() * 0.6F) * px, (0.05F + r.nextFloat() * 0.06F) * (r.nextBoolean() ? 1 : -1), r.nextFloat() * 6.283F,
                axis.x, axis.y, axis.z, spin, r.nextFloat() * 6.283F};
        CUBE_MOTION.put(cube, m);
        return m;
    }

    // ---------------------------------------------------------------- swarm

    /** Where swarm shard {@code i} sits around the heart at time {@code t}; {@code spread} scales the radius. */
    private static Vec3 swarmPoint(int id, int i, float t, float spread) {
        RandomSource random = RandomSource.create(id * 131L + i * 977L);
        double phase = random.nextDouble() * Math.TAU;
        double wobble = 0.15 + random.nextDouble() * 0.25;
        if (i % 4 == 3) {
            // the loose scatter between the bands
            Vec3 dir = BossDeathRenderFx.direction(random);
            double r = SWARM_RADIUS * (0.55 + random.nextDouble() * 0.6) * spread;
            // the loose ones wander slowly round the heart on their own tilted circles
            double turn = t * (0.012 + random.nextDouble() * 0.02) * (random.nextBoolean() ? 1 : -1);
            double bob = Math.sin(t * 0.07 + phase) * 0.12;
            return dir.yRot((float) turn).xRot((float) (Math.sin(t * 0.03 + phase) * 0.35)).scale(r).add(0, bob, 0);
        }
        int band = i % 3;
        // each shard keeps its own pace round the band and drifts in and out of it, so no band turns as one ring
        double speed = (band == 1 ? -1 : 1) * (0.035 + band * 0.008) * (0.75 + random.nextDouble() * 0.5);
        double a = phase + t * speed;
        double r = SWARM_RADIUS * spread * (1 + Math.sin(t * (0.04 + wobble * 0.08) + phase) * wobble * 0.5);
        double lift = Math.sin(t * (0.06 + random.nextDouble() * 0.06) + phase * 2) * (0.1 + wobble * 0.3);
        Vec3 p = new Vec3(Math.cos(a) * r, lift, Math.sin(a) * r);
        return p.xRot((float) BAND_TILTS[band][0]).zRot((float) BAND_TILTS[band][1]);
    }

    private static int shardColor(int i) {
        return switch (i % 5) {
            case 0 -> PrismaticPalette.ELECTRIC_CYAN;
            case 1 -> PrismaticPalette.FESTIVAL_MAGENTA;
            case 2 -> PrismaticPalette.NEON_VIOLET;
            case 3 -> 0xE8F4FF;
            default -> PrismaticLightGeometry.SPECTRUM[i % 7];
        };
    }

    private void renderSwarm(TheThousandFacetsEntity entity, float t, float pt, PoseStack pose, MultiBufferSource buffers,
                             Vec3 heart, int light) {
        float spread = 1.0F;
        float alpha = 0.92F;
        if (entity.isSummoning()) {
            float s = PrismaticFxHelper.easeOutCubic(entity.summonProgress(pt));
            spread = 1 + (1 - s) * 9;
            alpha *= s;
        }
        if (entity.isReforming()) spread *= 1 + (1 - PrismaticFxHelper.easeOutCubic(entity.reformProgress(pt))) * 4;
        if (entity.isHeartExposed()) spread *= 1.55F;
        if (entity.attack() == TheThousandFacetsEntity.ORBIT) {
            float age = entity.attackAge(pt);
            float open = PrismaticFxHelper.clamp01(age / 10F);
            spread *= 1 + (entity.fight().orbitGrind().radius() / SWARM_RADIUS - 1) * open;
            var out = PrismaticLightGeometry.light(buffers);
            pose.pushPose();
            PrismaticLightGeometry.halo(pose, out, entity.fight().orbitGrind().radius() - 0.2, 0.14, 0.05, 64,
                    PrismaticPalette.FESTIVAL_MAGENTA, 0.45F * open);
            pose.popPose();
        }
        int count = Math.max(12, BossDeathRenderFx.budget(SWARM));
        for (int i = 0; i < count; i++) {
            Vec3 at = heart.add(swarmPoint(entity.getId(), i, t, spread));
            float size = 0.32F + (i * 37 % 11) * 0.03F;
            FacetShardMesh.drawAt(pose, buffers, at, size, t * (2 + i % 5) + i * 47, t * 1.3F + i * 29, shardColor(i), alpha,
                    LightTexture.FULL_BRIGHT);
        }
        if (entity.isHeartExposed()) {
            pose.pushPose();
            pose.translate(heart.x, heart.y, heart.z);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            float pulse = 0.8F + 0.2F * (float) Math.sin(t * 0.4);
            PrismaticLightGeometry.glow(pose, buffers, 1.1F * pulse, PrismaticPalette.FESTIVAL_MAGENTA, 0.55F);
            PrismaticLightGeometry.glow(pose, buffers, 0.4F, 0xFFFFFF, 0.8F);
            pose.popPose();
        }
    }

    /**
     * A fist: a tight ball of shards all pointing out from its centre, a row of four knuckle shards along its
     * underside, and a soft glow holding it together. Every shard still circles, wobbles and turns on its own.
     */
    private void fist(PoseStack pose, MultiBufferSource buffers, Vec3 at, Vec3 forward, float t, int seed, float alpha) {
        RandomSource random = RandomSource.create(seed);
        int main = (seed & 1) == 1 ? PrismaticPalette.FESTIVAL_MAGENTA : PrismaticPalette.ELECTRIC_CYAN;
        for (int i = 0; i < 12; i++) {
            Vec3 dir = BossDeathRenderFx.direction(random);
            double reach = 0.2 + random.nextDouble() * 0.12;
            float size = 0.46F + random.nextFloat() * 0.14F;
            double orbit = (0.025 + random.nextDouble() * 0.03) * (random.nextBoolean() ? 1 : -1);
            double tilt = random.nextDouble() * Math.TAU;
            double breathe = random.nextDouble() * Math.TAU;
            float spin = (2.5F + random.nextFloat() * 2.5F) * (random.nextBoolean() ? 1 : -1);
            Vec3 d = dir.yRot((float) (t * orbit)).zRot((float) (Math.sin(t * 0.05 + tilt) * 0.25));
            Vec3 off = d.scale(reach * (1 + 0.15 * Math.sin(t * 0.08 + breathe)));
            int color = i % 3 == 0 ? PrismaticPalette.NEON_VIOLET : i % 4 == 1 ? 0xE8F4FF : main;
            radialShard(pose, buffers, at.add(off), d, size, t * spin + i * 40, color, alpha);
        }
        // the knuckles: a row under the fist, pointing down at what it is about to hit
        for (int k = 0; k < 4; k++) {
            Vec3 d = new Vec3(forward.x * 0.2, -1, forward.z * 0.2).normalize()
                    .zRot((float) (Math.sin(t * 0.09 + k * 1.7) * 0.12));
            Vec3 off = forward.scale((k - 1.5) * 0.2).add(0, -0.32 + 0.03 * Math.sin(t * 0.1 + k * 2.1), 0);
            radialShard(pose, buffers, at.add(off), d, 0.5F, t * (3 + k) + k * 70, 0xE8F4FF, alpha);
        }
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        PrismaticLightGeometry.glow(pose, buffers, 0.95F, main, 0.35F * alpha);
        pose.popPose();
    }

    /** One shard whose long axis points along {@code dir}, turning about that axis by {@code roll} degrees. */
    private static void radialShard(PoseStack pose, MultiBufferSource buffers, Vec3 at, Vec3 dir, float size, float roll,
                                    int rgb, float alpha) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(new Quaternionf().rotationTo(0, 1, 0, (float) dir.x, (float) dir.y, (float) dir.z));
        pose.mulPose(Axis.YP.rotationDegrees(roll));
        pose.scale(size, size, size);
        FacetShardMesh.draw(pose, buffers, rgb, alpha, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private void renderFists(TheThousandFacetsEntity entity, float t, float pt, PoseStack pose, MultiBufferSource buffers,
                             Vec3 heart, Vec3 origin, int light) {
        double yaw = Math.toRadians(entity.getViewYRot(pt));
        Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 forward = new Vec3(-side.z, 0, side.x);
        // held well out from the swarm so each fist reads on its own
        Vec3 left = heart.add(side.scale(2.7)).add(0, -0.2 + Math.sin(t * 0.1) * 0.15, 0);
        Vec3 right = heart.add(side.scale(-2.7)).add(0, -0.2 + Math.cos(t * 0.1) * 0.15, 0);
        if (entity.attack() == TheThousandFacetsEntity.FIST) {
            FacetsFightData.Fist fist = entity.fight().facetFist();
            float age = entity.attackAge(pt);
            float drop = PrismaticFxHelper.clamp01(age / fist.windupTicks());
            Vec3 target = entity.attackPos().subtract(origin);
            float fall = drop * drop * drop;
            Vec3 high = target.add(0, 6, 0);
            left = lerp(left, high.add(side.scale(0.7)), PrismaticFxHelper.clamp01(age / 8F));
            right = lerp(right, high.add(side.scale(-0.7)), PrismaticFxHelper.clamp01(age / 8F));
            left = left.add(0, -6 * fall, 0);
            right = right.add(0, -6 * fall, 0);
            var out = PrismaticLightGeometry.light(buffers);
            if (age < fist.windupTicks()) {
                pose.pushPose();
                pose.translate(target.x, target.y + 0.05, target.z);
                PrismaticLightGeometry.halo(pose, out, fist.radius() - 0.12, 0.12, 0, 48, PrismaticPalette.FESTIVAL_MAGENTA,
                        0.35F + 0.5F * drop);
                PrismaticLightGeometry.halo(pose, out, fist.radius() * drop, 0.08, 0.01, 48, 0xFFFFFF, 0.5F);
                pose.popPose();
            }
        }
        fist(pose, buffers, left, forward, t, entity.getId() * 3 + 1, 0.95F);
        fist(pose, buffers, right, forward, t, entity.getId() * 3 + 2, 0.95F);
    }

    private static Vec3 lerp(Vec3 a, Vec3 b, float f) {
        return a.add(b.subtract(a).scale(f));
    }

    private void renderGiantDust(TheThousandFacetsEntity entity, float t, float pt, PoseStack pose, MultiBufferSource buffers,
                                 Vec3 heart, int light) {
        float form = entity.reformProgress(pt);
        int count = BossDeathRenderFx.budget(14);
        for (int i = 0; i < count; i++) {
            // while it forms, the old swarm shards rush in to the chest
            float spread = 1 + (1 - PrismaticFxHelper.easeOutCubic(form)) * 2.5F;
            Vec3 at = heart.add(swarmPoint(entity.getId(), i, t * 0.6F, 2.2F * spread));
            FacetShardMesh.drawAt(pose, buffers, at, 0.22F, t * 3 + i * 30, t + i * 50, shardColor(i), 0.7F,
                    LightTexture.FULL_BRIGHT);
        }
    }

    // ---------------------------------------------------------------- warnings

    private void renderTelegraphs(TheThousandFacetsEntity entity, float pt, PoseStack pose, MultiBufferSource buffers, Vec3 origin) {
        int attack = entity.attack();
        if (attack == TheThousandFacetsEntity.NONE) return;
        float age = entity.attackAge(pt);
        FacetsFightData fight = entity.fight();
        var out = PrismaticLightGeometry.light(buffers);
        double yaw = Math.toRadians(entity.getViewYRot(pt));
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        switch (attack) {
            case TheThousandFacetsEntity.POUND -> {
                if (age >= 20) return;
                Vec3 slam = forward.scale(3);
                float grow = PrismaticFxHelper.clamp01(age / 20F);
                pose.pushPose();
                pose.translate(slam.x, 0.05, slam.z);
                PrismaticLightGeometry.halo(pose, out, 2.6, 0.14, 0, 56, PrismaticPalette.FESTIVAL_MAGENTA, 0.3F + 0.5F * grow);
                PrismaticLightGeometry.halo(pose, out, 2.6 * grow, 0.1, 0.01, 56, 0xFFFFFF, 0.55F);
                pose.popPose();
            }
            case TheThousandFacetsEntity.RAIN -> {
                for (TheThousandFacetsEntity.RainStrike strike : entity.rainStrikes()) {
                    float left = strike.tick() - age;
                    if (left < -2) continue;
                    Vec3 at = strike.pos().subtract(origin);
                    pose.pushPose();
                    pose.translate(at.x, at.y + 0.05, at.z);
                    float warn = PrismaticFxHelper.clamp01(1 - left / fight.shardRain().warnTicks());
                    // The falling shard below switches render type, which ends the previous buffer; fetch it fresh.
                    PrismaticLightGeometry.halo(pose, PrismaticLightGeometry.light(buffers),TheThousandFacetsEntity.RAIN_RADIUS - 0.1, 0.1, 0, 32,
                            PrismaticPalette.ELECTRIC_CYAN, 0.25F + 0.55F * warn);
                    if (left < 10 && left > 0) {
                        float h = left / 10F;
                        FacetShardMesh.drawAt(pose, buffers, new Vec3(0, 9 * h * h + 0.4, 0), 1.3F, 0, 180,
                                PrismaticPalette.ELECTRIC_CYAN, 0.95F, LightTexture.FULL_BRIGHT);
                    }
                    pose.popPose();
                }
            }
            case TheThousandFacetsEntity.SWEEP -> {
                FacetsFightData.Sweep sweep = fight.sweep();
                if (age >= sweep.windupTicks()) return;
                Vec3 to = entity.attackPos().subtract(origin);
                double centre = Math.atan2(to.z, to.x);
                double half = Math.toRadians(sweep.arcDegrees() / 2);
                float grow = PrismaticFxHelper.clamp01(age / sweep.windupTicks());
                int steps = 28;
                for (int s = 0; s < steps; s++) {
                    double a = centre - half + 2 * half * s / steps;
                    double b = centre - half + 2 * half * (s + 1) / steps;
                    PrismaticLightGeometry.quad(pose, out, PrismaticLightGeometry.polar(0.8, a, 0.05),
                            PrismaticLightGeometry.polar(sweep.reach(), a, 0.05), PrismaticLightGeometry.polar(sweep.reach(), b, 0.05),
                            PrismaticLightGeometry.polar(0.8, b, 0.05), PrismaticPalette.FESTIVAL_MAGENTA, 0.12F + 0.25F * grow);
                }
                pose.pushPose();
                PrismaticLightGeometry.halo(pose, out, sweep.reach() * grow, 0.08, 0.06, 48, 0xFFFFFF, 0.25F);
                pose.popPose();
            }
            default -> { }
        }
    }

    // ---------------------------------------------------------------- death

    private void renderDeath(TheThousandFacetsEntity entity, float pt, PoseStack pose, MultiBufferSource buffers, Vec3 heart) {
        float age = entity.deathTime + pt;
        int hold = PrismaticBossEntity.whitePointTick();
        float floor = (float) (TheThousandFacetsEntity.groundY(entity.level(), entity.getX(), entity.getY() + 0.5, entity.getZ())
                - entity.getY());
        float fade = 1 - PrismaticFxHelper.clamp01((age - 40) / 20F);
        if (fade > 0) {
            // beat 1: everything that is not the heart falls as glass rain
            boolean giant = entity.getPhase() >= 3;
            List<Vec3> pieces = giant ? giantPieces() : null;
            int count = giant ? Math.min(pieces.size(), BossDeathRenderFx.budget(pieces.size()))
                    : Math.max(12, BossDeathRenderFx.budget(SWARM));
            float start = entity.tickCount - entity.deathTime;
            pose.pushPose();
            // the giant's pieces turn with its body, as the model does
            if (giant) pose.mulPose(Axis.YP.rotationDegrees(180 - entity.yBodyRot));
            for (int i = 0; i < count; i++) {
                Vec3 from = giant ? pieces.get(i) : heart.add(swarmPoint(entity.getId(), i, start, 1));
                RandomSource random = RandomSource.create(entity.getId() * 17L + i);
                Vec3 velocity = new Vec3(random.nextGaussian() * 0.06, random.nextDouble() * 0.08, random.nextGaussian() * 0.06);
                Vec3 at = FacetShardMesh.fall(from, velocity, age, floor + 0.08F);
                float spin = age < 30 ? age * (6 + i % 7) : 30 * (6 + i % 7);
                FacetShardMesh.drawAt(pose, buffers, at, giant ? 0.5F : 0.36F, spin + i * 47, spin * 0.6F + i * 29, shardColor(i),
                        0.92F * fade, LightTexture.FULL_BRIGHT);
            }
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(heart.x, heart.y, heart.z);
        if (age >= hold) {
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            PrismaticLightGeometry.glow(pose, buffers, 0.74F, 0xFFE8FF, 0.74F);
            PrismaticLightGeometry.glow(pose, buffers, 0.21F, 0xFFFFFF, 1);
        } else {
            BossDeathRenderFx.buildup(pose, buffers, entity, age, 0.90F);
        }
        pose.popPose();
    }

    /** Centres of the giant's cubes in entity space (blocks), read once from the baked model: the glass rain's start points. */
    private static List<Vec3> giantPieces() {
        if (giantPieces != null) return giantPieces;
        List<Vec3> out = new ArrayList<>();
        BakedGeoModel model = GeckoLibCache.getBakedModels().get(GEO);
        if (model != null) {
            for (GeoBone bone : model.topLevelBones()) collect(bone, out, false);
        }
        if (out.isEmpty()) {
            RandomSource random = RandomSource.create(7);
            for (int i = 0; i < 90; i++) out.add(new Vec3(random.nextGaussian() * 1.2, 1 + random.nextDouble() * 6.5, random.nextGaussian() * 0.8));
        }
        giantPieces = out;
        return out;
    }

    private static void collect(GeoBone bone, List<Vec3> out, boolean inGiant) {
        boolean giant = inGiant || bone.getName().equals("giant");
        if (giant) {
            for (GeoCube cube : bone.getCubes()) {
                float x = 0, y = 0, z = 0;
                int n = 0;
                for (GeoQuad quad : cube.quads()) {
                    if (quad == null) continue;
                    for (GeoVertex v : quad.vertices()) {
                        Vector3f p = v.position();
                        x += p.x();
                        y += p.y();
                        z += p.z();
                        n++;
                    }
                }
                if (n > 0) out.add(new Vec3(x / n, y / n, z / n));
            }
        }
        for (GeoBone child : bone.getChildBones()) collect(child, out, giant);
    }
}
