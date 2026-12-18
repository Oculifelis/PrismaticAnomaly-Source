package com.oculifelis.prismaticanomaly.client;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * Frame cost measurement for the Thousand Facets, off unless the JVM runs with -Dprismatic_anomaly.profileFacets=true.
 * Every 100 frames it logs the average frame time and how much of it went to drawing the boss.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class FacetsProfiler {
    public static final boolean ON = Boolean.getBoolean("prismatic_anomaly.profileFacets");
    private static long frameStart, frameTotal, bossTotal, bossStart;
    private static int frames, bossDraws;

    private FacetsProfiler() {}

    public static void bossBegin() {
        if (ON) bossStart = System.nanoTime();
    }

    public static void bossEnd() {
        if (ON) {
            bossTotal += System.nanoTime() - bossStart;
            bossDraws++;
        }
    }

    @SubscribeEvent
    public static void pre(RenderFrameEvent.Pre event) {
        if (ON) frameStart = System.nanoTime();
    }

    @SubscribeEvent
    public static void post(RenderFrameEvent.Post event) {
        if (!ON) return;
        frameTotal += System.nanoTime() - frameStart;
        if (++frames >= 100) {
            PrismaticAnomalyMod.LOGGER.info("FACETSPROFILE frames {} frame {} ms boss {} ms ({} draws)", frames,
                    String.format("%.3f", frameTotal / 1e6 / frames), String.format("%.3f", bossTotal / 1e6 / frames), bossDraws);
            frames = 0;
            frameTotal = 0;
            bossTotal = 0;
            bossDraws = 0;
        }
    }
}
