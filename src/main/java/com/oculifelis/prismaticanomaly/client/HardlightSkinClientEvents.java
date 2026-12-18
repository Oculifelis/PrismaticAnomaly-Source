package com.oculifelis.prismaticanomaly.client;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.effect.HardlightSkinEffect;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** Forgets every broken Hardlight Skin when the client leaves a world, so entity ids from it never carry over. */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class HardlightSkinClientEvents {
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        HardlightSkinEffect.BROKEN_CLIENT.clear();
    }

    private HardlightSkinClientEvents() {}
}
