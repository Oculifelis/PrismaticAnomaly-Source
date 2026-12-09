package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionPrismEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class RefractionPrismRenderer extends EntityRenderer<RefractionPrismEntity> {
    public RefractionPrismRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RefractionPrismEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = (entity.tickCount + partialTick) - entity.getSpawnDelay();
        if (t < 0.0F) return;

        float pop = PrismaticFxHelper.easeOutBack(t / 8.0F);
        float fade = Math.max(0.0F, 1.0F - Math.max(0.0F, (t - (RefractionPrismEntity.ACTIVE_TICKS - 14.0F)) / 14.0F));
        int col = PrismaticFxHelper.rainbowRgb(entity.getHue() + t * 0.025F);
        int state = entity.getFireState();

        // Arrival shockwave burst sphere on materialize!
        if (t < 10.0F) {
            float burst = t / 10.0F;
            PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, 0.35F + burst * 1.45F, 7, 12, col, (1.0F - burst) * 0.65F);
        }

        // Levitating faceted 3D Hex-Prism Crystal inside dual counter-rotating 3D Sculpted Gold Torus Gyroscope Rings!
        poseStack.pushPose();
        poseStack.translate(0.0, Math.sin(t * 0.16F) * 0.18F, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * (state == 2 ? 22.0F : 9.0F)));
        PrismaticFxHelper.renderHexPrism(poseStack, buffer, 0.32F * pop, 0.68F * pop, col, 0.96F * fade);

        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(58.0F + t * 3.0F));
        PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.72F * pop, 0.048F * pop, 18, 5, PrismaticPalette.ASTRAL_GOLD, 0.92F * fade);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(-62.0F - t * 4.0F));
        PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.56F * pop, 0.036F * pop, 16, 5, col, 0.85F * fade);
        poseStack.popPose();
        poseStack.popPose();

        // Phase A (Lock-On Targeting Laser) & Phase B (Full Refracted Prism Cannon Beam + Impact Flare!)
        if (state >= 1) {
            Vec3 vec = entity.getBeamVec();
            float len = (float) vec.length();
            if (len > 0.2F) {
                Vec3 dir = vec.normalize();
                float yaw = (float) (Mth.atan2(dir.x, dir.z) * (180.0 / Math.PI));
                float pitch = (float) -(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * (180.0 / Math.PI));

                poseStack.pushPose();
                poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
                poseStack.mulPose(Axis.XP.rotationDegrees(pitch + 90.0F));
                if (state == 1) {
                    // Crisp thin targeting sightline
                    PrismaticFxHelper.renderShaderCylinder(poseStack, buffer, len, 0.055F, PrismaticPalette.ASTRAL_GOLD, 0.75F * fade, t * 12.0F);
                } else {
                    // Blazing full refracted laser blast + impact flare!
                    PrismaticFxHelper.renderShaderCylinder(poseStack, buffer, len, 0.34F, col, 0.94F * fade, t * 20.0F);
                    PrismaticFxHelper.renderShaderCylinder(poseStack, buffer, len, 0.14F, 0xFFFFFF, fade, -t * 28.0F);
                    poseStack.translate(0.0, len, 0.0);
                    PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, 0.95F * fade, 7, 12, col, 0.85F * fade);
                }
                poseStack.popPose();
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(RefractionPrismEntity entity) {
        return PrismaticShaders.STAR_GLOW_TEXTURE;
    }
}
