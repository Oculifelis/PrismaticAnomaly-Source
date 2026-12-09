package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.entity.spell.FacetGlassWallEntity;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShardProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShardWaveEntity;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShockwaveEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Renderers for the Thousand Facets' attack pieces. All of them are drawn from {@link FacetShardMesh}. */
public final class FacetEntityRenderers {
    private FacetEntityRenderers() {}

    private abstract static class Base<T extends Entity> extends EntityRenderer<T> {
        Base(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0;
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return FacetShardMesh.TEXTURE;
        }
    }

    /** Shard Spray and Facet Fist shards: a shard pointing along its flight; a fist is a tight clump. */
    public static class Shard extends Base<FacetShardProjectile> {
        public Shard(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(FacetShardProjectile entity, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
            Vec3 v = entity.getDeltaMovement();
            float t = entity.tickCount + pt;
            pose.pushPose();
            pose.translate(0, entity.getBbHeight() * 0.5, 0);
            if (v.lengthSqr() > 1.0E-6) {
                float ry = (float) Math.toDegrees(Math.atan2(v.x, v.z));
                float rx = (float) Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, v.normalize().y))));
                pose.mulPose(Axis.YP.rotationDegrees(ry));
                pose.mulPose(Axis.XP.rotationDegrees(rx));
            }
            if (entity.isFist()) {
                RandomSource random = RandomSource.create(entity.getId());
                for (int i = 0; i < 7; i++) {
                    Vec3 off = BossDeathRenderFx.direction(random).scale(0.35);
                    FacetShardMesh.drawAt(pose, buffers, off, 0.6F, t * 9 + i * 51, i * 37, i % 2 == 0
                            ? PrismaticPalette.FESTIVAL_MAGENTA : PrismaticPalette.ELECTRIC_CYAN, 0.95F, LightTexture.FULL_BRIGHT);
                }
            } else {
                pose.mulPose(Axis.YP.rotationDegrees(t * 24));
                pose.scale(0.5F, 0.5F, 0.5F);
                FacetShardMesh.draw(pose, buffers, PrismaticLightGeometry.SPECTRUM[entity.getId() % 7], 0.95F, LightTexture.FULL_BRIGHT);
            }
            pose.popPose();
            super.render(entity, yaw, pt, pose, buffers, light);
        }
    }

    /** Glass Wall: a block-wide stack of shards behind a faint pane, rising in and shattering out. */
    public static class Wall extends Base<FacetGlassWallEntity> {
        public Wall(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(FacetGlassWallEntity entity, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
            float age = entity.tickCount + pt;
            float rise = PrismaticFxHelper.easeOutCubic(PrismaticFxHelper.clamp01(age / 6F));
            float out = PrismaticFxHelper.clamp01((entity.lifeTicks() - age) / 6F);
            float h = entity.wallHeight() * rise;
            RandomSource random = RandomSource.create(entity.getId() * 53L);
            int rows = Math.max(2, Math.round(entity.wallHeight() / 0.55F));
            for (int i = 0; i < rows * 2; i++) {
                double y = (i / 2 + 0.5) / rows * h;
                double x = (i % 2 == 0 ? -0.22 : 0.22) + random.nextGaussian() * 0.06;
                double scatter = (1 - out) * 1.5;
                Vec3 at = new Vec3(x + random.nextGaussian() * scatter, y - (1 - out) * 0.8, random.nextGaussian() * (0.08 + scatter));
                FacetShardMesh.drawAt(pose, buffers, at, 0.55F, random.nextFloat() * 360, 160 + random.nextFloat() * 40,
                        i % 3 == 0 ? PrismaticPalette.ELECTRIC_CYAN : 0xE8F4FF, 0.85F * out, LightTexture.FULL_BRIGHT);
            }
            var light2 = PrismaticLightGeometry.light(buffers);
            PrismaticLightGeometry.quad(pose, light2, new Vec3(-0.5, 0, 0), new Vec3(0.5, 0, 0), new Vec3(0.5, h, 0),
                    new Vec3(-0.5, h, 0), PrismaticPalette.ELECTRIC_CYAN, 0.12F * out);
            super.render(entity, yaw, pt, pose, buffers, light);
        }
    }

    /** Shard Wave: a row of upright shards across its width, travelling with it. */
    public static class Wave extends Base<FacetShardWaveEntity> {
        public Wave(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(FacetShardWaveEntity entity, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
            float age = entity.tickCount + pt;
            float fade = PrismaticFxHelper.clamp01((entity.lifeTicks() - age) / 5F) * PrismaticFxHelper.clamp01(age / 3F);
            Vec3 dir = entity.direction();
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            float width = entity.waveWidth();
            int count = Math.max(4, Math.round(width * 2));
            for (int i = 0; i < count; i++) {
                double s = (i + 0.5) / count - 0.5;
                double bob = Math.abs(Math.sin(age * 0.6 + i * 1.3)) * 0.25;
                Vec3 at = side.scale(s * width).add(0, 0.3 + bob, 0);
                FacetShardMesh.drawAt(pose, buffers, at, 0.7F, i * 67 + age * 4, -20 + (i % 3) * 15,
                        PrismaticLightGeometry.SPECTRUM[i % 7], 0.9F * fade, LightTexture.FULL_BRIGHT);
            }
            super.render(entity, yaw, pt, pose, buffers, light);
        }
    }

    /** Ground Pound ring: the bright shockwave band on the floor. */
    public static class Shockwave extends Base<FacetShockwaveEntity> {
        public Shockwave(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(FacetShockwaveEntity entity, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
            float r = Math.min(entity.radius(pt), entity.maxRadius());
            float fade = 1 - PrismaticFxHelper.clamp01((r - entity.maxRadius() * 0.75F) / (entity.maxRadius() * 0.25F));
            KaleidoscopeDomainRenderer.renderDeathShockwave(pose, buffers, 0.05F, r, fade);
            var out = PrismaticLightGeometry.light(buffers);
            PrismaticLightGeometry.halo(pose, out, Math.max(0, r - FacetShockwaveEntity.BAND * 0.5), FacetShockwaveEntity.BAND * 0.5,
                    0.06, 64, PrismaticPalette.FESTIVAL_MAGENTA, 0.55F * fade);
            super.render(entity, yaw, pt, pose, buffers, light);
        }

        @Override
        public boolean shouldRender(FacetShockwaveEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                    double x, double y, double z) {
            return true;
        }
    }
}
