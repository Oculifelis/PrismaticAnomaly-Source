package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.model.KitModel;
import com.oculifelis.prismaticanomaly.entity.mob.LanternApeEntity;
import com.oculifelis.prismaticanomaly.entity.mob.WardenBeastEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The Lantern Ape, lamplighter: knuckle-walking, the backhand, both fists into the ground for the slam with a ring of
 * light running out over the floor, and the flare where the lantern swings up in front of its face and blazes. The lantern
 * always carries a little cyan light of its own.
 */
public class LanternApeRenderer extends KitMobRenderer<LanternApeEntity> {
    private static final int CYAN = 0x35DDFF, PALE = 0xC4F6FB;

    public LanternApeRenderer(EntityRendererProvider.Context context) {
        super(context, "lantern_ape", 0.8F, 0.17F);
    }

    @Override
    protected boolean pose(LanternApeEntity ape, KitModel m, float pt) {
        int move = ape.shownMove();
        float age = ape.shownAge(pt);
        if (move == WardenBeastEntity.SPECIAL_MOVE) {
            m.apply("slam", age / 20.0F, 1);
            return false;
        }
        if (move == WardenBeastEntity.CAST_MOVE) {
            m.apply("flare", age / 20.0F, 1);
            return false;
        }
        float strike = ape.meleeAge(pt);
        if (strike >= 0 && strike < ape.meleeLength()) m.apply("attack", strike / 20.0F, 1);
        return true;
    }

    @Override
    protected void effects(LanternApeEntity ape, KitModel m, float body, float pt, PoseStack pose, MultiBufferSource buffers) {
        float t = ape.tickCount + pt;
        int move = ape.shownMove();
        float age = ape.shownAge(pt);
        float blaze = 0;
        if (move == WardenBeastEntity.CAST_MOVE) {
            float f = age - LanternApeEntity.FLARE_HIT;
            blaze = f < -3 ? 0 : f < 0 ? (f + 3) / 3.0F * 0.5F : Math.max(0, 1 - f / 14.0F);
        }
        Vec3 lamp = at(m, "lamp", body);
        float flick = 0.85F + 0.15F * Mth.sin(t * 0.7F) * Mth.sin(t * 0.23F);
        glowAt(lamp, pose, buffers, (0.4F + 2.2F * blaze) * flick, CYAN, 0.45F + 0.4F * blaze);
        glowAt(lamp, pose, buffers, 0.16F + 0.9F * blaze, PALE, 0.7F);
        if (blaze > 0.05F) {
            var out = PrismaticLightGeometry.light(buffers);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.TAU / 12 + t * 0.02;
                double len = LanternApeEntity.FLARE_RANGE * 0.45 * blaze;
                Vec3 end = lamp.add(Math.cos(a) * len, Math.sin(i * 1.9) * len * 0.3, Math.sin(a) * len);
                PrismaticLightGeometry.beam(pose, out, lamp, end, 0.12, i % 2 == 0 ? CYAN : PALE, 0.3F * blaze);
            }
        }
        if (move == WardenBeastEntity.SPECIAL_MOVE) {
            float ring = age - LanternApeEntity.SLAM_HIT;
            if (ring > 0 && ring < 10) {
                float f = ring / 10.0F;
                var out = PrismaticLightGeometry.light(buffers);
                PrismaticLightGeometry.halo(pose, out, LanternApeEntity.SLAM_RADIUS * f, 0.45, 0.06, 40, CYAN, 0.55F * (1 - f));
                PrismaticLightGeometry.halo(pose, out, LanternApeEntity.SLAM_RADIUS * f * 0.7, 0.25, 0.08, 40, PALE, 0.45F * (1 - f));
            }
        }
    }
}
