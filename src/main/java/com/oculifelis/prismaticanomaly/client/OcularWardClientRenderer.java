package com.oculifelis.prismaticanomaly.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import com.oculifelis.prismaticanomaly.effect.HardlightSkinEffect;
import com.oculifelis.prismaticanomaly.effect.OcularWardEffect;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.spell.OcularWardSpell;
import net.minecraft.world.effect.MobEffectInstance;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class OcularWardClientRenderer {
    private static final int ARRIVAL_TICKS = 18;
    private static final int BRIGHT_TICKS = 82;
    private static final int EXIT_TICKS = 20;
    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        MobEffectInstance effect = entity.getEffect(ModEffects.OCULAR_WARD);
        if (effect == null) return;
        float elapsed = OcularWardSpell.getDurationTicks(effect.getAmplifier() + 1) - effect.getDuration() + event.getPartialTick();
        float arrival = PrismaticFxHelper.easeOutCubic(elapsed / ARRIVAL_TICKS);
        float afterPeak = 1.0F - 0.55F * PrismaticFxHelper.clamp01((elapsed - ARRIVAL_TICKS) / (BRIGHT_TICKS - ARRIVAL_TICKS));
        float opacity = arrival * afterPeak * PrismaticFxHelper.clamp01((effect.getDuration() - event.getPartialTick()) / EXIT_TICKS);

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource buffer = event.getMultiBufferSource();
        float t = entity.tickCount + event.getPartialTick();
        // the eyes ride the edge of the catch zone, so the ward looks exactly as wide as it reaches
        float orbitRadius = OcularWardEffect.eyeOrbit(entity, effect.getAmplifier());
        float midY = entity.getBbHeight() * 0.58F;

        // 1. A thin double halo above the head (the chest is left to the eyes). Hidden while Hardlight Skin is up so
        //    the two wards never stack their layers on the body.
        boolean skinUp = entity.hasEffect(ModEffects.HARDLIGHT_SKIN) && !HardlightSkinEffect.BROKEN_CLIENT.contains(entity.getId());
        if (!skinUp) {
            float halo = entity.getBbWidth() * 0.55F + 0.12F;
            poseStack.pushPose();
            poseStack.translate(0.0, entity.getBbHeight() + 0.32, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 2.2F));
            poseStack.mulPose(Axis.XP.rotationDegrees(6.0F));
            PrismaticFxHelper.renderRing(poseStack, buffer, halo * 0.90F, halo, 32, PrismaticPalette.ASTRAL_GOLD, 0.62F * opacity);
            poseStack.translate(0.0, 0.06, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(-t * 5.2F));
            PrismaticFxHelper.renderRing(poseStack, buffer, halo * 0.66F, halo * 0.74F, 28, PrismaticPalette.NEON_VIOLET, 0.50F * opacity);
            poseStack.popPose();
        }

        // 2. Four Sculpted 3D Watching Prismatic Eyes orbiting gracefully
        int count = 4;
        float[] ex = new float[count], ey = new float[count], ez = new float[count];
        for (int i = 0; i < count; i++) {
            double ang = (t * 0.055) + (i * Math.PI * 2.0 / count);
            ex[i] = (float) (Math.cos(ang) * orbitRadius);
            ez[i] = (float) (Math.sin(ang) * orbitRadius);
            ey[i] = midY + (float) Math.sin(t * 0.11 + i * 1.57) * 0.24F;

            poseStack.pushPose();
            poseStack.translate(ex[i], ey[i], ez[i]);
            // Face outward from the wearer so each eye watches the surrounding battlefield!
            poseStack.mulPose(Axis.YP.rotationDegrees((float) (-ang * 180.0 / Math.PI) + 90.0F));

            // Ornate golden halo ring framing the eye
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 8.0F * (i % 2 == 0 ? 1 : -1)));
            PrismaticFxHelper.render3DTorusRing(poseStack, buffer, 0.28F, 0.032F, 16, 5, PrismaticPalette.ASTRAL_GOLD, 0.88F * opacity);
            poseStack.popPose();

            // Sculpted almond-shaped Violet Sclera -> Starlight Cyan Iris -> White-Hot Vertical Slit Pupil
            PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.24F, 0.14F, 0.09F, PrismaticPalette.NEON_VIOLET, 0.92F * opacity);
            poseStack.translate(0.0, 0.0, 0.05);
            PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.12F, 0.12F, 0.06F, PrismaticPalette.ELECTRIC_CYAN, 0.96F * opacity);
            poseStack.translate(0.0, 0.0, 0.03);
            PrismaticFxHelper.renderOctahedron(poseStack, buffer, 0.035F, 0.10F, 0.04F, 0xFFFFFF, 1.0F * opacity);
            poseStack.popPose();
        }

        // 3. Soft hairline celestial arcs linking adjacent ward eyes
        for (int i = 0; i < count; i++) {
            int next = (i + 1) % count;
            PrismaticFxHelper.renderLightningBolt(poseStack, buffer,
                    ex[i], ey[i], ez[i], ex[next], ey[next], ez[next],
                    4, 0.08F, 0.035F, entity.tickCount / 4 + i * 7, PrismaticPalette.ASTRAL_GOLD, 0.32F * opacity);
        }
    }

    private OcularWardClientRenderer() {}
}
