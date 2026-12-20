package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.HyperfoldGeometry;
import com.oculifelis.prismaticanomaly.entity.boss.HyperfoldBossEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class HyperfoldBossRenderer extends EntityRenderer<HyperfoldBossEntity> {
    public HyperfoldBossRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HyperfoldBossEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.isDeadOrDying()) {
            renderDeath(entity, partialTick, poseStack, buffer);
            return;
        }
        float t = entity.tickCount + partialTick;
        PrismaticSkyAtmosphere.pulseSky(PrismaticFxHelper.rainbowRgb(t * 0.015F), 0.45F, 0.97F);

        // A move: the shape folds in on itself and spins up while light gathers in the core, then it unfolds past
        // its size as the attack leaves and rings back.
        int kind = entity.shownMove();
        int windup = HyperfoldBossEntity.windup(kind);
        float age = entity.shownAge(partialTick);
        float size = 1, spin = 0, charge = 0, flash = 0;
        if (kind != 0 && age >= 0 && age < windup + HyperfoldBossEntity.UNFOLD) {
            if (age < windup) {
                float u = age / windup;
                float e = u * u * (3 - 2 * u);
                size = 1 - 0.2F * e;
                spin = 14F * u * u * u;
                charge = u * u;
            } else {
                float u = (age - windup) / HyperfoldBossEntity.UNFOLD;
                size = 1 + 0.32F * (1 - u) * (1 - u) * (float) Math.cos(u * 7.5F);
                spin = 14F + 6F * (1 - (1 - u) * (1 - u));
                flash = 1 - u;
            }
        }
        float scale = HyperfoldGeometry.BOSS_SCALE * size;
        poseStack.pushPose();
        poseStack.translate(0, HyperfoldGeometry.centerHeight(HyperfoldGeometry.BOSS_SCALE, t), 0);
        HyperfoldRenderHelper.renderHyperfold(poseStack, buffer, scale, t + spin, 0.96F);
        if (charge > 0 || flash > 0) {
            int col = moveColor(kind);
            float r = HyperfoldGeometry.radius(HyperfoldGeometry.BOSS_SCALE);
            poseStack.pushPose();
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            PrismaticFxHelper.renderGlowBillboard(poseStack, buffer, r * (0.25F + 0.45F * charge + 1.1F * flash), col, Math.min(1, 0.25F + 0.6F * charge + 0.7F * flash));
            PrismaticFxHelper.renderGlowBillboard(poseStack, buffer, r * (0.1F + 0.25F * charge + 0.5F * flash), 0xFFFFFF, 0.5F * charge + 0.9F * flash);
            poseStack.popPose();
        }
        poseStack.popPose();

        if (kind == HyperfoldBossEntity.COLLAPSE && age >= 0 && age < windup + 6) {
            // the collapse's reach, on the ground: the edge brightens while a second ring closes in on the shape
            double y = Mth.lerp(partialTick, entity.yo, entity.getY());
            int ground = entity.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(entity.getX()), Mth.floor(entity.getZ()));
            float edge = (float) HyperfoldBossEntity.COLLAPSE_RADIUS;
            float u = Math.min(1, age / windup);
            float fade = age < windup ? 1 : 1 - (age - windup) / 6F;
            poseStack.pushPose();
            poseStack.translate(0, Math.min(0, ground - y) + 0.06, 0);
            PrismaticFxHelper.renderRing(poseStack, buffer, edge - 0.4F, edge, 0, PrismaticPalette.ELECTRIC_CYAN, (0.35F + 0.55F * u) * fade);
            PrismaticFxHelper.renderRing(poseStack, buffer, 0, Math.max(0.6F, edge * (1 - u)), 0, 0xFFFFFF, 0.7F * u * fade);
            poseStack.popPose();
        }
    }

    private static int moveColor(int kind) {
        return switch (kind) {
            case HyperfoldBossEntity.LASH, HyperfoldBossEntity.COLLAPSE -> PrismaticPalette.ELECTRIC_CYAN;
            case HyperfoldBossEntity.VOLLEY -> PrismaticPalette.ASTRAL_GOLD;
            case HyperfoldBossEntity.PRISMS -> PrismaticPalette.FESTIVAL_MAGENTA;
            default -> 0xB026FF;
        };
    }

    private void renderDeath(HyperfoldBossEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        HyperfoldDeathFx.render(entity, partialTick, pose, buffers);
    }

    @Override
    public ResourceLocation getTextureLocation(HyperfoldBossEntity entity) {
        return PrismaticShaders.SINGULARITY_FALLBACK_TEXTURE;
    }
}
