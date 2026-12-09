package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.CometDiveEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;

/**
 * Launch: a pillar of light kicks the caster skyward off a ring of sparks. Hover: the caster burns like a held star while
 * a reticle of turning rainbow rings locks onto the ground below. Dive: a comet with a white-hot head of see-through
 * flame and a long spectrum tail. Landing: a white crater flash, a rolling ring and a crown of flame thrown up.
 */
public class CometDiveRenderer extends EntityRenderer<CometDiveEntity> {
    private int shook = -1;

    public CometDiveRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(CometDiveEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(CometDiveEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.age() + partial;
        Minecraft mc = Minecraft.getInstance();
        VertexConsumer lightVc = TertiaryFx.light(buffers);
        Quaternionf cam = TertiaryFx.camera();
        Vec3 here = new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()), Mth.lerp(partial, e.zo, e.getZ()));
        Vec3 target = e.target().subtract(here);
        int dive = e.diveTick();
        int impact = e.impactTick();
        LivingEntity owner = e.level().getEntity(e.ownerId()) instanceof LivingEntity l ? l : null;
        boolean firstPerson = owner != null && owner == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        Vec3 body = owner != null && impact < 0 ? owner.getPosition(partial).subtract(here) : Vec3.ZERO;
        Vec3 chest = body.add(0, owner != null ? owner.getBbHeight() * 0.55 : 1, 0);

        if (impact >= 0) {
            impact(pose, buffers, lightVc, cam, e, t - impact);
            return;
        }

        if (dive < 0 && t < CometDiveEntity.LAUNCH) {
            // Launch: pillar from where the caster stood, fading as they climb; a spark ring kicks out on the ground.
            float f = t / CometDiveEntity.LAUNCH;
            Vec3 ground = e.target().subtract(here);
            Vec3 top = body;
            TertiaryFx.column(pose, lightVc, ground, top, 0.9 * (1 - f) + 0.2, 0.25, 10, t * 0.4F, 0xFFE9B0, (1 - f) * 0.7F);
            TertiaryFx.column(pose, lightVc, ground, top, 0.3, 0.08, 8, -t * 0.5F, 0xFFFFFF, 1 - f);
            for (int c = 0; c < 3; c++) {
                float w = Mth.clamp(f * 1.6F - c * 0.15F, 0, 1);
                TertiaryFx.ring(pose, lightVc, ground.add(0, 0.08, 0), 0.8 + w * 5, 0.25 * (1 - w), 64, SPECTRUM[c * 2], (1 - w));
            }
            TertiaryFx.groundGlow(pose, buffers, ground.add(0, 0.05, 0), 2.6, 0xFFE9B0, 1 - f);
            if (!firstPerson) {
                for (int k = 0; k < 4; k++) {
                    TertiaryFx.flamePlane(pose, buffers, cam, body.add(0, -0.3 - k * 0.55, 0), 0.6F - k * 0.1F, 1.6F, k * 40F + t * 9,
                            SPECTRUM[k % SPECTRUM.length], (1 - f) * 0.85F);
                }
            }
            return;
        }

        if (dive < 0) {
            // Hover: the caster becomes a held star, and the reticle locks onto the ground.
            float h = (t - CometDiveEntity.LAUNCH) / (CometDiveEntity.HOVER_END - CometDiveEntity.LAUNCH);
            float in = Mth.clamp((t - CometDiveEntity.LAUNCH) / 4F, 0, 1);
            float pulse = 0.85F + 0.15F * Mth.sin(t * 0.9F);
            if (!firstPerson) {
                TertiaryFx.glowAt(pose, buffers, chest, (2.2F + h) * pulse, 0xFFF3D0, in * 0.8F);
                for (int k = 0; k < 6; k++) {
                    double a = t * 0.18 + k * Math.TAU / 6;
                    Vec3 orbit = new Vec3(Math.cos(a) * 1.1, Math.sin(a * 2) * 0.3, Math.sin(a) * 1.1);
                    TertiaryFx.flamePlane(pose, buffers, cam, chest.add(orbit), 0.32F, 0.8F, (float) Math.toDegrees(a), SPECTRUM[k], in * 0.8F);
                }
            }
            TertiaryFx.ring(pose, lightVc, chest.add(0, -0.9, 0), 1.3 + 0.2 * Mth.sin(t * 0.3F), 0.08, 48, SPECTRUM[(int) (t * 0.2F) % SPECTRUM.length], in);
            reticle(pose, buffers, lightVc, target, t, in, h);
            // A dotted guide line from the caster to the mark.
            Vec3 line = target.subtract(chest);
            int dots = Mth.clamp((int) (line.length() * 1.5), 4, 80);
            for (int k = 1; k < dots; k++) {
                double f = k / (double) dots;
                double run = (f * dots * 0.25 - t * 0.3) % 1.0;
                if (run < 0) run += 1;
                if (run > 0.45) continue;
                Vec3 a = chest.add(line.scale(f)), b = chest.add(line.scale(Math.min(1, f + 0.4 / dots)));
                beam(pose, lightVc, a, b, 0.05, 0xFFFFFF, in * 0.55F);
            }
            return;
        }

