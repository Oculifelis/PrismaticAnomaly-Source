package com.oculifelis.prismaticanomaly.client.renderer;

import com.fundamentum.spear.ThrownSpear;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class RefractedSpearTrail {
    private RefractedSpearTrail() {}

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        if (client.level == null || client.isPaused() || !ModItems.REFRACTED_SPEAR.isBound()) return;
        for (var entity : client.level.entitiesForRendering()) {
            if (entity instanceof ThrownSpear spear && spear.getItem().is(ModItems.REFRACTED_SPEAR.get())
                    && spear.getDeltaMovement().lengthSqr() > 0.045) {
                Vec3 from = new Vec3(spear.xOld, spear.yOld, spear.zOld);
                for (int index = 0; index < 5; index++) {
                    Vec3 point = from.lerp(spear.position(), index / 5.0);
                    client.level.addParticle(ModParticles.STAR_SPARK.get(), point.x, point.y, point.z, 0, 0.02, 0);
                }
            }
        }
    }
}
