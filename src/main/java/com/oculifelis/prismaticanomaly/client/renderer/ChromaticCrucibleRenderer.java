package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.ChromaticCrucibleEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/**
 * Acid crater: a dark raised lip around a pool of bubbling rainbow acid. The surface ripples and
 * sloshes, droplets arc out and splash back down, bubbles swell and burst, and moving mobs throw up splashes.
 */
public class ChromaticCrucibleRenderer extends EntityRenderer<ChromaticCrucibleEntity> {
    private static final int RINGS = 9;
    private static final int SEGS = 36;
    private static final int DROPLETS = 22;
    private static final int BUBBLES = 14;
    private static final float GRAVITY = 0.04F;
    private static final float SURFACE_Y = 0.14F;
    private static final int RIM_DARK = 0x1A1030;

    public ChromaticCrucibleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(ChromaticCrucibleEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ChromaticCrucibleEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        float full = entity.getRadius();
        int end = ChromaticCrucibleEntity.MAX_DURATION;
        float open = PrismaticFxHelper.easeOutCubic(t / ChromaticCrucibleEntity.BUILDUP_END);
        float climax = PrismaticFxHelper.clamp01((t - (end - 20.0F)) / 20.0F);
        float radius = full * (0.35F + 0.65F * open);

        if (entity.tickCount == 1) {
            PrismaticCameraShake.trigger(0.55F, 6);
        } else if (entity.tickCount == ChromaticCrucibleEntity.BUILDUP_END) {
            PrismaticCameraShake.trigger(0.95F, 10);
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.ACID_GREEN, 0.42F, 0.98F);
            PrismaticScreenFx.triggerFlash(PrismaticPalette.ACID_GREEN, 0.24F, 0.10F);
        } else if (entity.tickCount == end - 1) {
            PrismaticCameraShake.trigger(1.9F, 16);
            PrismaticScreenFx.triggerFlash(PrismaticPalette.ELECTRIC_CYAN, 0.52F, 0.20F);
        }

        float pool = radius * 0.9F;
        renderLip(poseStack, buffer, pool, radius, t);
        renderSurface(poseStack, buffer, pool, t, open, climax);
        renderBubbles(poseStack, buffer, pool, t, open);
        renderDroplets(poseStack, buffer, pool, t, open, climax);
        renderMobSplashes(entity, poseStack, buffer, pool, t);