        // Dive: a comet. White-hot head of layered flame planes, a tail of spectrum flame streaming back along the path.
        float d = t - dive;
        Vec3 dir = target.subtract(chest);
        dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(0, -1, 0) : dir.normalize();
        float grow = Mth.clamp(d / 3F, 0, 1);
        reticle(pose, buffers, lightVc, target, t, 1, 1);
        double tailLen = 24 * grow;
        // Rainbow tail: one tapering shaft per colour, fanned slightly apart so the bands read side by side.
        {
            Vec3 tu = dir.cross(Math.abs(dir.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
            Vec3 tv = dir.cross(tu);
            for (int c = 0; c < SPECTRUM.length; c++) {
                double a = c * Math.TAU / SPECTRUM.length + t * 0.05;
                Vec3 spread = tu.scale(Math.cos(a)).add(tv.scale(Math.sin(a)));
                Vec3 tailEnd = chest.subtract(dir.scale(tailLen)).add(spread.scale(1.6 * grow));
                TertiaryFx.column(pose, lightVc, chest.add(spread.scale(0.4)), tailEnd, 1.1 * grow, 0.08, 8, t * 0.3F + c,
                        SPECTRUM[c], 0.55F * grow);
            }
            TertiaryFx.column(pose, lightVc, chest, chest.subtract(dir.scale(tailLen * 0.6)), 0.9 * grow, 0.05, 10, -t * 0.4F, 0xFFFFFF, 0.8F * grow);
        }
        for (int k = 0; k < 14; k++) {
            double f = k / 13.0;
            Vec3 at = chest.subtract(dir.scale(f * tailLen * 0.55)).add(wobble(t, k).scale(f * 0.6));
            float size = (float) (2.6 * (1 - f * 0.75)) * grow;
            int c = SPECTRUM[k % SPECTRUM.length];
            if (k > 0 || !firstPerson) {
                TertiaryFx.flamePlane(pose, buffers, cam, at, size, size * 1.6F, (float) (t * 17 + k * 47), k < 2 ? 0xFFF6E0 : c,
                        (float) (1 - f * 0.85));
            }
        }
        if (!firstPerson) {
            TertiaryFx.glowAt(pose, buffers, chest, 4.6F * grow, 0xFFFFFF, grow);
            TertiaryFx.glowAt(pose, buffers, chest, 8.5F * grow, 0xFFC873, grow * 0.6F);
            // The meteor's head: a cluster of white-hot crystal around the caster.
            for (int k = 0; k < 7; k++) {
                Vec3 axis = wobble(k * 3.7F, k).normalize().scale(1.2 + 0.3 * (k % 3));
                TertiaryFx.crystal(pose, buffers, chest.subtract(axis.scale(0.4)), axis, 0.45, 5, 0.5, t * 0.1F + k, k % 2 == 0 ? 0xFFF6E0 : 0xFFC873, grow);
            }
        }
        // Speed streaks around the tail.
        for (int k = 0; k < 10; k++) {
            double a = k * Math.TAU / 10 + t * 0.2;
            Vec3 u = dir.cross(Math.abs(dir.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
            Vec3 v = dir.cross(u);
            Vec3 off = u.scale(Math.cos(a) * 2.4).add(v.scale(Math.sin(a) * 2.4));
            double phase = ((t * 0.7 + k * 0.37) % 1.0);
            Vec3 a0 = chest.add(off).subtract(dir.scale(phase * 6));
            beam(pose, lightVc, a0, a0.subtract(dir.scale(5)), 0.08, k % 2 == 0 ? 0xFFFFFF : SPECTRUM[k % SPECTRUM.length], grow * 0.7F);
        }
    }

    private static Vec3 wobble(float t, int k) {
        return new Vec3(Math.sin(t * 0.9 + k * 1.7), Math.cos(t * 0.7 + k), Math.sin(t * 1.1 + k * 0.6));
    }

    /** The landing mark: three counter-turning spectrum rings that tighten, cross-hairs, and a soft ground glow. */
    private static void reticle(PoseStack pose, MultiBufferSource buffers, VertexConsumer lightVc, Vec3 at, float t, float in, float lock) {
        Vec3 g = at.add(0, 0.08, 0);
        double tight = 1 - 0.45 * lock;
        for (int c = 0; c < 3; c++) {
            double r = (2.2 + c * 1.6) * tight;
            float spin = (c % 2 == 0 ? 1 : -1) * t * (0.05F + c * 0.02F);
            int segs = 6 + c * 2;
            for (int s = 0; s < segs; s++) {
                double a0 = spin + s * Math.TAU / segs, a1 = a0 + Math.TAU / segs * 0.6;
                Vec3 p0 = g.add(Math.cos(a0) * r, c * 0.02, Math.sin(a0) * r), p1 = g.add(Math.cos(a1) * r, c * 0.02, Math.sin(a1) * r);
                beam(pose, lightVc, p0, p1, 0.09, SPECTRUM[(c * 2 + s) % SPECTRUM.length], in * 0.9F);
            }
        }
        double cross = 6.2 * tight;
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + Math.PI / 4;
            Vec3 o = new Vec3(Math.cos(a), 0, Math.sin(a));
            beam(pose, lightVc, g.add(o.scale(cross * 0.55)), g.add(o.scale(cross)), 0.07, 0xFFFFFF, in);
        }
        TertiaryFx.groundGlow(pose, buffers, g, 2.4 * tight, 0xFFE2A0, in * (0.5F + 0.3F * lock));
        TertiaryFx.glowAt(pose, buffers, g.add(0, 0.3, 0), 0.9F, 0xFFFFFF, in * (0.6F + 0.4F * Mth.sin(t * 0.8F)));
    }

    private void impact(PoseStack pose, MultiBufferSource buffers, VertexConsumer lightVc, Quaternionf cam, CometDiveEntity e, float s) {
        float life = s / CometDiveEntity.AFTER;
        if (life >= 1) return;
        if (shook != e.getId()) {
            shook = e.getId();
            Vec3 camPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            PrismaticCameraShake.trigger((float) Mth.clampedLerp(1.0, 0.2, camPos.distanceTo(e.position()) / 32.0), 12);
        }
        float flash = Mth.clamp(1 - s / 5F, 0, 1);
        if (flash > 0) {
            TertiaryFx.glowAt(pose, buffers, new Vec3(0, 1, 0), 13F * flash, 0xFFFFFF, flash);
        }
        // Light column straight up from the crater.
        float pillar = Mth.clamp(1 - s / 16F, 0, 1);
        if (pillar > 0) {
            double h = 34 * Math.min(1, s / 2F + 0.3);
            TertiaryFx.column(pose, lightVc, Vec3.ZERO, new Vec3(0, h, 0), 2.6 * pillar + 0.4, 0.9 * pillar, 12, s * 0.3F, 0xFFE2A0, pillar * 0.7F);
            TertiaryFx.column(pose, lightVc, Vec3.ZERO, new Vec3(0, h, 0), 1.0 * pillar + 0.15, 0.35 * pillar, 10, -s * 0.4F, 0xFFFFFF, pillar);
        }
        // Shockwave dome: a half-sphere of light swelling out and thinning.
        float dome = Mth.clamp(s / 9F, 0, 1);
        if (dome > 0 && dome < 1) {
            double R = 1.5 + 9.5 * PrismaticFxHelper.easeOutCubic(dome);
            for (int k = 0; k < 7; k++) {
                double el = k * (Math.PI / 2) / 7;
                TertiaryFx.ring(pose, lightVc, new Vec3(0, Math.sin(el) * R * 0.6, 0), Math.cos(el) * R, 0.22 * (1 - dome) + 0.05, 72,
                        k == 0 ? 0xFFFFFF : SPECTRUM[k % SPECTRUM.length], (1 - dome) * (1 - k / 8F));
            }
        }
        // Debris: glowing chunks thrown out on arcs and falling back.
        float deb = Mth.clamp(1 - s / 22F, 0, 1);
        for (int k = 0; k < 18 && deb > 0; k++) {
            double a = k * Math.TAU / 18 + Math.sin(k * 5.1) * 0.3;
            double speed = 0.35 + 0.15 * ((k * 7) % 5) / 4.0;
            double up = 0.45 + 0.25 * ((k * 3) % 4) / 3.0;
            double tt = Math.min(s, 20);
            Vec3 at = new Vec3(Math.cos(a) * speed * tt, Math.max(0.2, up * tt - 0.045 * tt * tt), Math.sin(a) * speed * tt);
            int c = SPECTRUM[k % SPECTRUM.length];
            TertiaryFx.crystal(pose, buffers, at, wobble(s * 0.5F, k).normalize().scale(0.45), 0.16, 4, 0.5, s * 0.4F + k, c, deb);
            TertiaryFx.glowAt(pose, buffers, at, 0.8F, c, deb * 0.8F);
        }
        // Crater: a bright scorched disc that cools from white through gold to violet.
        int crater = s < 4 ? 0xFFFFFF : TertiaryFx.mix(0xFFC861, 0x9A5AFF, (s - 4) / 16F);
        TertiaryFx.groundGlow(pose, buffers, new Vec3(0, 0.06, 0), 4.6, crater, 1 - life);
        // Shock rings.
        for (int c = 0; c < 3; c++) {
            float w = Mth.clamp((s - c * 2) / 10F, 0, 1);
            if (w <= 0 || w >= 1) continue;
            TertiaryFx.ring(pose, lightVc, new Vec3(0, 0.12 + c * 0.03, 0), 12 * PrismaticFxHelper.easeOutCubic(w), 0.7 * (1 - w), 96,
                    c == 0 ? 0xFFFFFF : SPECTRUM[c * 3 % SPECTRUM.length], 1 - w);
        }
        // Crown of flame thrown up around the rim, falling back.
        float crown = Mth.clamp(1 - s / 14F, 0, 1);
        for (int k = 0; k < 14 && crown > 0; k++) {
            double a = k * Math.TAU / 14;
            double r = 1.2 + s * 0.25;
            double up = Math.sin(Math.min(1, s / 12F) * Math.PI) * (1.5 + (k % 3) * 0.5);
            Vec3 at = new Vec3(Math.cos(a) * r, 0.3 + up, Math.sin(a) * r);
            TertiaryFx.flamePlane(pose, buffers, cam, at, 0.55F, 1.5F, k * 25F, SPECTRUM[k % SPECTRUM.length], crown);
        }
        // Fresh cracks of light radiating out from the crater.
        float crack = Mth.clamp(1 - s / 20F, 0, 1);
        for (int k = 0; k < 9; k++) {
            double a = k * Math.TAU / 9 + 0.3 * Math.sin(k * 3.1);
            Vec3 prev = new Vec3(0, 0.1, 0);
            for (int j = 1; j <= 4; j++) {
                double r = j * 1.4 * Math.min(1, s / 3F + 0.3);
                double bend = Math.sin(k * 2.3 + j * 1.9) * 0.35;
                Vec3 p = new Vec3(Math.cos(a + bend) * r, 0.1, Math.sin(a + bend) * r);
                beam(pose, lightVc, prev, p, 0.08 * (1 - j * 0.15), j == 1 ? 0xFFFFFF : SPECTRUM[(k + j) % SPECTRUM.length], crack);
                prev = p;
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(CometDiveEntity entity) {
        return TertiaryFx.WHITE;
    }
}
