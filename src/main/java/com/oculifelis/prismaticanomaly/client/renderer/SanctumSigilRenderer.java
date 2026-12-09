package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.SanctumSigilEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;

/**
 * A flat ward ring on the ground, drawn at exactly the sigil's reach: a white rim with a gold inner band, a slowly
 * turning seven-point star, and seven rune glyphs on the rim. Unlit glyphs are pale gold outlines; a lit glyph fills
 * with its spectrum colour and sends up a short flickering spark.
 */
public class SanctumSigilRenderer extends EntityRenderer<SanctumSigilEntity> {
    private static final int GOLD = 0xFFD86B;
    private static final int PALE = 0xFFF2BD;
    private static final double Y = 0.06;

    public SanctumSigilRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(SanctumSigilEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    private static Vec3 at(double angle, double r, double y) {
        return new Vec3(-Math.sin(angle) * r, y, Math.cos(angle) * r);
    }

    @Override
    public void render(SanctumSigilEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.age() + partial;
        int released = e.releasedAt();
        float fade = released > 0 ? Mth.clamp(1 - (t - released) / SanctumSigilEntity.FADE, 0, 1) : 1;
        if (fade <= 0) return;
        float draw = PrismaticFxHelper.easeOutCubic(Mth.clamp(t / 10F, 0, 1));
        double r = e.radius();
        VertexConsumer vc = TertiaryFx.light(buffers);

        // rim and inner band, drawn round from the north as the sigil opens
        int segs = 96;
        for (int k = 0; k < segs * draw; k++) {
            double a0 = k * Math.TAU / segs, a1 = (k + 1) * Math.TAU / segs;
            beam(pose, vc, at(a0, r, Y), at(a1, r, Y), 0.05, 0xFFFFFF, 0.7F * fade);
            beam(pose, vc, at(a0, r - 0.12, Y), at(a1, r - 0.12, Y), 0.09,
                    SPECTRUM[(k / 6 + (int) (t * 0.08F)) % SPECTRUM.length], 0.28F * fade);
            beam(pose, vc, at(a0, r * 0.62, Y), at(a1, r * 0.62, Y), 0.035, GOLD, 0.5F * fade);
        }

        // a slow seven-point star inside the band
        double spin = t * 0.008;
        double star = r * 0.62;
        for (int i = 0; i < 7; i++) {
            double a0 = spin + i * Math.TAU / 7, a1 = spin + (i + 3) * Math.TAU / 7;
            Vec3 p0 = at(a0, star, Y + 0.005), p1 = at(a1, star, Y + 0.005);
            beam(pose, vc, p0, p0.lerp(p1, draw), 0.03, PALE, 0.42F * fade);
        }
        TertiaryFx.groundGlow(pose, buffers, new Vec3(0, Y - 0.01, 0), r * 0.9, GOLD, 0.12F * fade * draw);

        // rim glyphs: these sit where the bolts start
        int lit = e.lit();
        for (int i = 0; i < SanctumSigilEntity.GLYPHS; i++) {
            double a = i * Math.TAU / SanctumSigilEntity.GLYPHS;
            Vec3 c = at(a, r, Y + 0.01);
            Vec3 out = at(a, 1, 0), side = at(a + Math.PI / 2, 1, 0);
            boolean on = i < lit;
            int color = on ? SPECTRUM[i] : PALE;
            float alpha = (on ? 0.95F : 0.45F) * fade * draw;
            double s = on ? 0.3 : 0.24;
            Vec3 n = c.add(out.scale(s)), so = c.subtract(out.scale(s)), ea = c.add(side.scale(s * 0.6)), we = c.subtract(side.scale(s * 0.6));
            beam(pose, vc, n, ea, 0.04, color, alpha);
            beam(pose, vc, ea, so, 0.04, color, alpha);
            beam(pose, vc, so, we, 0.04, color, alpha);
            beam(pose, vc, we, n, 0.04, color, alpha);
            beam(pose, vc, c.subtract(out.scale(s * 0.45)), c.add(out.scale(s * 0.45)), 0.03, color, alpha * 0.8F);
            if (on) {
                float flick = 0.75F + 0.25F * Mth.sin(t * 0.5F + i * 1.7F);
                beam(pose, vc, c, c.add(0, 0.45 + 0.25 * flick, 0), 0.06, color, 0.6F * fade * flick);
                TertiaryFx.groundGlow(pose, buffers, c, 0.55, color, 0.35F * fade);
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SanctumSigilEntity entity) {
        return TertiaryFx.WHITE;
    }
}
