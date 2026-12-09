package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.AstralBladeProjectile;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

public class AstralBladeRenderer extends EntityRenderer<AstralBladeProjectile> {
    private static final Map<AstralBladeProjectile, Deque<Vec3>> TRAILS = new WeakHashMap<>();

    private static final int[] PRIMARY_COLORS = {
            PrismaticPalette.ELECTRIC_CYAN,
            PrismaticPalette.ASTRAL_GOLD,
            PrismaticPalette.FESTIVAL_MAGENTA,
            PrismaticPalette.NEON_VIOLET,
            PrismaticPalette.ACID_GREEN,
            0xFFFFFF
    };

    public AstralBladeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(AstralBladeProjectile entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        int delay = entity.getLaunchDelay();
        float scale = entity.getBladeScale();
        int primary = PRIMARY_COLORS[Math.floorMod(entity.getVariant(), PRIMARY_COLORS.length)];
        int accent = (entity.getVariant() % 2 == 0) ? PrismaticPalette.ASTRAL_GOLD : PrismaticPalette.ELECTRIC_CYAN;

        Vec3 pos = entity.getPosition(partialTick);
        Deque<Vec3> trail = TRAILS.computeIfAbsent(entity, k -> new ArrayDeque<>());
        if (!entity.isEmbedded() && t >= delay) {
            if (trail.isEmpty() || trail.peekLast().distanceToSqr(pos) > 0.04) {
                trail.addLast(pos);
                while (trail.size() > 14) trail.pollFirst();
            }
            // Blazing supersonic energy ribbon trail
            PrismaticFxHelper.renderRibbonTrail(poseStack, buffer, new ArrayList<>(trail), pos, 0.34F * scale, primary, 0.90F);
            PrismaticFxHelper.renderRibbonTrail(poseStack, buffer, new ArrayList<>(trail), pos, 0.14F * scale, 0xFFFFFF, 1.0F);
        } else if (entity.isEmbedded()) {
            if (scale > 1.8F && entity.tickCount == delay + 1) {
                PrismaticCameraShake.trigger(1.6F, 14);
                PrismaticScreenFx.triggerFlash(PrismaticPalette.ASTRAL_GOLD, 0.45F, 0.18F);
            }
        }

        // Compute orientation along aimDir
        Vec3 dir = entity.getAimDir();
        float yaw = (float) (Mth.atan2(dir.x, dir.z) * (180.0 / Math.PI));
        float horiz = (float) Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        float pitch = (float) -(Mth.atan2(dir.y, horiz) * (180.0 / Math.PI));

        // Materialization slide-out animation during hover delay
        float emerge = delay > 0 ? PrismaticFxHelper.easeOutBack(t / (float) delay) : 1.0F;
        float slideOffset = (1.0F - emerge) * -1.4F * scale;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));

        // Gate of Babylon golden ripple portal behind the blade while materializing!
        if (!entity.isEmbedded() && t < delay + 8) {
            float portalAlpha = t < delay ? Math.min(1.0F, t / 3.0F) : Math.max(0.0F, 1.0F - (t - delay) / 8.0F);
            poseStack.pushPose();
            poseStack.translate(0, 0, -0.85 * scale);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 14.0F));
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.88F * scale, 0.065F * scale, 20, 5, PrismaticPalette.ASTRAL_GOLD, portalAlpha);
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.52F * scale, 0.045F * scale, 16, 5, primary, portalAlpha * 0.9F);
            poseStack.popPose();
        }

        poseStack.translate(0, 0, slideOffset);
        poseStack.scale(scale, scale, scale);

        // --- REAL SCULPTED 3D BEVELED SPECTRAL SWORD ---
        PrismaticFxHelper.renderSculptedSword(poseStack, buffer, primary, accent, 0.98F);

        // 4. Embedded ground shockwave glow ring when planted in terrain!
        if (entity.isEmbedded()) {
            poseStack.popPose();
            poseStack.pushPose();
            poseStack.translate(0, 0.08, 0);
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 6.0F));
            PrismaticFxHelper.renderRing(poseStack, buffer, 0.4F * scale, 1.15F * scale, 24, primary, 0.65F);
            poseStack.popPose();
            return;
        }

        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(AstralBladeProjectile entity) {
        return PrismaticShaders.STAR_GLOW_TEXTURE;
    }
}
