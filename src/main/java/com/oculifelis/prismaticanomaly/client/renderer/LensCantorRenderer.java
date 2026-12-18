package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.model.KitModel;
import com.oculifelis.prismaticanomaly.entity.mob.LensCantorEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The Lens Cantor: the focus, where the prism rises into line with the lens and the drums of the head draw out, then the
 * burn. While locked on, a thin rainbow thread runs from the lens to the target and tightens; at the burn it becomes a
 * thick beam with a white core.
 */
public class LensCantorRenderer extends KitMobRenderer<LensCantorEntity> {
    private static final int CYAN = 0x35DDFF, ROSE = 0xFF58CF;

    public LensCantorRenderer(EntityRendererProvider.Context context) {
        super(context, "lens_cantor", 0.45F, 0.17F);
    }

    @Override
    protected boolean pose(LensCantorEntity cantor, KitModel m, float pt) {
        if (cantor.beamTarget() == null) return true;
        float age = cantor.beamAge(pt);
        if (age < LensCantorEntity.LOCK_TICKS) {
            m.apply("focus", age / 20.0F, 1);
        } else {
            m.apply("burn", (age - LensCantorEntity.LOCK_TICKS) / 20.0F, 1);
        }
        return false;
    }

    @Override
    protected void effects(LensCantorEntity cantor, KitModel m, float body, float pt, PoseStack pose, MultiBufferSource buffers) {
        float t = cantor.tickCount + pt;
        Vec3 orb = at(m, "orbgem", body);
        glowAt(orb, pose, buffers, 0.28F + 0.04F * Mth.sin(t * 0.4F), ROSE, 0.5F);
        Entity target = cantor.beamTarget();
        if (target == null) return;
        float age = cantor.beamAge(pt);
        Vec3 lens = at(m, "lens", body);
        Vec3 base = cantor.getPosition(pt);
        Vec3 aim = target.getPosition(pt).add(0, target.getBbHeight() * 0.6, 0).subtract(base);
        // glows first: each glow takes its own buffer, which would end a light buffer taken before it
        if (age < LensCantorEntity.LOCK_TICKS) {
            float f = age / LensCantorEntity.LOCK_TICKS;
            int[] spec = PrismaticLightGeometry.SPECTRUM;
            int c = spec[(int) (t * 0.5F) % spec.length];
            glowAt(lens, pose, buffers, 0.25F + 0.35F * f, CYAN, 0.4F + 0.4F * f);
            glowAt(aim, pose, buffers, 0.2F + 0.25F * f, c, 0.4F * f);
            var out = PrismaticLightGeometry.light(buffers);
            PrismaticLightGeometry.beam(pose, out, lens, aim, 0.03 + 0.05 * f, c, 0.35F + 0.35F * f);
        } else {
            float b = age - LensCantorEntity.LOCK_TICKS;
            float fade = 1 - Mth.clamp((b - LensCantorEntity.BURN_TICKS + 4) / 4.0F, 0, 1);
            float pulse = 0.85F + 0.15F * Mth.sin(t * 2.1F);
            glowAt(lens, pose, buffers, 0.8F * pulse, CYAN, 0.8F * fade);
            glowAt(aim, pose, buffers, 0.7F * pulse, 0xFFD86B, 0.6F * fade);
            var out = PrismaticLightGeometry.light(buffers);
            PrismaticLightGeometry.beam(pose, out, lens, aim, 0.32 * pulse, CYAN, 0.45F * fade);
            PrismaticLightGeometry.beam(pose, out, lens, aim, 0.12 * pulse, 0xFFFFFF, 0.8F * fade);
        }
    }
}
