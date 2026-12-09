package com.oculifelis.prismaticanomaly.client;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.spell.ShatteredSelfEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class ShatteredSelfClientEvents {
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (dispersed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player != null && dispersed(player)) event.setCanceled(true);
    }

    private static boolean dispersed(Player player) {
        return !player.level().getEntitiesOfClass(ShatteredSelfEntity.class, player.getBoundingBox().inflate(6),
                form -> form.getOwnerId() == player.getId() && form.isDispersed()).isEmpty();
    }

    private ShatteredSelfClientEvents() {}
}
