package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossDeathBurstEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper.clamp01;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper.easeOutCubic;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.light;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.polar;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.quad;

public final class PrismaticBossDeathBurstRenderer extends EntityRenderer<PrismaticBossDeathBurstEntity> {
    public PrismaticBossDeathBurstRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PrismaticBossDeathBurstEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        float age = entity.age() + partialTick;
        switch (entity.style()) {
            case CHOIR -> ChoirEclipseFx.burst(pose, buffers, entity, age);
            case HYPERFOLD -> HyperfoldDeathFx.burst(pose, buffers, entity, age);
            case FACETS -> facets(entity, age, pose, buffers);
        }
    }

    /** The Thousand Facets' blast: shell bands, the ground shockwave, pillars, shrapnel and its own shards. */
    private void facets(PrismaticBossDeathBurstEntity entity, float age, PoseStack pose, MultiBufferSource buffers) {
        float life = age / entity.lifetime();
        float fade = clamp01(1 - life);
        float expansion = easeOutCubic(age / 27);
        var output = light(buffers);

        if (age < 30) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(16 + age * 2.2F));
            pose.mulPose(Axis.YP.rotationDegrees(age * 3));
            BossDeathRenderFx.sphereBands(pose, output, 0.55F + expansion * 17.0F, age, (1 - age / 30) * 0.93F);
            pose.popPose();
        }

        float floor = entity.ground();
        if (Float.isFinite(floor)) {
            KaleidoscopeDomainRenderer.renderDeathShockwave(pose, buffers, floor, 0.55F + expansion * 17.6F, fade);
        }

        output = light(buffers);
        pillars(pose, output, age, Float.isFinite(floor) ? floor : -3.4F, fade);
        shrapnel(pose, output, entity, age, fade);
        FacetShardMesh.burstShards(pose, buffers, entity.getId(), age, fade, entity.ground());

        if (age < 14) {
            pose.pushPose();
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            PrismaticLightGeometry.glow(pose, buffers, 1.5F + age * 0.56F, 0xFFFFFF,
                    Math.max(0, 1 - age / 12));
            PrismaticLightGeometry.glow(pose, buffers, 4.5F + age * 0.71F, 0xFFC892,
                    0.54F * Math.max(0, 1 - age / 14));
            pose.popPose();
        }
    }

    private static void pillars(PoseStack pose, VertexConsumer output, float age, float floor, float fade) {
        double reach = 3.5 + easeOutCubic(age / 19) * 4.0;
        for (int i = 0; i < 7; i++) {
            double angle = i * Math.TAU / 7 + 0.07 * i;
            Vec3 foot = polar(reach, angle, floor);
            double height = 4.4 + easeOutCubic(age / 9) * (9 + 0.65 * (i % 4));
            Vec3 tip = foot.add(polar(0.8 + age * 0.015, angle, height));
            double width = 0.18 + 0.77 * fade;
            beam(pose, output, foot, tip, width, SPECTRUM[i], fade * fade * 0.30F);
            beam(pose, output, foot, tip, width * 0.24, SPECTRUM[i], fade * 0.64F);
            beam(pose, output, foot, tip, width * 0.085, 0xFFF8E0, fade * fade * 0.84F);
            for (int j = 0; j < 3; j++) {
                Vec3 out = foot.add(polar(width * 1.45, angle + 2.4 * j + age * 0.08, 0));
                beam(pose, output, out, tip.add(0, -height * (j + 1) / 5, 0), width * 0.13, SPECTRUM[(i + j + 1) % 7], fade * 0.40F);
            }
        }
    }

    private static void shrapnel(PoseStack pose, VertexConsumer output, PrismaticBossDeathBurstEntity entity, float age, float fade) {
        int count = BossDeathRenderFx.budget(PrismaticClientConfig.BOSS_DEATH_SHARDS.get());
        RandomSource random = RandomSource.create(entity.getId() * 6187L);
        for (int i = 0; i < count; i++) {
            Vec3 velocity = BossDeathRenderFx.direction(random).scale(0.24 + random.nextFloat() * 0.76).add(0, 0.18, 0);
            float size = 0.035F + random.nextFloat() * 0.16F;
            float spin = 6 + random.nextFloat() * 16;
            Vec3 at = velocity.scale(age).add(0, -age * age * 0.011, 0);
            if (Float.isFinite(entity.ground()) && at.y < entity.ground()) continue;
            float alpha = fade * (0.68F + 0.32F * (float) Math.sin(i * 22 + age * 0.61));
            int color = SPECTRUM[i % 7];
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(age * spin + i * 3.1F));
            pose.mulPose(Axis.XP.rotationDegrees(age * spin * 0.8F + i * 27));
            Vec3 tip = new Vec3(size * 1.9, size * 0.8, 0);
            Vec3 heel = new Vec3(-size, -size * 0.66, 0);
            quad(pose, output, tip, new Vec3(-size, size * 0.58, 0), heel, heel, color, alpha * 0.68F);
            beam(pose, output, tip, heel, 0.012, 0xFFF9E5, alpha * 0.65F);
            pose.popPose();
        }
    }

    @Override public ResourceLocation getTextureLocation(PrismaticBossDeathBurstEntity entity) { return PrismaticShaders.FALLBACK_TEXTURE; }
}
