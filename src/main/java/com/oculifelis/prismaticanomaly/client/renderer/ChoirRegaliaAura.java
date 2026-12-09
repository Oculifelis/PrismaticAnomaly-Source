package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.item.ChoirRegaliaSetBonus;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class ChoirRegaliaAura {
    private ChoirRegaliaAura() {}

    @SubscribeEvent
    public static void render(RenderLivingEvent.Post<?, ?> event) {
        var entity = event.getEntity();
        if (entity.isInvisible() || !ChoirRegaliaSetBonus.isWearingFullSet(entity)) return;
        var pose = event.getPoseStack();
        var buffers = event.getMultiBufferSource();
        var output = PrismaticLightGeometry.light(buffers);
        float time = entity.tickCount + event.getPartialTick();
        for (int i = 0; i < 7; i++) {
            double angle = i * Math.TAU / 7 + time * 0.032;
            pose.pushPose();
            pose.translate(0.70 * Math.cos(angle), entity.getBbHeight() * 0.73 + Math.sin(angle * 2) * 0.18, 0.70 * Math.sin(angle));
            pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            pose.mulPose(Axis.ZP.rotationDegrees(time * 2.4F));
            PrismaticLightGeometry.diamond(pose, output, 0.041, 0.083, PrismaticLightGeometry.SPECTRUM[i], 0.83F);
            pose.popPose();
        }
    }
}
