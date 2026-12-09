package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.client.PrismaticCameraShake;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.HardlightColossusEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.SPECTRUM;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.beam;
import static com.oculifelis.prismaticanomaly.client.renderer.PrismaticLightGeometry.quad;

/**
 * Two giant arms of hardlight crystal riding the caster's shoulders, and a hex plate across the back. Each arm is a run of
 * slim faceted crystals (upper arm, forearm, palm, jointed fingers) with light showing through the gaps at every joint and a
 * soft core glowing inside. Swinging drives one fist out along the aim with a spectral trail and a burst at the end; a hit
 * caught from behind sweeps both arms back into a crossed guard over the plate.
 */
public class HardlightColossusRenderer extends EntityRenderer<HardlightColossusEntity> {
    private static final int LIT = 0xE4FAFF;
    private static final int SHADE = 0x3D6FD8;
    private static final int CORE = 0x8FE4FF;
    private static final int EDGE = 0xE6FBFF;
    private static final double[] LIMB_AT = {0, 0.1, 0.32, 0.78, 1};
    private int shookFor = -100;

    public HardlightColossusRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(HardlightColossusEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    /** Where one arm is at a moment: its joints and how far into a punch and a guard it is. */
    private record Arm(Vec3 shoulder, Vec3 elbow, Vec3 wrist, float ext, float guard) {}

    /** Everything the arm poses are built from, so the same pose can be asked for at earlier moments (the punch trail). */
    private record Frame(HardlightColossusEntity e, Vec3 root, Vec3 fwd, Vec3 right, Vec3 up, Vec3 look, float size) {
        Arm arm(int side, float t) {
            float s = side == 0 ? 1 : -1;
            float ext = side == e.punchArm() ? punchCurve((t - e.punchTick()) / HardlightColossusEntity.PUNCH_TICKS) : 0;
            float guard = guardCurve(t - e.blockTick());
            float breathe = Mth.sin(t * 0.09F + side * 1.7F) * 0.08F;
            Vec3 out = right.scale(s);
            Vec3 shoulder = root.add(out.scale(1.85 * size)).add(up.scale(breathe));
            // Rest: a boxer's guard. Upper arm down and out, forearm raised forward, fist about head height.
            Vec3 restElbow = shoulder.add(up.scale(-1.55 * size)).add(out.scale(0.75 * size)).add(fwd.scale(0.75 * size));
            Vec3 restWrist = restElbow.add(fwd.scale(1.55 * size)).add(up.scale((0.85 + breathe) * size)).add(out.scale(-0.35 * size));
            // Punch: the fist drives out along the caster's aim.
            Vec3 punchWrist = shoulder.add(look.scale(6.2 * size)).add(out.scale(-0.9 * size));
            Vec3 punchElbow = shoulder.add(look.scale(3.0 * size)).add(out.scale(0.35 * size)).add(up.scale(0.25));
            // Guard: both forearms swing behind and cross over the back plate.
            Vec3 guardElbow = shoulder.add(out.scale(0.45 * size)).add(fwd.scale(-1.0 * size)).add(up.scale(-0.55 * size));
            Vec3 guardWrist = root.add(fwd.scale(-1.75 * size)).add(out.scale(-0.85 * size)).add(up.scale((0.15 + 0.25 * s) * size));
            Vec3 wrist = restWrist.lerp(punchWrist, ext).lerp(guardWrist, guard * (1 - ext));
            Vec3 elbow = restElbow.lerp(punchElbow, ext).lerp(guardElbow, guard * (1 - ext));
            return new Arm(shoulder, elbow, wrist, ext, guard);
        }
    }

    @Override
    public void render(HardlightColossusEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!(e.level().getEntity(e.ownerId()) instanceof LivingEntity owner)) return;
        float t = e.age() + partial;
        float form = PrismaticFxHelper.easeOutBack(Mth.clamp(t / HardlightColossusEntity.FORM, 0, 1));
        float fade = Mth.clamp((e.duration() - t) / HardlightColossusEntity.FADE, 0, 1);
        float size = Math.min(form, 1) * (0.4F + 0.6F * fade);
        float alpha = Mth.clamp(t / 6F, 0, 1) * fade;
        if (alpha <= 0.01F) return;

        Minecraft mc = Minecraft.getInstance();
        boolean firstPerson = owner == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        if (firstPerson) alpha *= 0.55F;

        // Everything is built around the owner's interpolated body, not this marker's own position.
        Vec3 ownerPos = owner.getPosition(partial);
        Vec3 here = new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()), Mth.lerp(partial, e.zo, e.getZ()));
        Vec3 base = ownerPos.subtract(here);
        float body = Mth.rotLerp(partial, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(body), 0, Mth.cos(body));
        Vec3 right = new Vec3(-Mth.cos(body), 0, -Mth.sin(body));
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 look = owner.getViewVector(partial);
        // The arms grow out of a root behind and above the caster, so they frame the caster instead of covering them.
        Vec3 root = base.add(up.scale(2.75)).add(fwd.scale(-1.25));
        Frame frame = new Frame(e, root, fwd, right, up, look, size);

        VertexConsumer glass = TertiaryFx.glass(buffers);
        VertexConsumer soft = TertiaryFx.veil(buffers);
        int since = (int) (t - e.punchTick());
        for (int side = 0; side < 2; side++) {
            Arm arm = frame.arm(side, t);
            Vec3 out = right.scale(side == 0 ? 1 : -1);
            int seam = spectral(t * 0.05F + side * 0.4F);
            float heat = Math.max(arm.ext(), arm.guard() * 0.7F);
            int core = TertiaryFx.mix(CORE, 0xFFFFFF, 0.5F * heat);
            // A soft collar of light from the root to the shoulder.
            TertiaryFx.softBeam(pose, soft, root, arm.shoulder(), 0.09 * size, CORE, alpha * 0.7F);
            shoulder(pose, buffers, glass, soft, arm.shoulder(), out, up, fwd, size, t, side, alpha);
            // Upper arm and forearm: slim crystals with a gap of light at the elbow.
            double gap = 0.16 * size;
            Vec3 ud = arm.elbow().subtract(arm.shoulder()).normalize();
            Vec3 fd = arm.wrist().subtract(arm.elbow()).normalize();
            TertiaryFx.spindle(pose, glass, soft, arm.shoulder().add(ud.scale(gap * 1.3)), arm.elbow().subtract(ud.scale(gap)), out,
                    LIMB_AT, new double[]{0.07 * size, 0.2 * size, 0.24 * size, 0.15 * size, 0.06 * size}, 0.85, 6, LIT, SHADE, core, alpha);
            TertiaryFx.spindle(pose, glass, soft, arm.elbow().add(fd.scale(gap)), arm.wrist().subtract(fd.scale(gap * 0.6)), out,
                    LIMB_AT, new double[]{0.06 * size, 0.15 * size, 0.18 * size, 0.22 * size, 0.1 * size}, 0.85, 6, LIT, SHADE, core, alpha);
            // Joint lights in the gaps.
            TertiaryFx.glowAt(pose, buffers, arm.elbow(), (float) (0.42 * size), seam, alpha * 0.85F);
            TertiaryFx.glowAt(pose, buffers, arm.elbow(), (float) (0.18 * size), 0xFFFFFF, alpha * 0.9F);
            // One thin spectral seam running down the top of each limb.
            Vec3 seamUp = out.cross(ud).normalize();
            if (seamUp.y < 0) seamUp = seamUp.scale(-1);
            TertiaryFx.softBeam(pose, soft, arm.shoulder().add(ud.scale(gap * 2)).add(seamUp.scale(0.17 * size)),
                    arm.elbow().subtract(ud.scale(gap * 1.5)).add(seamUp.scale(0.1 * size)), 0.03 * size, seam, alpha * 0.8F);
            hand(pose, buffers, glass, soft, arm.wrist(), fd, out, size, Math.max(arm.ext() * 1.6F, arm.guard()), seam, core, alpha);

            if (arm.ext() > 0.02F) trail(pose, soft, frame, side, t, size, alpha);
            if (side == e.punchArm() && since >= HardlightColossusEntity.REACH_TICKS - 1 && since <= HardlightColossusEntity.REACH_TICKS + 5) {
                float burst = 1 - (t - e.punchTick() - (HardlightColossusEntity.REACH_TICKS - 1)) / 7F;
                burst = Mth.clamp(burst, 0, 1);
                Vec3 knock = arm.wrist().add(look.scale(1.0 * size));
                TertiaryFx.glowAt(pose, buffers, knock, 3.0F * burst + 0.4F, 0xFFFFFF, alpha * burst);
                TertiaryFx.glowAt(pose, buffers, knock, 4.5F * (1 - burst) + 0.8F, seam, alpha * burst * 0.7F);
                pose.pushPose();
                pose.translate(knock.x, knock.y, knock.z);
                pose.mulPose(TertiaryFx.camera());
                PrismaticFxHelper.renderRing(pose, buffers, 0.8F + 3.2F * (1 - burst), 1.0F + 3.4F * (1 - burst), 40, seam, alpha * burst);
                PrismaticFxHelper.renderRing(pose, buffers, 0.4F + 2.0F * (1 - burst), 0.55F + 2.1F * (1 - burst), 40, 0xFFFFFF, alpha * burst);
                pose.popPose();
                if (owner == mc.getCameraEntity() && shookFor != e.punchTick()) {
                    shookFor = e.punchTick();
                    PrismaticCameraShake.trigger(0.35F, 5);
                }
            }
        }

        // Back plate: a hexagon of hardlight that cracks as it takes hits and flashes when it catches one.
        VertexConsumer lightVc = TertiaryFx.light(buffers);
        int plate = e.plate();
        int sinceBlock = (int) (t - e.blockTick());
        boolean shattering = plate <= 0 && sinceBlock < 14;
        if (!firstPerson && (plate > 0 || shattering)) {
            Vec3 c = base.add(up.scale(2.75)).add(fwd.scale(-1.35 * size - 0.1));
            float flash = sinceBlock < 8 ? 1 - (t - e.blockTick()) / 8F : 0;
            float pa = alpha * (shattering ? 1 - sinceBlock / 14F : 1);
            plate(pose, buffers, glass, lightVc, c, right, up, fwd.scale(-1), 0.7 * size, plate, Mth.clamp(flash, 0, 1), shattering ? sinceBlock : -1, t, pa);
        }
    }

    private static int spectral(float phase) {
        float f = phase - (float) Math.floor(phase);
        float at = f * SPECTRUM.length;
        int i = (int) at % SPECTRUM.length;
        return TertiaryFx.mix(SPECTRUM[i], SPECTRUM[(i + 1) % SPECTRUM.length], at - (int) at);
    }

    /** Out fast, hold a beat, ease back. */
    private static float punchCurve(float p) {
        if (p < 0 || p > 1) return 0;
        float reach = (float) HardlightColossusEntity.REACH_TICKS / HardlightColossusEntity.PUNCH_TICKS;
        if (p < reach) return PrismaticFxHelper.easeOutCubic(p / reach);
        if (p < reach + 0.12F) return 1;
        float back = (p - reach - 0.12F) / (1 - reach - 0.12F);
        return 1 - back * back * (3 - 2 * back);
    }

    /** Snap into the guard, hold it, ease out. */
    private static float guardCurve(float since) {
        if (since < 0 || since > 18) return 0;
        if (since < 3) return PrismaticFxHelper.easeOutCubic(since / 3);
        if (since < 10) return 1;
        float back = (since - 10) / 8;
        return 1 - back * back * (3 - 2 * back);
    }

    /** Three slim crystal blades sweeping up and back from the shoulder, over a joint light. */
    private static void shoulder(PoseStack pose, MultiBufferSource buffers, VertexConsumer glass, VertexConsumer soft, Vec3 at, Vec3 out,
                                 Vec3 up, Vec3 fwd, float size, float t, int side, float alpha) {
        TertiaryFx.glowAt(pose, buffers, at, (float) (0.55 * size), CORE, alpha * 0.8F);
        TertiaryFx.glowAt(pose, buffers, at, (float) (0.22 * size), 0xFFFFFF, alpha);
        double[] len = {1.05, 0.8, 0.6};
        for (int k = 0; k < 3; k++) {
            double sway = Math.sin(t * 0.07 + k * 1.3 + side) * 0.04;
            Vec3 d = up.scale(0.95 - 0.25 * k).add(out.scale(0.35 + 0.3 * k)).add(fwd.scale(-0.45 - 0.1 * k + sway)).normalize();
            Vec3 from = at.add(out.scale(0.12 * size)).add(fwd.scale((0.08 - 0.1 * k) * size)).add(d.scale(0.12 * size));
            TertiaryFx.spindle(pose, glass, soft, from, from.add(d.scale(len[k] * size)), fwd, new double[]{0, 0.18, 0.55, 1},
                    new double[]{0.05 * size, 0.11 * size, 0.08 * size, 0.0}, 0.45, 6, LIT, SHADE, spectral(t * 0.04F + k * 0.15F + side * 0.4F),
                    alpha * 0.95F);
        }
    }

    /** The spectral sweep left behind a punching fist: the fist's own path over the last few ticks. */
    private static void trail(PoseStack pose, VertexConsumer soft, Frame frame, int side, float t, float size, float alpha) {
        int n = 7;
        Vec3[] pts = new Vec3[n];
        float[] ext = new float[n];
        for (int k = 0; k < n; k++) {
            Arm past = frame.arm(side, t - k * 0.6F);
            pts[k] = past.wrist().add(past.wrist().subtract(past.elbow()).normalize().scale(0.55 * size));
            ext[k] = past.ext();
        }
        for (int k = 0; k < n - 1; k++) {
            Vec3 a = pts[k], b = pts[k + 1];
            if (a.distanceToSqr(b) < 1.0E-4) continue;
            float f0 = 1 - k / (float) (n - 1), f1 = 1 - (k + 1) / (float) (n - 1);
            int c0 = spectral(t * 0.05F + k * 0.12F), c1 = spectral(t * 0.05F + (k + 1) * 0.12F);
            Vec3 d = b.subtract(a).normalize();
            Vec3 w = d.cross(frame.up()).lengthSqr() < 1.0E-4 ? d.cross(frame.right()) : d.cross(frame.up());
            w = w.normalize();
            Vec3 w2 = d.cross(w).normalize();
            for (Vec3 across : new Vec3[]{w, w2}) {
                Vec3 a0 = across.scale(0.55 * size * f0), a1 = across.scale(0.55 * size * f1);
                TertiaryFx.quad4(pose, soft, a.subtract(a0), a.add(a0), b.add(a1), b.subtract(a1), c0, c0, c1, c1,
                        alpha * 0.8F * f0 * ext[k], alpha * 0.8F * f0 * ext[k], alpha * 0.8F * f1 * ext[k + 1], alpha * 0.8F * f1 * ext[k + 1]);
            }
        }
    }

    /**
     * A hand at the wrist: a flat crystal palm, four slim three-jointed fingers and a thumb, every joint parted by a sliver
     * of light. The fingers curl from a loose hand at rest into a tight fist as a punch lands or the guard closes.
     */
    private static void hand(PoseStack pose, MultiBufferSource buffers, VertexConsumer glass, VertexConsumer soft, Vec3 wrist, Vec3 dir,
                             Vec3 side, float size, float clench, int seam, int core, float alpha) {
        Vec3 u = side.subtract(dir.scale(side.dot(dir))).normalize();
        Vec3 v = dir.cross(u).normalize();
        if (v.y < 0) v = v.scale(-1);
        double S = size;
        float curl = 0.45F + 0.55F * Mth.clamp(clench, 0, 1);
        TertiaryFx.glowAt(pose, buffers, wrist, (float) (0.32 * S), seam, alpha * 0.8F);
        Vec3 palm0 = wrist.add(dir.scale(0.1 * S));
        Vec3 palm1 = palm0.add(dir.scale(0.62 * S));
        TertiaryFx.spindle(pose, glass, soft, palm0, palm1, u, new double[]{0, 0.25, 0.75, 1},
                new double[]{0.13 * S, 0.27 * S, 0.3 * S, 0.24 * S}, 0.45, 6, LIT, SHADE, core, alpha);
        double[] lens = {0.36 * S, 0.27 * S, 0.21 * S};
        double[] rad = {0.065 * S, 0.058 * S, 0.05 * S};
        double gap = 0.035 * S;
        for (int k = 0; k < 4; k++) {
            double across = (k - 1.5) * 0.17 * S;
            Vec3 p = palm1.add(u.scale(across)).add(v.scale(0.02 * S)).add(dir.scale(gap));
            double angle = 0;
            double scale = k == 0 || k == 3 ? 0.88 : 1.0;
            for (int j = 0; j < 3; j++) {
                angle += curl * (j == 0 ? 1.0 : 1.3);
                Vec3 sd = dir.scale(Math.cos(angle)).add(v.scale(-Math.sin(angle)));
                Vec3 q = p.add(sd.scale(lens[j] * scale));
                TertiaryFx.spindle(pose, glass, null, p, q, u, new double[]{0, 0.2, 0.8, 1},
                        new double[]{rad[j] * 0.7, rad[j], rad[j] * 0.92, rad[j] * (j == 2 ? 0.3 : 0.7)}, 0.9, 6, LIT, SHADE, core, alpha);
                p = q.add(sd.scale(gap));
            }
            // a pin of light at each knuckle
            TertiaryFx.glowAt(pose, buffers, palm1.add(u.scale(across)).add(dir.scale(gap * 0.5)), (float) (0.1 * S), seam, alpha * 0.9F);
        }
        Vec3 inner = u.scale(-1);
        Vec3 t0 = palm0.add(dir.scale(0.22 * S)).add(inner.scale(0.26 * S)).add(v.scale(-0.04 * S));
        Vec3 t1d = dir.scale(0.7).add(inner.scale(0.6 - 0.9 * curl)).add(v.scale(-0.25 * curl)).normalize();
        Vec3 t1 = t0.add(t1d.scale(0.32 * S));
        Vec3 t2d = dir.scale(0.4).add(u.scale(0.9 * curl)).add(v.scale(-0.3)).normalize();
        Vec3 t2s = t1.add(t2d.scale(gap));
        Vec3 t2 = t2s.add(t2d.scale(0.24 * S));
        TertiaryFx.spindle(pose, glass, null, t0, t1, v, new double[]{0, 0.2, 0.8, 1},
                new double[]{0.05 * S, 0.075 * S, 0.07 * S, 0.05 * S}, 0.9, 6, LIT, SHADE, core, alpha);
        TertiaryFx.spindle(pose, glass, null, t2s, t2, v, new double[]{0, 0.2, 0.8, 1},
                new double[]{0.045 * S, 0.065 * S, 0.06 * S, 0.02 * S}, 0.9, 6, LIT, SHADE, core, alpha);
        Vec3 front = palm1.add(dir.scale(0.3 * S));
        TertiaryFx.glowAt(pose, buffers, front, (float) ((0.6F + 1.4F * clench) * S), seam, alpha * (0.15F + 0.5F * Mth.clamp(clench, 0, 1)));
    }

    private static void plate(PoseStack pose, MultiBufferSource buffers, VertexConsumer glass, VertexConsumer light, Vec3 c, Vec3 right, Vec3 up,
                              Vec3 out, double r, int hits, float flash, int shatter, float t, float alpha) {
        Vec3[] corner = new Vec3[6];
        for (int k = 0; k < 6; k++) {
            double a = k * Math.TAU / 6 + Math.PI / 6;
            corner[k] = right.scale(Math.cos(a) * r).add(up.scale(Math.sin(a) * r * 1.15));
        }
        int face = TertiaryFx.mix(SHADE, 0xFFFFFF, 0.25F + flash * 0.65F);
        for (int k = 0; k < 6; k++) {
            int j = (k + 1) % 6;
            Vec3 drift = Vec3.ZERO;
            float a = alpha;
            if (shatter >= 0) {
                // Each wedge flies off along its own direction and tumbles out of sight.
                Vec3 mid = corner[k].add(corner[j]).scale(0.5).normalize();
                drift = mid.scale(shatter * 0.12).add(out.scale(shatter * 0.05)).add(0, -shatter * shatter * 0.004, 0);
            }
            Vec3 p = c.add(drift);
            TertiaryFx.quad4(pose, glass, p, p.add(corner[k]), p.add(corner[j]), p, TertiaryFx.mix(face, 0xFFFFFF, 0.5F), face, face, TertiaryFx.mix(face, 0xFFFFFF, 0.5F), a * 0.32F, a * 0.2F, a * 0.2F, a * 0.32F);
            beam(pose, light, p.add(corner[k]), p.add(corner[j]), 0.022, EDGE, a * 0.8F);
            beam(pose, light, p, p.add(corner[k]), 0.015, SPECTRUM[k], a * 0.6F);
        }
        // Inner hex and core sigil.
        if (shatter < 0) {
            for (int k = 0; k < 6; k++) {
                beam(pose, light, c.add(corner[k].scale(0.55)), c.add(corner[(k + 1) % 6].scale(0.55)), 0.025, SPECTRUM[(k + (int) (t * 0.1F)) % 6], alpha * 0.8F);
            }
            TertiaryFx.glowAt(pose, buffers, c.add(out.scale(0.05)), (float) (r * (0.5 + flash * 1.6)), 0xFFFFFF, alpha * (0.2F + flash * 0.65F));
            // Cracks: one more jagged line for every hit the plate has taken.
            int total = Math.max(hits, 0);
            int cracks = Math.max(0, 6 - total);
            for (int k = 0; k < cracks; k++) {
                double a0 = k * 2.1 + 0.4;
                Vec3 p0 = right.scale(Math.cos(a0) * r * 0.15).add(up.scale(Math.sin(a0) * r * 0.15));
                Vec3 p1 = right.scale(Math.cos(a0 + 0.35) * r * 0.55).add(up.scale(Math.sin(a0 + 0.35) * r * 0.55));
                Vec3 p2 = right.scale(Math.cos(a0 - 0.2) * r * 0.9).add(up.scale(Math.sin(a0 - 0.2) * r * 0.95));
                beam(pose, light, c.add(p0), c.add(p1), 0.018, 0xFFFFFF, alpha);
                beam(pose, light, c.add(p1), c.add(p2), 0.014, 0xFFFFFF, alpha * 0.8F);
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(HardlightColossusEntity entity) {
        return TertiaryFx.WHITE;
    }
}
