package com.oculifelis.prismaticanomaly.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import com.oculifelis.prismaticanomaly.item.PrismaticCurioEvents;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class HaloOfTheChoirClientRenderer {
    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!ModItems.HALO_OF_THE_CHOIR.isBound()
                || !PrismaticCurioEvents.isWearingCurio(entity, ModItems.HALO_OF_THE_CHOIR.get())) return;

        PoseStack poseStack = event.getPoseStack();
        float t = entity.tickCount + event.getPartialTick();
        poseStack.pushPose();
        poseStack.translate(0.0, entity.getBbHeight() + 0.32, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 3.5F));
        PrismaticFxHelper.render3DTorusRing(poseStack, event.getMultiBufferSource(), 0.42F, 0.036F, 20, 5, PrismaticPalette.ASTRAL_GOLD, 0.94F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-t * 7.0F));
        PrismaticFxHelper.render3DTorusRing(poseStack, event.getMultiBufferSource(), 0.28F, 0.022F, 16, 4, PrismaticPalette.ELECTRIC_CYAN, 0.85F);
        poseStack.popPose();
    }

    private HaloOfTheChoirClientRenderer() {}
}
