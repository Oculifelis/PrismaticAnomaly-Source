package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.model.KitModel;
import com.oculifelis.prismaticanomaly.entity.mob.CrestRaptorEntity;
import com.oculifelis.prismaticanomaly.entity.mob.WardenBeastEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The Crest Raptor: the crouch, spring and landing of the pounce, and the flare where it rears and opens the fan of glass
 * behind its skull into a rainbow disc. While the disc is open each pane throws its own colour of light, and a ring of
 * rainbow light runs out over the ground as far as the slow reaches.
 */
public class CrestRaptorRenderer extends KitMobRenderer<CrestRaptorEntity> {
    public CrestRaptorRenderer(EntityRendererProvider.Context context) {
        super(context, "crest_raptor", 0.5F, 0.2F);
    }

    @Override
    protected boolean pose(CrestRaptorEntity raptor, KitModel m, float pt) {
        int move = raptor.shownMove();
        float age = raptor.shownAge(pt);
        if (move == WardenBeastEntity.SPECIAL_MOVE) {
            m.apply("pounce", age / 20.0F, 1);
            return false;
        }
        if (move == WardenBeastEntity.CAST_MOVE) {
            m.apply("flare", age / 20.0F, 1);
            return false;
        }
        float swing = raptor.getAttackAnim(pt);
        if (swing > 0) m.apply("attack", swing * m.clipLength("attack"), 1);
        return true;
    }

    @Override
    protected void effects(CrestRaptorEntity raptor, KitModel m, float body, float pt, PoseStack pose, MultiBufferSource buffers) {
        if (raptor.shownMove() != WardenBeastEntity.CAST_MOVE) return;
        float age = raptor.shownAge(pt);
        float open = Mth.clamp(age / 9.0F, 0, 1) * (1 - Mth.clamp((age - 20) / 5.0F, 0, 1));
        if (open <= 0) return;
        Vec3 c = at(m, "crest", body);
        double yaw = Math.toRadians(body);
        Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        int[] spec = PrismaticLightGeometry.SPECTRUM;
        for (int k = 0; k < 7; k++) {
            double a = (k / 6.0 - 0.5) * Math.PI * 1.6;
            double r = 0.55 * open;
            Vec3 p = c.add(side.scale(Math.sin(a) * r)).add(0, Math.cos(a) * r, 0);
            glowAt(p, pose, buffers, 0.35F + 0.25F * open, spec[k], 0.55F * open);
        }
        glowAt(c, pose, buffers, 0.9F * open, 0xFFFFFF, 0.35F * open);
        float ring = age - CrestRaptorEntity.FLARE_HIT;
        if (ring > 0 && ring < 12) {
            float f = ring / 12.0F;
            var out = PrismaticLightGeometry.light(buffers);
            for (int k = 0; k < 3; k++) {
                double rad = CrestRaptorEntity.FLARE_RANGE * Math.min(1, f + k * 0.08);
                PrismaticLightGeometry.halo(pose, out, rad, 0.35, 0.08 + 0.02 * k, 48, spec[(k * 2 + (int) ring) % 7], 0.45F * (1 - f));
            }
        }
    }
}
