package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticMoteProjectile;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

/** Enemy shots: a slow pulsing energy ball, or a short bright tracer for the rapid burst. */
public class PrismaticMoteRenderer extends EntityRenderer<PrismaticMoteProjectile> {
    private static final Map<PrismaticMoteProjectile, Deque<Vec3>> TRAILS = new WeakHashMap<>();

    public PrismaticMoteRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PrismaticMoteProjectile entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        Vec3 pos = entity.getPosition(partialTick);
        boolean bolt = entity.getKind() == PrismaticMoteProjectile.BOLT;
        Deque<Vec3> trail = TRAILS.computeIfAbsent(entity, k -> new ArrayDeque<>());
        if (trail.isEmpty() || trail.peekLast().distanceToSqr(pos) > 0.02) {
            trail.addLast(pos);
            while (trail.size() > (bolt ? 5 : 9)) trail.pollFirst();
        }
        int rainbow = PrismaticFxHelper.rainbowRgb(entity.getId() * 0.23F + t * 0.08F);

        if (bolt) {
            PrismaticFxHelper.renderRibbonTrail(poseStack, buffer, new ArrayList<>(trail), pos, 0.09F, rainbow, 0.95F);
            PrismaticFxHelper.renderRibbonTrail(poseStack, buffer, new ArrayList<>(trail), pos, 0.035F, 0xFFFFFF, 1.0F);
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 40.0F));
            PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.1F, 0.18F, 0.1F, 0xFFFFFF, 1.0F);
            poseStack.popPose();
            billboard(poseStack, buffer, 0.34F, rainbow, 0.8F);
            return;
        }

        float pulse = 1.0F + 0.12F * (float) Math.sin(t * 0.6F);
        PrismaticFxHelper.renderRibbonTrail(poseStack, buffer, new ArrayList<>(trail), pos, 0.2F, rainbow, 0.7F);
        billboard(poseStack, buffer, 0.62F * pulse, rainbow, 0.65F);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 12.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(t * 9.0F));
        PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, 0.22F * pulse, 6, 8, rainbow, 0.85F);
        PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, 0.12F, 5, 6, 0xFFFFFF, 1.0F);
        PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.32F * pulse, 0.025F, 14, 4, rainbow, 0.8F);
        poseStack.popPose();
    }

    private void billboard(PoseStack poseStack, MultiBufferSource buffer, float radius, int rgb, float alpha) {
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        PrismaticFxHelper.renderGlowBillboard(poseStack, buffer, radius, rgb, alpha);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(PrismaticMoteProjectile entity) {
        return PrismaticShaders.STAR_GLOW_TEXTURE;
    }
}
