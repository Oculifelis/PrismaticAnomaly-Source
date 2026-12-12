package com.oculifelis.prismaticanomaly.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.renderer.FacetShardMesh;
import com.oculifelis.prismaticanomaly.datamap.FacetsHeartData;
import com.oculifelis.prismaticanomaly.item.FacetGear;
import com.oculifelis.prismaticanomaly.item.PrismaticCurioEvents;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/** Heart of a Thousand Facets: its shards circle the wearer at chest height. */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class FacetsHeartOrbitClientRenderer {
    private static final int[] COLORS = {PrismaticPalette.ELECTRIC_CYAN, PrismaticPalette.FESTIVAL_MAGENTA,
            PrismaticPalette.NEON_VIOLET, 0xE8F4FF};

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!ModItems.HEART_OF_A_THOUSAND_FACETS.isBound()
                || !PrismaticCurioEvents.isWearingCurio(entity, ModItems.HEART_OF_A_THOUSAND_FACETS.get())) return;
        FacetsHeartData data = FacetGear.heartData();
        PoseStack pose = event.getPoseStack();
        float t = entity.tickCount + event.getPartialTick();
        double y = entity.getBbHeight() * 0.55;
        int count = Math.max(1, data.shardCount());
        for (int i = 0; i < count; i++) {
            double a = t * 0.12 + i * Math.TAU / count;
            Vec3 at = new Vec3(Math.cos(a) * data.orbitRadius(), y + Math.sin(t * 0.1 + i) * 0.1, Math.sin(a) * data.orbitRadius());
            FacetShardMesh.drawAt(pose, event.getMultiBufferSource(), at, 0.32F, (float) -Math.toDegrees(a), 90 + i * 20,
                    COLORS[i % COLORS.length], 0.9F, LightTexture.FULL_BRIGHT);
        }
    }

    private FacetsHeartOrbitClientRenderer() {}
}
