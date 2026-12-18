package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.model.KitModel;
import com.oculifelis.prismaticanomaly.entity.mob.RiftTouchedAcolyteEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The Rift-Touched Acolyte: the staff sweep, and the burst where it cracks open, the crystal swelling out of its shoulder
 * and a ring of light and glass running out to the burst's reach. Once cracked, the crystal glows brighter for good.
 */
public class RiftTouchedAcolyteRenderer extends KitMobRenderer<RiftTouchedAcolyteEntity> {
    private static final int CYAN = 0x35DDFF, ROSE = 0xFF58CF, PALE = 0xF6F8FF;

    public RiftTouchedAcolyteRenderer(EntityRendererProvider.Context context) {
        super(context, "rift_touched_acolyte", 0.45F, 0.16F);
    }

    @Override
    protected boolean pose(RiftTouchedAcolyteEntity a, KitModel m, float pt) {
        int move = a.shownMove();
        float age = a.shownAge(pt);
        if (move == RiftTouchedAcolyteEntity.SWEEP) {
            m.apply("attack", age / 20.0F, 1);
            return true;
        }
        if (move == RiftTouchedAcolyteEntity.BURST) {
            m.apply("burst", age / 20.0F, 1);
            return false;
        }
        return true;
    }

    @Override
    protected void effects(RiftTouchedAcolyteEntity a, KitModel m, float body, float pt, PoseStack pose, MultiBufferSource buffers) {
        float t = a.tickCount + pt;
        glowAt(at(m, "staffgem", body), pose, buffers, 0.22F + 0.03F * Mth.sin(t * 0.5F), CYAN, 0.5F);
        Vec3 g = at(m, "growth", body).add(0, 0.25, 0);
        glowAt(g, pose, buffers, 0.3F, ROSE, 0.25F);
        if (a.shownMove() != RiftTouchedAcolyteEntity.BURST) return;
        float age = a.shownAge(pt);
        float build = Mth.clamp(age / RiftTouchedAcolyteEntity.BURST_HIT, 0, 1);
        float after = age - RiftTouchedAcolyteEntity.BURST_HIT;
        if (after < 0) {
            glowAt(g, pose, buffers, 0.4F + 0.6F * build, ROSE, 0.6F * build);
            return;
        }
        float f = Mth.clamp(after / 10.0F, 0, 1);
        glowAt(g, pose, buffers, 1.6F * (1 - f) + 0.3F, PALE, 0.8F * (1 - f));
        var out = PrismaticLightGeometry.light(buffers);
        double r = RiftTouchedAcolyteEntity.BURST_RADIUS * f;
        PrismaticLightGeometry.halo(pose, out, r, 0.4, 1.2, 40, ROSE, 0.5F * (1 - f));
        PrismaticLightGeometry.halo(pose, out, r * 0.8, 0.25, 0.1, 40, CYAN, 0.45F * (1 - f));
        int[] spec = PrismaticLightGeometry.SPECTRUM;
        for (int i = 0; i < 10; i++) {
            double ang = i * Math.TAU / 10 + i * 0.7;
            Vec3 d = new Vec3(Math.cos(ang), 0.25 * Math.sin(i * 2.3), Math.sin(ang));
            PrismaticLightGeometry.beam(pose, out, g.add(d.scale(r * 0.3)), g.add(d.scale(r)), 0.07, spec[i % spec.length], 0.6F * (1 - f));
        }
    }
}
