package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.SwordMeridianEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;

/** The seam while charging, then a file of hardlight swords bursting up along it and shattering. */
public class SwordMeridianRenderer extends EntityRenderer<SwordMeridianEntity> {
    private static final float BLADE = 6.4F;
    private int shookFor = -1;

    public SwordMeridianRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(SwordMeridianEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(SwordMeridianEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.age() + partial;
        Vec3 origin = e.position();
        Vec3 a = e.a().subtract(origin), b = e.b().subtract(origin);
        int count = e.bladeCount();
        Vec3[] bases = new Vec3[count];
        for (int i = 0; i < count; i++) {
            Vec3 w = e.bladePos(i, count);
            bases[i] = new Vec3(w.x, TertiaryFx.groundY(e.level(), w.x, w.y, w.z), w.z).subtract(origin);
        }
        if (!e.released()) {
            renderSeam(pose, buffers, a, b, bases, t, 1.0F, -1);
            return;
        }
        float since = t - e.release();
        float step = e.interval();
        float total = count * step + SwordMeridianEntity.RISE + SwordMeridianEntity.HOLD;
        float shatter = Mth.clamp((since - total) / SwordMeridianEntity.SHATTER, 0, 1);
        if (since >= 2 && shookFor != e.getId()) {
            shookFor = e.getId();
            PrismaticCameraShake.trigger(0.9F, (int) (count * step) + 6);
        }
        renderSeam(pose, buffers, a, b, bases, t, 1.0F - shatter, since / step);

        Vec3 along = b.subtract(a).lengthSqr() > 0.01 ? b.subtract(a).normalize() : new Vec3(1, 0, 0);
        Vec3 across = along.cross(new Vec3(0, 1, 0)).normalize();
        for (int i = 0; i < count; i++) {
            float local = since - i * step;
            if (local <= 0) continue;
            int color = SPECTRUM[i % SPECTRUM.length];
            float rise = PrismaticFxHelper.easeOutBack(Mth.clamp(local / SwordMeridianEntity.RISE, 0, 1));
            float flash = Mth.clamp(1 - local / 9F, 0, 1);
            Vec3 base = bases[i];
            // Each sword leans away from the seam, alternating sides, like a row of planted blades.
            float lean = (i % 2 == 0 ? 1 : -1) * (0.16F + 0.06F * Mth.sin(i * 1.7F));
            Vec3 up = new Vec3(0, 1, 0).add(across.scale(lean)).add(along.scale(0.10)).normalize();
            double length = BLADE * (0.82 + 0.18 * Mth.sin(i * 2.3F + 1)) * (1 + 0.15 * (i == count - 1 ? 1 : 0));
            Vec3 hilt = base.add(up.scale(-length * 0.32 + length * 0.42 * rise));
            if (shatter > 0) {
                renderShards(pose, buffers, hilt, up, length, color, i, shatter);
            } else {
                float shimmer = 0.85F + 0.15F * Mth.sin(t * 0.6F + i);
                // Broad face toward the caster at the seam's start, so the file reads as blades, not edges.
                TertiaryFx.sword(pose, buffers, hilt, up, across, length, color, Math.min(1, rise + 0.2F) * shimmer);
            }
            // Burst at the foot of each sword as it breaks the ground.
            if (flash > 0) {
                TertiaryFx.groundGlow(pose, buffers, base.add(0, 0.05, 0), 2.0 + 2.6 * (1 - flash), color, flash);
                TertiaryFx.groundGlow(pose, buffers, base.add(0, 0.06, 0), 1.3, 0xFFFFFF, flash);
                TertiaryFx.glowAt(pose, buffers, base.add(0, 0.6, 0), 2.4F * flash + 0.6F, 0xFFFFFF, flash * 0.8F);
                VertexConsumer lightVc = TertiaryFx.light(buffers);
                TertiaryFx.ring(pose, lightVc, base.add(0, 0.1, 0), 0.8 + 2.4 * (1 - flash), 0.12, 32, color, flash);
                for (int k = 0; k < 12; k++) {
                    double ang = k * Math.TAU / 12 + i;
                    Vec3 dir = new Vec3(Math.cos(ang), 0.45 + 0.5 * ((k * 7 + i) % 3) / 2.0, Math.sin(ang)).normalize();
                    double reach = 0.5 + 3.2 * (1 - flash);
                    beam(pose, lightVc, base.add(dir.scale(reach * 0.6)), base.add(dir.scale(reach)), 0.06, k % 2 == 0 ? 0xFFFFFF : color, flash);
                }
            }
        }
    }

    private void renderSeam(PoseStack pose, MultiBufferSource buffers, Vec3 a, Vec3 b, Vec3[] bases, float t, float alpha, float wave) {
        if (alpha <= 0.01F) return;
        VertexConsumer light = TertiaryFx.light(buffers);
        int n = bases.length;
        for (int i = 0; i + 1 < n; i++) {
            Vec3 p = bases[i].add(0, 0.08, 0), q = bases[i + 1].add(0, 0.08, 0);
            int color = TertiaryFx.mix(SPECTRUM[i % SPECTRUM.length], SPECTRUM[(i + 1) % SPECTRUM.length], 0.5F);
            float pulse = 0.6F + 0.4F * Mth.sin(t * 0.45F - i * 0.7F);
            float lit = wave >= 0 && wave > i ? 1.0F : 0.0F;
            beam(pose, light, p, q, 0.42 + 0.2 * lit, color, alpha * (0.45F + 0.25F * pulse));
            beam(pose, light, p, q, 0.12, 0xFFFFFF, alpha * (0.85F + 0.15F * lit));
            // A low curtain of light standing on the seam, so it reads from the side and at range.
            double h = (wave < 0 ? 0.9 + 0.35 * pulse : 0.6) * alpha;
            PrismaticLightGeometry.quad(pose, light, p, q, q.add(0, h, 0), p.add(0, h, 0), color, alpha * 0.35F * pulse);
            PrismaticLightGeometry.quad(pose, light, p.add(0, h, 0), q.add(0, h, 0), q, p, color, alpha * 0.35F * pulse);
            TertiaryFx.groundGlow(pose, buffers, p.add(0, 0.04, 0), 0.9, color, alpha * 0.55F);
            // Sparks jumping off the seam while it charges.
            if (wave < 0) {
                for (int k = 0; k < 2; k++) {
                    float ph = ((t * 0.09F + i * 0.37F + k * 0.5F) % 1F);
                    double ang = i * 2.3 + k * 3.1 + Math.floor(t * 0.09F + i * 0.37F + k * 0.5F) * 1.7;
                    Vec3 at = p.lerp(q, (k + 0.5) / 2.0);
                    Vec3 to = at.add(Math.cos(ang) * 0.5 * ph, 0.3 + 1.6 * ph, Math.sin(ang) * 0.5 * ph);
                    beam(pose, light, to.subtract(0, 0.25, 0), to, 0.05, 0xFFFFFF, alpha * (1 - ph));
                }
            }
        }
        // Blade sockets: flat diamonds where each sword will rise.
        for (int i = 0; i < n; i++) {
            if (wave >= 0 && wave > i + 1) continue;
            pose.pushPose();
            Vec3 p = bases[i];
            pose.translate(p.x, p.y + 0.07, p.z);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(t * 4 + i * 20));
            float s = 0.5F + 0.1F * Mth.sin(t * 0.3F + i);
            PrismaticLightGeometry.diamond(pose, light, s, s * 1.6, SPECTRUM[i % SPECTRUM.length], alpha * 0.9F);
            pose.popPose();
        }
        if (wave < 0) {
            // Marks at both ends while the seam is still being drawn.
            mark(pose, buffers, bases[0], t, 0xFFD86B, alpha);
            mark(pose, buffers, bases[n - 1], -t, 0x35DDFF, alpha);
        }
    }

