package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.quad;

/**
 * A faceted hardlight mirror: a disc of alternating glass wedges with a sheen that sweeps across, a double rainbow rim
 * set with crystal points, an arrow showing which way it throws, and a thread of light to its partner.
 */
public class GalleryMirrorRenderer extends EntityRenderer<GalleryMirrorEntity> {
    private static final int WEDGES = 12;

    public GalleryMirrorRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(GalleryMirrorEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(GalleryMirrorEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.age() + partial;
        float open = PrismaticFxHelper.easeOutBack(Mth.clamp(t / GalleryMirrorEntity.OPEN, 0, 1));
        float fade = Mth.clamp((e.duration() - t) / GalleryMirrorEntity.FADE, 0, 1);
        float alpha = Mth.clamp(t / 5F, 0, 1) * fade;
        if (alpha <= 0.01F) return;
        GalleryMirrorEntity partner = e.partner();
        boolean linked = partner != null;
        float flash = Mth.clamp(1 - (t - e.flashTick()) / 10F, 0, 1);

        Vec3 n = e.facing().normalize();
        Vec3 u = n.cross(Math.abs(n.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 v = n.cross(u);
        double r = GalleryMirrorEntity.radius() * Math.min(open, 1.15F) * (0.6 + 0.4 * fade);
        float spin = (1 - Math.min(open, 1)) * 2.5F + t * 0.004F;
        float glow = (linked ? 1F : 0.55F + 0.15F * Mth.sin(t * 0.15F)) * alpha;

        VertexConsumer glass = TertiaryFx.glass(buffers);
        VertexConsumer lightVc = TertiaryFx.light(buffers);

        // Faceted glass face: alternating wedges, the sheen a bright band that sweeps over them.
        double sheen = ((t * 0.025) % 1.6) - 0.3;
        for (int k = 0; k < WEDGES; k++) {
            double a0 = spin + k * Math.TAU / WEDGES, a1 = spin + (k + 1) * Math.TAU / WEDGES;
            Vec3 p0 = at(u, v, r, a0), p1 = at(u, v, r, a1);
            Vec3 mid = p0.add(p1).scale(0.5);
            double across = (mid.dot(u) + mid.dot(v)) / (r * 2.4) + 0.5;
            float shine = (float) Math.max(0, 1 - Math.abs(across - sheen) * 5);
            int c = k % 2 == 0 ? 0xCFE9FF : 0x9FC4F0;
            c = TertiaryFx.mix(c, 0xFFFFFF, Math.max(shine, flash));
            quad(pose, glass, Vec3.ZERO, p0, p1, Vec3.ZERO, c, alpha * (0.55F + 0.25F * shine + 0.2F * flash));
            beam(pose, lightVc, Vec3.ZERO, p0, 0.03, 0xFFFFFF, glow * 0.45F);
            if (shine > 0.05F) quad(pose, lightVc, Vec3.ZERO, p0, p1, Vec3.ZERO, 0xFFFFFF, alpha * shine * 0.25F);
        }

        // Portal surface: rings of light running inward when linked, so the glass reads as a way through.
        if (linked) {
            for (int ring = 0; ring < 4; ring++) {
                float f = 1 - (((t * 0.02F) + ring * 0.25F) % 1F);
                double rr = r * 0.9 * f;
                for (int k = 0; k < 32; k++) {
                    double a0 = k * Math.TAU / 32, a1 = (k + 1) * Math.TAU / 32;
                    beam(pose, lightVc, at(u, v, rr, a0).add(n.scale(0.02)), at(u, v, rr, a1).add(n.scale(0.02)), 0.05,
                            SPECTRUM[(k / 4 + ring) % SPECTRUM.length], glow * 0.55F * (float) Math.sin(f * Math.PI));
                }
            }
        }
        // Frame: a wide pale-gold hardlight band behind the rims, so the mirror has a solid border at range.
        for (int k = 0; k < 48; k++) {
            double a0 = spin + k * Math.TAU / 48, a1 = spin + (k + 1) * Math.TAU / 48;
            quad(pose, glass, at(u, v, r * 0.98, a0), at(u, v, r * 1.2, a0), at(u, v, r * 1.2, a1), at(u, v, r * 0.98, a1),
                    k % 2 == 0 ? 0xFFE6A8 : 0xF2C46A, alpha * 0.8F);
            beam(pose, lightVc, at(u, v, r * 1.2, a0), at(u, v, r * 1.2, a1), 0.05, 0xFFF4D0, glow * 0.9F);
        }
        // Double rim: an outer spectrum band and an inner white line.
        for (int k = 0; k < 48; k++) {
            double a0 = spin + k * Math.TAU / 48, a1 = spin + (k + 1) * Math.TAU / 48;
            int c = SPECTRUM[(k / 7 + (int) (t * 0.08F)) % SPECTRUM.length];
            beam(pose, lightVc, at(u, v, r * 1.09, a0), at(u, v, r * 1.09, a1), 0.13, c, glow);
            beam(pose, lightVc, at(u, v, r * 0.95, a0), at(u, v, r * 0.95, a1), 0.05, 0xFFFFFF, glow * 0.9F);
        }
        // Crystal points around the frame: four long at the compass, eight short between.
        for (int k = 0; k < 12; k++) {
            double a = spin + k * Math.TAU / 12;
            boolean big = k % 3 == 0;
            Vec3 dir = at(u, v, 1, a);
            TertiaryFx.gem(pose, buffers, dir.scale(r * 1.18), dir.scale(big ? 1.3 : 0.6), big ? 0.22 : 0.12, 5, 0.5,
                    (float) a, SPECTRUM[k % SPECTRUM.length], alpha);
        }

        // Exit arrow: a crystal along the facing, so the player can read which way shots will leave.
        TertiaryFx.gem(pose, buffers, n.scale(-0.15), n.scale(1.6), 0.24, 5, 0.55, t * 0.05F, linked ? 0xFFD86B : 0x9FC4F0, alpha);
        TertiaryFx.glowAt(pose, buffers, Vec3.ZERO, (float) (r * (0.55 + 1.1 * flash)), 0xFFFFFF, alpha * (0.25F + 0.7F * flash));
        TertiaryFx.glowAt(pose, buffers, Vec3.ZERO, (float) (r * 1.9), linked ? 0xBFE6FF : 0x9FC4F0, alpha * 0.28F);
        if (flash > 0) {
            double rr = r * (1.1 + (1 - flash) * 1.4);
            for (int k = 0; k < 40; k++) {
                double a0 = k * Math.TAU / 40, a1 = (k + 1) * Math.TAU / 40;
                beam(pose, lightVc, at(u, v, rr, a0), at(u, v, rr, a1), 0.12, SPECTRUM[k % SPECTRUM.length], alpha * flash);
            }
        }

        // Link thread to the partner, drawn by one of the pair only: a beaded arc of light that runs along.
        if (linked && e.getId() < partner.getId()) {
            Vec3 here = new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()), Mth.lerp(partial, e.zo, e.getZ()));
            Vec3 there = new Vec3(Mth.lerp(partial, partner.xo, partner.getX()), Mth.lerp(partial, partner.yo, partner.getY()),
                    Mth.lerp(partial, partner.zo, partner.getZ())).subtract(here);
            double len = there.length();
            Vec3 lift = new Vec3(0, Math.min(5, len * 0.22), 0);
            int segs = Mth.clamp((int) (len * 2), 8, 96);
            Vec3 prev = Vec3.ZERO;
            for (int k = 1; k <= segs; k++) {
                double f = k / (double) segs;
                Vec3 p = there.scale(f).add(lift.scale(4 * f * (1 - f)));
                double run = (f * len * 0.5 - t * 0.12) % 1.0;
                float bead = (float) Math.max(0, 1 - Math.abs(run < 0 ? run + 1 : run) * 3);
                beam(pose, lightVc, prev, p, 0.07 + 0.09 * bead, SPECTRUM[(k / 3) % SPECTRUM.length], alpha * (0.35F + 0.25F * bead));
                beam(pose, lightVc, prev, p, 0.025 + 0.05 * bead, 0xFFFFFF, alpha * (0.5F + 0.5F * bead));
                prev = p;
            }
        }

        // Something going in: light pours into the glass where it struck and is drawn down into the centre.
        float inAge = t - e.inTick();
        if (inAge >= 0 && inAge < 14) {
            float k = 1 - inAge / 14F;
            Vec3 at = e.inPoint();
            int c = e.inColor();
            TertiaryFx.glowAt(pose, buffers, at, (float) (1.1 + 1.6 * k), c, alpha * k);
            TertiaryFx.glowAt(pose, buffers, at, (float) (0.5 + 0.6 * k), 0xFFFFFF, alpha * k);
            for (int s = 0; s < 3; s++) {
                double rr = r * (0.95 - ((inAge * 0.09 + s / 3.0) % 1.0) * 0.85);
                float ring = alpha * k * (float) (0.4 + 0.6 * (rr / r));
                for (int j = 0; j < 32; j++) {
                    double a0 = j * Math.TAU / 32, a1 = (j + 1) * Math.TAU / 32;
                    beam(pose, lightVc, at(u, v, rr, a0).subtract(n.scale(0.03)), at(u, v, rr, a1).subtract(n.scale(0.03)), 0.07,
                            SPECTRUM[(j / 4 + s) % SPECTRUM.length], ring);
                }
            }
            for (int j = 0; j < 8; j++) {
                double a = j * Math.TAU / 8 + t * 0.2;
                Vec3 rim = at(u, v, r * 0.95, a).subtract(n.scale(0.03));
                beam(pose, lightVc, rim, rim.scale(0.15), 0.05, SPECTRUM[j % SPECTRUM.length], alpha * k * 0.8F);
            }
        }
        // A shot thrown out: a burst on the face and a cone of streaks along the facing.
        float outAge = t - e.outTick();
        if (outAge >= 0 && outAge < 12) {
            float k = 1 - outAge / 12F;
            double reach = 1.5 + outAge * 0.7;
            TertiaryFx.glowAt(pose, buffers, n.scale(0.4), (float) (r * (0.9 + 0.8 * (1 - k))), 0xFFFFFF, alpha * k);
            for (int j = 0; j < 12; j++) {
                double a = j * Math.TAU / 12 + j * 0.37;
                Vec3 side = at(u, v, 1, a);
                Vec3 p0 = n.scale(0.2 + outAge * 0.35).add(side.scale(0.3 * r));
                Vec3 p1 = n.scale(reach).add(side.scale(r * (0.45 + 0.25 * (1 - k))));
                beam(pose, lightVc, p0, p1, 0.06 * k + 0.02, SPECTRUM[j % SPECTRUM.length], alpha * k);
            }
        }

        // A bent beam leaving this mirror.
        float beamAge = t - e.beamTick();
        if (beamAge >= 0 && beamAge < GalleryMirrorEntity.BEAM_TICKS) {
            float b = Math.min(1F, (GalleryMirrorEntity.BEAM_TICKS - beamAge) / 6F);
            Vec3 end = n.scale(e.beamLength());
            int c = e.beamColor();
            TertiaryFx.column(pose, lightVc, n.scale(0.2), end, 0.9 * b, 0.6 * b, 10, t * 0.3F, c, alpha * b * 0.6F);
            TertiaryFx.column(pose, lightVc, n.scale(0.2), end, 0.3 * b, 0.22 * b, 8, -t * 0.3F, 0xFFFFFF, alpha * b);
            TertiaryFx.glowAt(pose, buffers, n.scale(0.3), (float) (r * 1.4) * b, c, alpha * b * 0.8F);
            TertiaryFx.glowAt(pose, buffers, end, 1.6F * b, c, alpha * b);
        }
    }

    private static Vec3 at(Vec3 u, Vec3 v, double r, double a) {
        return u.scale(Math.cos(a) * r).add(v.scale(Math.sin(a) * r));
    }

    @Override
    public ResourceLocation getTextureLocation(GalleryMirrorEntity entity) {
        return TertiaryFx.WHITE;
    }
}
