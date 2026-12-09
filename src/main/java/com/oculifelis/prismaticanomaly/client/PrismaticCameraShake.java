package com.oculifelis.prismaticanomaly.client;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class PrismaticCameraShake {
    private static float intensity = 0.0F;
    private static int ticksLeft = 0;

    public static void trigger(float strength, int durationTicks) {
        strength *= com.oculifelis.prismaticanomaly.config.PrismaticClientConfig.CAMERA_SHAKE_MULTIPLIER.get().floatValue();
        if (strength <= 0.001F) return;
        if (strength > intensity) {
            intensity = strength;
        }
        ticksLeft = Math.max(ticksLeft, durationTicks);
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (ticksLeft <= 0 || intensity <= 0.001F) return;
        double t = event.getPartialTick() + ticksLeft * 3.7;
        float yawOffset = (float) (Math.sin(t * 1.9) * intensity * 2.5F);
        float pitchOffset = (float) (Math.cos(t * 2.3) * intensity * 2.0F);
        float rollOffset = (float) (Math.sin(t * 1.3) * intensity * 3.0F);

        event.setYaw(event.getYaw() + yawOffset);
        event.setPitch(event.getPitch() + pitchOffset);
        event.setRoll(event.getRoll() + rollOffset);

        intensity *= 0.94F;
        ticksLeft--;
    }

    private PrismaticCameraShake() {}
}