    private void mark(PoseStack pose, MultiBufferSource buffers, Vec3 at, float t, int color, float alpha) {
        VertexConsumer light = TertiaryFx.light(buffers);
        pose.pushPose();
        pose.translate(at.x, at.y + 0.06, at.z);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(t * 3));
        PrismaticLightGeometry.halo(pose, light, 0.9, 0.08, 0, 32, color, alpha * 0.8F);
        PrismaticLightGeometry.halo(pose, light, 1.35, 0.04, 0, 40, 0xFFFFFF, alpha * 0.5F);
        for (int k = 0; k < 4; k++) {
            Vec3 o = PrismaticLightGeometry.polar(1.15, k * Math.PI / 2, 0);
            beam(pose, light, o, o.add(0, 1.4 + 0.3 * Mth.sin(t * 0.2F + k), 0), 0.03, color, alpha * 0.7F);
        }
        beam(pose, light, Vec3.ZERO, new Vec3(0, 3.2, 0), 0.05, 0xFFFFFF, alpha * 0.45F);
        pose.popPose();
    }

    private void renderShards(PoseStack pose, MultiBufferSource buffers, Vec3 hilt, Vec3 up, double length, int color, int seed, float shatter) {
        float alpha = 1 - shatter;
        for (int k = 0; k < 5; k++) {
            double along = length * (0.15 + 0.18 * k);
            double ang = seed * 2.1 + k * 1.3;
            Vec3 fly = new Vec3(Math.cos(ang), 0.6 + 0.25 * k, Math.sin(ang)).scale(shatter * (1.2 + 0.4 * k));
            Vec3 start = hilt.add(up.scale(along)).add(fly).subtract(0, shatter * shatter * 1.5, 0);
            Vec3 axis = new Vec3(Math.sin(ang * 3 + shatter * 6), Math.cos(ang * 2 + shatter * 5), Math.cos(ang)).normalize().scale(0.55);
            TertiaryFx.crystal(pose, buffers, start, axis, 0.1, 4, 0.45, (float) ang, color, alpha);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SwordMeridianEntity entity) {
        return TertiaryFx.WHITE;
    }
}
