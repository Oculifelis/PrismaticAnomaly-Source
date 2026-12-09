package com.oculifelis.prismaticanomaly.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Lightweave leaves glowing rainbow copies of the wearer's own model behind, plus the light ribbon.
 * Both age by time, so they keep fading out after the wearer stops moving.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class LightweaveClientRenderer {
    private static final float GHOST_LIFE = 14.0F;
    private static final float RIBBON_LIFE = 12.0F;
    private static final int GHOST_EVERY = 2;

    private record Ghost(Vec3 pos, float bodyYaw, float headYaw, float pitch, float limbPos, float limbSpeed,
                         float age, float born, float hue) {}
    private record Point(Vec3 pos, float born) {}

    private static final class Trail {
        final Deque<Ghost> ghosts = new ArrayDeque<>();
        final Deque<Point> ribbon = new ArrayDeque<>();
        long lastGhostTick = Long.MIN_VALUE;
    }

    private static final Map<LivingEntity, Trail> TRAILS = new WeakHashMap<>();

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Trail trail = TRAILS.get(entity);
        boolean active = entity.hasEffect(ModEffects.LIGHTWEAVE);
        if (!active && trail == null) return;
        if (trail == null) {
            trail = new Trail();
            TRAILS.put(entity, trail);
        }

        float pt = event.getPartialTick();
        float now = entity.level().getGameTime() + pt;
        Vec3 here = entity.getPosition(pt);
        float halfHeight = entity.getBbHeight() * 0.5F;
        Vec3 bodyCenter = here.add(0, halfHeight, 0);

        if (active) {
            long tick = entity.level().getGameTime();
            Ghost last = trail.ghosts.peekLast();
            boolean moved = last == null || last.pos.distanceToSqr(here) > 0.09;
            if (moved && (trail.lastGhostTick == Long.MIN_VALUE || tick - trail.lastGhostTick >= GHOST_EVERY)) {
                trail.lastGhostTick = tick;
                float body = Mth.rotLerp(pt, entity.yBodyRotO, entity.yBodyRot);
                float head = Mth.rotLerp(pt, entity.yHeadRotO, entity.yHeadRot);
                trail.ghosts.addLast(new Ghost(here, body, Mth.wrapDegrees(head - body), entity.getViewXRot(pt),
                        entity.walkAnimation.position(pt), entity.walkAnimation.speed(pt),
                        entity.tickCount + pt, now, now * 0.05F));
            }
            Point lp = trail.ribbon.peekLast();
            if (lp == null || lp.pos.distanceToSqr(bodyCenter) > 0.04) trail.ribbon.addLast(new Point(bodyCenter, now));
        }
        while (!trail.ghosts.isEmpty() && now - trail.ghosts.peekFirst().born > GHOST_LIFE) trail.ghosts.pollFirst();
        while (!trail.ribbon.isEmpty() && now - trail.ribbon.peekFirst().born > RIBBON_LIFE) trail.ribbon.pollFirst();
        if (trail.ghosts.isEmpty() && trail.ribbon.isEmpty()) {
            if (!active) TRAILS.remove(entity);
            return;
        }

        PoseStack ps = event.getPoseStack();
        if (trail.ribbon.size() >= 2) {
            List<Vec3> pts = new ArrayList<>(trail.ribbon.size());
            for (Point p : trail.ribbon) pts.add(p.pos);
            if (active && pts.getLast().distanceToSqr(bodyCenter) > 1.0E-6) pts.add(bodyCenter);
            float ribbonFade = active ? 1.0F : Math.max(0.0F, 1.0F - (now - trail.ribbon.peekLast().born) / RIBBON_LIFE);
            int col = PrismaticFxHelper.rainbowRgb(now * 0.05F);
            PrismaticFxHelper.renderRibbonTrail(ps, event.getMultiBufferSource(), pts, here, 0.32F, halfHeight, col, 0.85F * ribbonFade);
        }
        renderGhosts(event, entity, trail, here, now);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void renderGhosts(RenderLivingEvent.Post<?, ?> event, LivingEntity entity, Trail trail, Vec3 here, float now) {
        LivingEntityRenderer renderer = event.getRenderer();
        EntityModel model = renderer.getModel();
        ResourceLocation tex = renderer.getTextureLocation(entity);
        var vc = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucentEmissive(tex));
        PoseStack ps = event.getPoseStack();
        float scale = entity instanceof Player ? 0.9375F : 1.0F;
        for (Ghost g : trail.ghosts) {
            float age = (now - g.born) / GHOST_LIFE;
            if (age >= 1.0F) continue;
            // a quick fade in, then a long fade out; the copy swells slightly as it goes
            float alpha = Math.min(1.0F, age * 8.0F) * (1.0F - age) * (1.0F - age) * 0.55F;
            if (alpha <= 0.01F) continue;
            int rgb = PrismaticFxHelper.rainbowRgb(g.hue);
            int argb = FastColor.ARGB32.color((int) (alpha * 255), (rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
            ps.pushPose();
            ps.translate(g.pos.x - here.x, g.pos.y - here.y, g.pos.z - here.z);
            ps.mulPose(Axis.YP.rotationDegrees(180.0F - g.bodyYaw));
            float s = scale * (1.0F + age * 0.08F);
            ps.scale(-s, -s, s);
            ps.translate(0.0F, -1.501F, 0.0F);
            model.setupAnim(entity, g.limbPos, g.limbSpeed, g.age, g.headYaw, g.pitch);
            model.renderToBuffer(ps, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, argb);
            ps.popPose();
        }
    }

    private LightweaveClientRenderer() {}
}
