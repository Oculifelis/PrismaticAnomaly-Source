package com.oculifelis.prismaticanomaly.client;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticMoteRenderer;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Renderers for the enemy-only Prismatic shots. */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EnemySpellClientEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.PRISMATIC_MOTE.get(), PrismaticMoteRenderer::new);
    }

    private EnemySpellClientEvents() {}
}
