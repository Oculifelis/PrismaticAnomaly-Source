package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.StarshardProjectile;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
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

public class StarshardRenderer extends EntityRenderer<StarshardProjectile> {
    private static final Map<StarshardProjectile, Deque<Vec3>> TRAILS = new WeakHashMap<>();

    public StarshardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(StarshardProjectile entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        Vec3 pos = entity.getPosition(partialTick);
        Deque<Vec3> trail = TRAILS.computeIfAbsent(entity, k -> new ArrayDeque<>());
        if (trail.isEmpty() || trail.peekLast().distanceToSqr(pos) > 0.03) {
            trail.addLast(pos);
            while (trail.size() > 16) trail.pollFirst();
        }

        int rainbow = PrismaticFxHelper.rainbowRgb((entity.getId() * 0.17F) + t * 0.06F);
        // Blazing dual-layer comet ribbon trail
        PrismaticFxHelper.renderRibbonTrail(poseStack, buffer, new ArrayList<>(trail), pos, 0.24F, rainbow, 0.92F);
        PrismaticFxHelper.renderRibbonTrail(poseStack, buffer, new ArrayList<>(trail), pos, 0.10F, 0xFFFFFF, 1.0F);

        // Twin intersecting 3D Star-Crystals + orbiting Astral Gold mini-halo!
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 22.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(t * 15.0F));
        PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.26F, 0.44F, 0.26F, rainbow, 0.98F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
        PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.18F, 0.42F, 0.18F, 0xFFFFFF, 1.0F);
        PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.48F, 0.045F, 16, 5, PrismaticPalette.ASTRAL_GOLD, 0.90F);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(StarshardProjectile entity) {
        return PrismaticShaders.STAR_GLOW_TEXTURE;
    }
}
