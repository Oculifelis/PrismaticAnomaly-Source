package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtil;

/**
 * One glass shard of the Thousand Facets, drawn many times: the swarm, the fists, the wall, the wave, the rain, the
 * death glass rain and the necklace orbit. The shape is {@code geo/facet_shard.geo.json} with
 * {@code textures/entity/facet_shard.png} and its glowmask; the colour tints each shard. Without the model it falls
 * back to a plain light diamond, so a missing file never breaks the fight.
 */
public final class FacetShardMesh {
    public static final ResourceLocation MODEL = PrismaticAnomalyMod.id("geo/facet_shard.geo.json");
    public static final ResourceLocation TEXTURE = PrismaticAnomalyMod.id("textures/entity/facet_shard.png");
    public static final ResourceLocation GLOWMASK = PrismaticAnomalyMod.id("textures/entity/facet_shard_glowmask.png");

    private FacetShardMesh() {}

    /** One shard at the pose origin, about one block long at scale 1, pointing up its local y. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, int rgb, float alpha, int light) {
        if (alpha <= 0.01F) return;
        BakedGeoModel model = GeckoLibCache.getBakedModels().get(MODEL);
        if (model == null) {
            VertexConsumer out = PrismaticLightGeometry.light(buffers);
            PrismaticLightGeometry.diamond(pose, out, 0.22, 0.9, rgb, alpha);
            return;
        }
        int a = Math.round(Math.max(0, Math.min(1, alpha)) * 255);
        int argb = a << 24 | (rgb & 0xFFFFFF);
        // geo units: the model is drawn as the entity renderer draws it, a 16 px block per unit
        VertexConsumer base = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        for (GeoBone bone : model.topLevelBones()) bone(pose, base, bone, argb, light);
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOWMASK));
        int glowArgb = a << 24 | 0xFFFFFF;
        for (GeoBone bone : model.topLevelBones()) bone(pose, glow, bone, glowArgb, LightTexture.FULL_BRIGHT);
    }

    private static void bone(PoseStack pose, VertexConsumer out, GeoBone bone, int argb, int light) {
        if (bone.isHidden()) return;
        pose.pushPose();
        RenderUtil.prepMatrixForBone(pose, bone);
        for (GeoCube cube : bone.getCubes()) {
            pose.pushPose();
            RenderUtil.translateToPivotPoint(pose, cube);
            RenderUtil.rotateMatrixAroundCube(pose, cube);
            RenderUtil.translateAwayFromPivotPoint(pose, cube);
            PoseStack.Pose last = pose.last();
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) continue;
                Vector3f n = quad.normal();
                for (GeoVertex v : quad.vertices()) {
                    Vector3f p = v.position();
                    out.addVertex(last, p.x(), p.y(), p.z()).setColor(argb).setUv(v.texU(), v.texV())
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, n.x(), n.y(), n.z());
                }
            }
            pose.popPose();
        }
        for (GeoBone child : bone.getChildBones()) bone(pose, out, child, argb, light);
        pose.popPose();
    }

    /** A shard at {@code at} (pose space), turned by the two spins, scaled by {@code size}. */
    public static void drawAt(PoseStack pose, MultiBufferSource buffers, Vec3 at, float size, float spinY, float spinX,
                              int rgb, float alpha, int light) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(spinY));
        pose.mulPose(Axis.XP.rotationDegrees(spinX));
        pose.scale(size, size, size);
        draw(pose, buffers, rgb, alpha, light);
        pose.popPose();
    }

    /**
     * Glass that falls from {@code from} with gravity, bounces once or twice on {@code floor} and fades: the death
     * glass rain. Returns the position at {@code time} ticks.
     */
    public static Vec3 fall(Vec3 from, Vec3 velocity, float time, float floor) {
        final double g = 0.04;
        double x = from.x + velocity.x * time, z = from.z + velocity.z * time;
        double vy = velocity.y, y0 = from.y, t = time;
        if (!Float.isFinite(floor)) return new Vec3(x, y0 + vy * t - g * t * t, z);
        for (int bounce = 0; bounce < 3; bounce++) {
            // y0 + vy*s - g*s^2 = floor
            double disc = vy * vy + 4 * g * (y0 - floor);
            double hit = disc < 0 ? Double.MAX_VALUE : (vy + Math.sqrt(disc)) / (2 * g);
            if (t <= hit || bounce == 2) {
                double y = y0 + vy * Math.min(t, hit) - g * Math.min(t, hit) * Math.min(t, hit);
                return new Vec3(x, Math.max(floor, y), z);
            }
            double impact = vy - 2 * g * hit;
            t -= hit;
            y0 = floor;
            vy = -impact * 0.32;
        }
        return new Vec3(x, floor, z);
    }

    /** The blast's shards: the heart's glass thrown out in every direction, falling back and fading. */
    public static void burstShards(PoseStack pose, MultiBufferSource buffers, int id, float age, float fade, float ground) {
        int count = BossDeathRenderFx.budget(PrismaticClientConfig.BOSS_DEATH_SHARDS.get() / 2);
        RandomSource random = RandomSource.create(id * 7919L);
        float floor = Float.isFinite(ground) ? ground : Float.NaN;
        for (int i = 0; i < count; i++) {
            Vec3 velocity = BossDeathRenderFx.direction(random).scale(0.35 + random.nextFloat() * 0.55).add(0, 0.25, 0);
            float size = 0.25F + random.nextFloat() * 0.45F;
            float spin = 8 + random.nextFloat() * 18;
            Vec3 at = fall(Vec3.ZERO, velocity, age, floor);
            int color = PrismaticLightGeometry.SPECTRUM[i % 7];
            drawAt(pose, buffers, at, size, age * spin + i * 41, age * spin * 0.7F + i * 17, color, fade * 0.9F,
                    LightTexture.FULL_BRIGHT);
        }
    }
}
