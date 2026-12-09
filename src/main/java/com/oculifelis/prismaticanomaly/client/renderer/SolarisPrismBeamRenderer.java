package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.PrismaticScreenFx;
import com.oculifelis.prismaticanomaly.client.PrismaticSkyAtmosphere;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.SolarisPrismBeamEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class SolarisPrismBeamRenderer extends EntityRenderer<SolarisPrismBeamEntity> {
    public SolarisPrismBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SolarisPrismBeamEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        int rel = entity.getReleaseTick();
        float ramp = PrismaticFxHelper.easeOutCubic(t / 3.0F);
        float beamFade = rel < 0 ? ramp : Math.max(0.0F, 1.0F - (t - rel) / 7.0F);
        float totalLen = Math.max(2.0F, entity.visualLength(partialTick) * ramp);

        if (entity.tickCount % 5 == 1 && rel < 0) {
            PrismaticSkyAtmosphere.pulseSky(PrismaticPalette.ASTRAL_GOLD, 0.34F, 0.97F);
        }

        // Offset origin forward (+1.75) and slightly down (-0.30) so FIRST-PERSON view is 100% readable!
        float startZ = 1.75F;
        float beamLen = Math.max(1.5F, totalLen - startZ);

        poseStack.pushPose();
        float yaw = entity.getViewYRot(partialTick);
        float pitch = entity.getViewXRot(partialTick);
        if (entity.level().getEntity(entity.getOwnerId()) instanceof LivingEntity owner) {
            Vec3 anchor = owner.getEyePosition(partialTick).add(0, -0.12, 0);
            Vec3 correction = anchor.subtract(entity.getPosition(partialTick));
            poseStack.translate(correction.x, correction.y, correction.z);
            yaw = owner.getViewYRot(partialTick);
            pitch = owner.getViewXRot(partialTick);
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.translate(0.0, -0.30, 0.0);

        // 1. Clean Open 3D Sculpted Solar Astrolabe Aperture (NO opaque disk blocking the crosshair!)
        poseStack.pushPose();
        poseStack.translate(0, 0, startZ);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 14.0F));
        PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.95F * beamFade, 0.065F, 24, 6, PrismaticPalette.ASTRAL_GOLD, 0.94F * beamFade);
        poseStack.mulPose(Axis.YP.rotationDegrees(-t * 24.0F));
        PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.62F * beamFade, 0.045F, 20, 6, PrismaticPalette.ELECTRIC_CYAN, 0.90F * beamFade);
        // 4 small prism focal crystals mounted around the outer ring (leaving center crystal clear)
        for (int i = 0; i < 4; i++) {
            double ang = (i * Math.PI * 0.5);
            poseStack.pushPose();
            poseStack.translate(Math.cos(ang) * 0.98 * beamFade, 0.0, Math.sin(ang) * 0.98 * beamFade);
            PrismaticFxHelper.renderHexPrism(poseStack, buffer, 0.07F, 0.16F, PrismaticPalette.ELECTRIC_CYAN, 0.92F * beamFade);
            poseStack.popPose();
        }
        poseStack.popPose();

        // 2. Tapered Triple-Layered Solaris Prism Beam (thin near camera -> massive downrange!)
        poseStack.pushPose();
        poseStack.translate(0, 0, startZ);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        PrismaticFxHelper.renderTaperedBeamCylinder(poseStack, buffer, beamLen, 0.45F * beamFade, 1.25F * beamFade, PrismaticPalette.ELECTRIC_CYAN, 0.52F * beamFade, t * 9.0F);
        PrismaticFxHelper.renderTaperedBeamCylinder(poseStack, buffer, beamLen, 0.28F * beamFade, 0.80F * beamFade, PrismaticPalette.ASTRAL_GOLD, 0.88F * beamFade, -t * 15.0F);
        PrismaticFxHelper.renderTaperedBeamCylinder(poseStack, buffer, beamLen, 0.13F * beamFade, 0.36F * beamFade, 0xFFFFFF, beamFade, t * 22.0F);
        poseStack.popPose();

        // 3. 3D Sculpted Accelerator Torus Rings racing forward along the beam!
        float ringTravel = (t * 1.4F) % 4.5F;
        for (float d = startZ + 1.8F + ringTravel; d < totalLen - 0.5F; d += 4.5F) {
            float frac = (d - startZ) / Math.max(1.0F, beamLen);
            float rad = 0.45F + frac * 0.75F;
            poseStack.pushPose();
            poseStack.translate(0, 0, d);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(-t * 20.0F + d * 24.0F));
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, rad * beamFade, 0.05F, 18, 5, PrismaticFxHelper.rainbowRgb(d * 0.08F + t * 0.04F), 0.85F * beamFade);
            poseStack.popPose();
        }

        // 4. Blazing Solar Impact Geodesic Flare at beam endpoint!
        poseStack.pushPose();
        poseStack.translate(0, 0, totalLen);
        PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, 1.45F * beamFade, 8, 14, PrismaticPalette.ASTRAL_GOLD, 0.78F * beamFade);
        PrismaticFxHelper.renderGeodesicSphere(poseStack, buffer, 0.68F * beamFade, 6, 10, 0xFFFFFF, beamFade);
        poseStack.popPose();

        poseStack.popPose();
    }

    /** The beam is far longer than its entity box, so it must not be culled with it. */
    @Override
    public boolean shouldRender(SolarisPrismBeamEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(SolarisPrismBeamEntity entity) {
        return PrismaticShaders.PLASMA_BEAM_TEXTURE;
    }
}