        // Finale surge: a rainbow acid geyser climbs out of the middle.
        if (climax > 0.0F) {
            float h = 1.0F + climax * climax * 9.0F;
            PrismaticFxHelper.renderTaperedBeamCylinder(poseStack, buffer, h, pool * 0.18F * (0.5F + climax), 0.25F,
                    PrismaticFxHelper.rainbowRgb(t * 0.05F), 0.6F * climax, t * 9.0F);
            poseStack.pushPose();
            poseStack.translate(0.0, h, 0.0);
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            GeoShapes.billboard(poseStack, buffer, 0.8F + climax * 2.2F, PrismaticPalette.ACID_GREEN, 0.7F * climax);
            poseStack.popPose();
        }
    }

    /** Wave height of the acid at a point; shared by the surface, bubbles and splashes. */
    private static float wave(float rho, float theta, float t, float pool, float climax) {
        float ripple = 0.06F * (float) Math.sin(rho * 2.4F - t * 0.32F);
        float slosh = 0.09F * (rho / pool) * (float) Math.sin(theta + t * 0.11F) * (float) Math.cos(t * 0.07F);
        float chop = 0.025F * (float) Math.sin(theta * 5.0F + rho * 3.1F + t * 0.5F);
        float bulge = climax * 0.6F * (1.0F - rho / pool);
        return SURFACE_Y + ripple + slosh + chop + bulge;
    }

    private static int acidColor(float rho, float theta, float t) {
        int rainbow = PrismaticFxHelper.rainbowRgb(t * 0.012F + rho * 0.07F + theta * 0.08F);
        return GeoShapes.mix(rainbow, PrismaticPalette.ACID_GREEN, 0.4F);
    }

    /** Raised dark lip with a lit inner slope running down to the acid. */
    private void renderLip(PoseStack poseStack, MultiBufferSource buffer, float pool, float radius, float t) {
        PoseStack.Pose pose = poseStack.last();
        float rimR = radius * 1.04F, outR = radius * 1.2F;
        int a = GeoShapes.alpha(0.9F);
        // One render type at a time: all the glass, then all the glow.
        VertexConsumer g = GeoShapes.glass(buffer);
        int inner = GeoShapes.mix(RIM_DARK, PrismaticPalette.ACID_GREEN, 0.25F);
        for (int s = 0; s < SEGS; s++) {
            float a0 = (float) (Math.PI * 2 * s / SEGS), a1 = (float) (Math.PI * 2 * (s + 1) / SEGS);
            float lip0 = 0.42F + 0.08F * (float) Math.sin(a0 * 7.0F), lip1 = 0.42F + 0.08F * (float) Math.sin(a1 * 7.0F);
            Vector3f in0 = ring(pool, a0, SURFACE_Y - 0.04F), in1 = ring(pool, a1, SURFACE_Y - 0.04F);
            Vector3f top0 = ring(rimR, a0, lip0), top1 = ring(rimR, a1, lip1);
            Vector3f out0 = ring(outR, a0, 0.02F), out1 = ring(outR, a1, 0.02F);
            GeoShapes.quad(g, pose, in0, in1, top1, top0, inner, a);
            GeoShapes.quad(g, pose, top0, top1, out1, out0, RIM_DARK, a);
        }
        VertexConsumer e = GeoShapes.glow(buffer);
        for (int s = 0; s < SEGS; s++) {
            float a0 = (float) (Math.PI * 2 * s / SEGS), a1 = (float) (Math.PI * 2 * (s + 1) / SEGS);
            // Glowing stain line where the acid licks the slope.
            int stain = acidColor(pool, a0, t);
            GeoShapes.edge(e, pose, ring(pool * 1.02F, a0, SURFACE_Y + 0.05F), ring(pool * 1.02F, a1, SURFACE_Y + 0.05F),
                    new Vector3f(0, 1, 0), 0.05F, stain, GeoShapes.alpha(0.7F));
        }
    }

    private static Vector3f ring(float r, float ang, float y) {
        return new Vector3f((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
    }

    /** Polar grid of the acid surface with ripples, slosh and a glowing sheen. */
    private void renderSurface(PoseStack poseStack, MultiBufferSource buffer, float pool, float t, float open, float climax) {
        PoseStack.Pose pose = poseStack.last();
        int fillA = GeoShapes.alpha(0.82F);
        int sheenA = GeoShapes.alpha(0.22F + 0.2F * climax);
        // Pass 0 fills the acid with glass, pass 1 lays the sheen on with glow (one render type at a time).
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer vc = pass == 0 ? GeoShapes.glass(buffer) : GeoShapes.glow(buffer);
            for (int ri = 0; ri < RINGS; ri++) {
                float r0 = pool * ri / RINGS, r1 = pool * (ri + 1) / RINGS;
                for (int s = 0; s < SEGS; s++) {
                    float a0 = (float) (Math.PI * 2 * s / SEGS), a1 = (float) (Math.PI * 2 * (s + 1) / SEGS);
                    Vector3f p00 = ring(r0, a0, wave(r0, a0, t, pool, climax));
                    Vector3f p01 = ring(r0, a1, wave(r0, a1, t, pool, climax));
                    Vector3f p11 = ring(r1, a1, wave(r1, a1, t, pool, climax));
                    Vector3f p10 = ring(r1, a0, wave(r1, a0, t, pool, climax));
                    float lift = (p00.y + p11.y) * 0.5F - SURFACE_Y;
                    int col = GeoShapes.shade(acidColor((r0 + r1) * 0.5F, a0, t), 0.75F + lift * 2.5F);
                    if (pass == 0) {
                        GeoShapes.quad(vc, pose, p00, p10, p11, p01, col, fillA);
                    } else if (lift > 0.06F) {
                        GeoShapes.quad(vc, pose, p00, p10, p11, p01, 0xFFFFFF, GeoShapes.alpha(Math.min(0.35F, (lift - 0.06F) * 3.0F) * open));
                    } else {
                        GeoShapes.quad(vc, pose, p00, p10, p11, p01, col, sheenA);
                    }
                }
            }
        }
    }

    /** Cheap repeatable noise in [0,1). */
    private static float hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65536.0F;
    }

    /** Bubbles swell out of the acid and burst into a ring of spray. */
    private void renderBubbles(PoseStack poseStack, MultiBufferSource buffer, float pool, float t, float open) {
        for (int i = 0; i < BUBBLES; i++) {
            float period = 22.0F + 18.0F * hash(i, 7);
            float local = t + hash(i, 3) * period;
            int cycle = (int) (local / period);
            float p = (local - cycle * period) / period;
            float rho = (float) Math.sqrt(hash(i, cycle * 2 + 1)) * pool * 0.88F;
            float th = hash(i, cycle * 2 + 2) * (float) (Math.PI * 2);
            float x = (float) Math.cos(th) * rho, z = (float) Math.sin(th) * rho;
            float y = wave(rho, th, t, pool, 0.0F);
            float size = (0.18F + 0.28F * hash(i, 11)) * open;
            int col = acidColor(rho, th, t);
            poseStack.pushPose();
            poseStack.translate(x, y, z);
            if (p < 0.8F) {
                float grow = p / 0.8F;
                float br = size * grow;
                poseStack.translate(0.0, br * 0.3F, 0.0);
                PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, br, 5, 8, GeoShapes.mix(col, 0xFFFFFF, 0.35F), 0.55F);
            } else {
                float pop = (p - 0.8F) / 0.2F;
                PrismaticFxHelper.renderRing(poseStack, buffer, size * (0.4F + pop * 2.2F), size * (0.6F + pop * 2.6F), 16, 0xFFFFFF, (1.0F - pop) * 0.8F);
                for (int k = 0; k < 5; k++) {
                    float ka = k * 1.2566F + hash(i, k) * 0.6F;
                    float out = size * (0.5F + pop * 2.0F);
                    float up = size * 4.0F * pop * (1.0F - pop) + 0.05F;
                    poseStack.pushPose();
                    poseStack.translate(Math.cos(ka) * out, up, Math.sin(ka) * out);
                    PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.05F, 0.08F, 0.05F, col, 0.9F * (1.0F - pop));
                    poseStack.popPose();
                }
            }
            poseStack.popPose();
        }
    }

    /** Droplets thrown up in arcs that splash back down with a crown. */
    private void renderDroplets(PoseStack poseStack, MultiBufferSource buffer, float pool, float t, float open, float climax) {
        float cycleLen = 32.0F;
        int count = DROPLETS + (int) (climax * 18.0F);
        for (int i = 0; i < count; i++) {
            float local = t + hash(i, 91) * cycleLen;
            int cycle = (int) (local / cycleLen);
            float age = local - cycle * cycleLen;
            float rho = (float) Math.sqrt(hash(i, cycle + 13)) * pool * 0.85F;
            float th = hash(i, cycle + 29) * (float) (Math.PI * 2);
            float vy = (0.3F + 0.22F * hash(i, cycle + 41)) * (0.6F + 0.4F * open + climax * 0.6F);
            float vh = 0.03F + 0.07F * hash(i, cycle + 53);
            float flight = 2.0F * vy / GRAVITY;
            float x0 = (float) Math.cos(th) * rho, z0 = (float) Math.sin(th) * rho;
            float dx = (float) Math.cos(th), dz = (float) Math.sin(th);
            int col = acidColor(rho, th, t + i);
            if (age < flight) {
                float y = SURFACE_Y + vy * age - 0.5F * GRAVITY * age * age;
                float x = x0 + dx * vh * age, z = z0 + dz * vh * age;
                poseStack.pushPose();
                poseStack.translate(x, y, z);
                float vyNow = vy - GRAVITY * age;
                float stretch = 1.0F + Math.abs(vyNow) * 2.0F;
                PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.08F, 0.08F * stretch, 0.08F, col, 0.95F);
                poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
                GeoShapes.billboard(poseStack, buffer, 0.22F, col, 0.55F);
                poseStack.popPose();
            } else {
                float since = (age - flight) / 8.0F;
                if (since >= 1.0F) continue;
                float lx = x0 + dx * vh * flight, lz = z0 + dz * vh * flight;
                splashCrown(poseStack, buffer, lx, groundAt(lx, lz, pool, t), lz, 0.35F, since, col, i);
            }
        }
    }

    /** Height where a droplet lands: the acid inside the pool, the ground outside it. */
    private static float groundAt(float x, float z, float pool, float t) {
        float rho = (float) Math.sqrt(x * x + z * z);
        if (rho > pool) return 0.03F;
        return wave(rho, (float) Math.atan2(z, x), t, pool, 0.0F);
    }

    /** A ring of spray and a few upward flecks, {@code p} running 0 to 1. */
    private void splashCrown(PoseStack poseStack, MultiBufferSource buffer, float x, float y, float z, float size, float p, int col, int seed) {
        poseStack.pushPose();
        poseStack.translate(x, y + 0.02F, z);
        PrismaticFxHelper.renderRing(poseStack, buffer, size * (0.2F + p * 1.6F), size * (0.45F + p * 1.9F), 14, col, (1.0F - p) * 0.85F);
        for (int k = 0; k < 6; k++) {
            float ka = k * 1.0472F + hash(seed, k + 5) * 0.5F;
            float out = size * (0.3F + p * 1.5F);
            float up = size * 3.2F * p * (1.0F - p);
            poseStack.pushPose();
            poseStack.translate(Math.cos(ka) * out, up, Math.sin(ka) * out);
            PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.045F, 0.1F, 0.045F, k % 2 == 0 ? 0xFFFFFF : col, 0.9F * (1.0F - p));
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    /** Mobs wading through the acid kick up crowns of spray around their feet. */
    private void renderMobSplashes(ChromaticCrucibleEntity entity, PoseStack poseStack, MultiBufferSource buffer, float pool, float t) {
        AABB box = new AABB(entity.getX() - pool, entity.getY() - 1.0, entity.getZ() - pool,
                entity.getX() + pool, entity.getY() + 2.0, entity.getZ() + pool);
        for (LivingEntity mob : entity.level().getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            float x = (float) (mob.getX() - entity.getX()), z = (float) (mob.getZ() - entity.getZ());
            if (x * x + z * z > pool * pool) continue;
            double vx = mob.getX() - mob.xo, vz = mob.getZ() - mob.zo;
            float speed = (float) Math.sqrt(vx * vx + vz * vz);
            float size = mob.getBbWidth() * 0.6F + Math.min(0.6F, speed * 3.0F);
            int col = acidColor((float) Math.sqrt(x * x + z * z), (float) Math.atan2(z, x), t);
            float y = groundAt(x, z, pool, t);
            // A wake ring always sits at the feet; moving mobs add a looping crown of spray.
            poseStack.pushPose();
            poseStack.translate(x, y + 0.03F, z);
            float pulse = (t * 0.08F + mob.getId() * 0.37F) % 1.0F;
            PrismaticFxHelper.renderRing(poseStack, buffer, size * (0.6F + pulse), size * (0.8F + pulse * 1.2F), 18, 0xFFFFFF, 0.5F * (1.0F - pulse));
            poseStack.popPose();
            if (speed > 0.03F) {
                float p = (t * 0.12F + mob.getId() * 0.21F) % 1.0F;
                splashCrown(poseStack, buffer, x, y, z, size, p, col, mob.getId());
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(ChromaticCrucibleEntity entity) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
