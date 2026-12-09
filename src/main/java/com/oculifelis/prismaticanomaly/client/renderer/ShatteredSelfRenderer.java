package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.PrismCrushEntity;
import com.oculifelis.prismaticanomaly.entity.spell.ShatteredSelfEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class ShatteredSelfRenderer extends EntityRenderer<ShatteredSelfEntity> {
    private final Map<ShatteredSelfEntity, List<ArrayDeque<Vec3>>> trails = new WeakHashMap<>();

    public ShatteredSelfRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ShatteredSelfEntity form, float yaw, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        if (!(form.level().getEntity(form.getOwnerId()) instanceof LivingEntity wearer)) return;
        Vec3 rendered = form.getPosition(partialTick);
        Vec3 center = wearer.getPosition(partialTick).add(0, wearer.getBbHeight() * 0.54, 0);
        float age = form.phaseAge(partialTick);
        if (form.phase() == ShatteredSelfEntity.CRACK) {
            cracks(form, poses, buffers, center.subtract(rendered), age);
            return;
        }

        boolean reform = form.phase() == ShatteredSelfEntity.REFORM;
        float reformAmount = Mth.clamp(age / ShatteredSelfEntity.REFORM_TICKS, 0, 1);
        float scale = reform ? 1.0F - reformAmount * reformAmount : 0.28F + 0.72F * Mth.clamp(age / 5.0F, 0, 1);
        float alpha = reform ? 1.0F - reformAmount * 0.65F : 1.0F;
        float facing = Mth.rotLerp(partialTick, wearer.yBodyRotO, wearer.yBodyRot);
        float swirl = form.flightAge(partialTick) + (reform ? age * age * 0.12F : 0.0F);
        List<ArrayDeque<Vec3>> history = trails.computeIfAbsent(form, key -> newTrails());
        Vec3[] positions = new Vec3[ShatteredSelfEntity.SHARDS];
        for (int i = 0; i < positions.length; i++) {
            positions[i] = center.add(ShatteredSelfEntity.shardOffset(i, swirl, facing, wearer.getDeltaMovement(), scale));
            ArrayDeque<Vec3> trail = history.get(i);
            Vec3 last = trail.peekLast();
            if (last != null && last.distanceToSqr(positions[i]) > 36) trail.clear();
            if (last == null || last.distanceToSqr(positions[i]) > 0.015) trail.addLast(positions[i]);
            while (trail.size() > 9) trail.removeFirst();
        }

        // Complete each render type's pass before changing buffers.
        for (int i = 0; i < positions.length; i++) {
            int color = PrismCrushEntity.rainbow(i);
            PrismaticFxHelper.renderRibbonTrail(poses, buffers, new ArrayList<>(history.get(i)), rendered,
                    0.10F * scale, color, 0.5F * alpha);
        }
        for (int i = 0; i < positions.length; i++) {
            int color = PrismCrushEntity.rainbow(i);
            Vec3 local = positions[i].subtract(rendered);
            poses.pushPose();
            poses.translate(local.x, local.y, local.z);
            poses.mulPose(Axis.YP.rotationDegrees(swirl * 13 + i * 51));
            poses.mulPose(Axis.ZP.rotationDegrees(swirl * 9 + i * 37));
            GeoShapes.shard(poses, buffers, 0.30F + (i % 3) * 0.045F, color, alpha);
            poses.popPose();
        }
        for (int i = 0; i < positions.length; i++) {
            Vec3 local = positions[i].subtract(rendered);
            poses.pushPose();
            poses.translate(local.x, local.y, local.z);
            poses.mulPose(entityRenderDispatcher.cameraOrientation());
            PrismaticFxHelper.renderGlowBillboard(poses, buffers, 0.28F + i % 3 * 0.035F,
                    PrismCrushEntity.rainbow(i), 0.48F * alpha);
            poses.popPose();
        }
        if (reform) {
            Vec3 local = center.subtract(rendered);
            poses.pushPose();
            poses.translate(local.x, local.y, local.z);
            float outer = 0.4F + 2.2F * PrismaticFxHelper.easeOutCubic(reformAmount);
            PrismaticFxHelper.renderRing(poses, buffers, outer * 0.94F, outer, 36,
                    PrismaticFxHelper.rainbowRgb(age * 0.12F), 0.55F * (1.0F - reformAmount));
            poses.popPose();
        }
    }

    private static void cracks(ShatteredSelfEntity form, PoseStack poses, MultiBufferSource buffers, Vec3 local, float age) {
        float opacity = 0.12F + 0.56F * Mth.clamp(age / ShatteredSelfEntity.CRACK_TICKS, 0, 1);
        poses.pushPose();
        poses.translate(local.x, local.y, local.z);
        for (int i = 0; i < ShatteredSelfEntity.SHARDS; i++) {
            double a = i * Math.PI * 2 / ShatteredSelfEntity.SHARDS;
            float x = (float) Math.cos(a) * 0.33F;
            float z = (float) Math.sin(a) * 0.33F;
            PrismaticFxHelper.renderLightningBolt(poses, buffers, x, -0.53F, z, x * 0.83F, 0.26F, z * 0.83F,
                    4, 0.12F, 0.021F, form.getId() + i * 17, PrismCrushEntity.rainbow(i), opacity);
        }
        poses.popPose();
    }

    private static List<ArrayDeque<Vec3>> newTrails() {
        List<ArrayDeque<Vec3>> result = new ArrayList<>(ShatteredSelfEntity.SHARDS);
        for (int i = 0; i < ShatteredSelfEntity.SHARDS; i++) result.add(new ArrayDeque<>());
        return result;
    }

    @Override
    public ResourceLocation getTextureLocation(ShatteredSelfEntity form) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
