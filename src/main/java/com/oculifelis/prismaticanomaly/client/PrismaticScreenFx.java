package com.oculifelis.prismaticanomaly.client;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class PrismaticScreenFx {
    private static float flashAlpha = 0.0F;
    private static int flashRgb = 0xFF1E9C;
    private static float fovKick = 0.0F;
    private static float tintAlpha = 0.0F;
    private static int tintRgb = 0;
    private static long tintUntil = Long.MIN_VALUE;

    /** A steady screen tint that holds for the next two ticks; call it every tick to keep or change it. */
    public static void holdTint(int rgb, float alpha) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        float mult = PrismaticClientConfig.SCREEN_FLASH_INTENSITY.get().floatValue();
        tintRgb = rgb;
        tintAlpha = Math.min(0.85F, alpha * mult);
        tintUntil = level.getGameTime() + 2;
    }

    public static void triggerFlash(int rgb, float alpha, float fovBoost) {
        float flashMult = PrismaticClientConfig.SCREEN_FLASH_INTENSITY.get().floatValue();
        float fovMult = PrismaticClientConfig.FOV_KICK_MULTIPLIER.get().floatValue();
        flashRgb = rgb;
        flashAlpha = Math.max(flashAlpha, Math.min(0.85F, alpha * flashMult));
        fovKick = Math.max(fovKick, Math.min(0.28F, fovBoost * fovMult));
    }

    @SubscribeEvent
    public static void onRenderGuiPost(RenderGuiEvent.Post event) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (tintAlpha > 0.008F && level != null && level.getGameTime() <= tintUntil) {
            GuiGraphics g = event.getGuiGraphics();
            int a = Math.max(0, Math.min(255, (int) (tintAlpha * 255.0F)));
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), (a << 24) | (tintRgb & 0xFFFFFF));
        }
        if (flashAlpha <= 0.008F) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth();
        int h = g.guiHeight();
        int a = Math.max(0, Math.min(255, (int) (flashAlpha * 255.0F)));
        g.fill(0, 0, w, h, (a << 24) | (flashRgb & 0xFFFFFF));
        flashAlpha *= 0.84F;
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        if (fovKick <= 0.005F) return;
        event.setNewFovModifier(event.getFovModifier() + fovKick);
        fovKick *= 0.88F;
    }

    private PrismaticScreenFx() {}
}
