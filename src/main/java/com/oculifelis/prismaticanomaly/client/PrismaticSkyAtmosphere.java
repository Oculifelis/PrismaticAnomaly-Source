package com.oculifelis.prismaticanomaly.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticRiftRenderHelper;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class PrismaticSkyAtmosphere {
    private static float targetR = 0.66F, targetG = 0.27F, targetB = 1.0F;
    private static int targetRgb = 0xA844FF;
    private static float intensity = 0.0F;
    private static float auroraIntensity = 0.0F;
    // what a pulse asks for; the shown tint eases toward it each frame so a big spell never snaps the sky
    private static float peak = 0.0F;
    private static float auroraPeak = 0.0F;
    private static final float EASE_IN = 0.06F;
    private static float decayRate = 0.985F;

    public static void pulseSky(int rgb, float strength, float decay) {
        if (!PrismaticClientConfig.SKY_TINT_ENABLED.get()) return;
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        float clamped = Math.min(0.92F, strength);
        if (clamped >= intensity * 0.80F) {
            targetR = r;
            targetG = g;
            targetB = b;
            targetRgb = rgb;
            decayRate = Math.max(0.93F, Math.min(0.996F, decay));
        }
        peak = Math.max(peak, clamped);
        if (strength >= 0.45F) {
            auroraPeak = Math.max(auroraPeak, clamped);
        }
    }

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        intensity += (peak - intensity) * EASE_IN;
        peak *= decayRate;
        if (intensity <= 0.005F) return;
        // the rift night sky has its own fog colour; spell tints sit lighter on top of it
        float blend = Math.min(0.88F, intensity) * (PrismaticRiftSky.showing() ? 0.4F : 1.0F);
        event.setRed(event.getRed() * (1.0F - blend) + targetR * blend);
        event.setGreen(event.getGreen() * (1.0F - blend) + targetG * blend);
        event.setBlue(event.getBlue() * (1.0F - blend) + targetB * blend);
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (intensity <= 0.005F) return;
        // pull the horizon haze in a little during big events, smoothly with the tint so it never jumps
        float factor = 1.0F - Math.min(0.32F, intensity * 0.40F);
        event.setFarPlaneDistance(event.getFarPlaneDistance() * factor);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        auroraIntensity += (auroraPeak - auroraIntensity) * EASE_IN;
        auroraPeak *= Math.min(0.996F, decayRate + 0.004F);
        if (auroraIntensity <= 0.015F || !PrismaticClientConfig.SKY_TINT_ENABLED.get()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        float time = (mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false));
        // the canopy stands down while the rift night sky is up, so the two never fight
        float a = Math.min(0.65F, auroraIntensity * 0.72F) * (1.0F - PrismaticRiftSky.alpha(0.0F));
        if (a <= 0.01F) return;

        // Render a colossal rotating cosmic aurora canopy high above the camera!
        poseStack.pushPose();
        poseStack.translate(0.0, 58.0, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 0.08F));
        PrismaticRiftRenderHelper.renderHorizontalRift(poseStack, buffer, 130.0F, targetRgb, a * 0.65F);
        poseStack.translate(0.0, -4.0, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-time * 0.15F));
        PrismaticFxHelper.renderRing(poseStack, buffer, 82.0F, 118.0F, 48, PrismaticFxHelper.rainbowRgb(time * 0.003F), a * 0.55F);
        // smooth spell ring laid over the canopy glow
        com.oculifelis.prismaticanomaly.client.circle.SpellCircleRenderer.drawRing(poseStack, buffer, "prismatic_anomaly:sky_canopy", 0, 112.0F, time * 0.2F, PrismaticFxHelper.rainbowRgb(time * 0.003F), a * 0.8F, 1.0F);
        poseStack.popPose();

        buffer.endBatch();
    }

    private PrismaticSkyAtmosphere() {}
}
