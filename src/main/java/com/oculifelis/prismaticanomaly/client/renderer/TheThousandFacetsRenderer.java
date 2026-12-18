package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.model.KitModel;
import com.oculifelis.prismaticanomaly.datamap.FacetsFightData;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossEntity;
import com.oculifelis.prismaticanomaly.entity.boss.TheThousandFacetsEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Thousand Facets, drawn from three cut-glass models: the small swarm (phase 1), the storm (phase 2) and the giant
 * (phase 3). Every blade is its own part, so the changes of form move blades one by one: for the storm the blades fall
 * out of the sky one after another and land in their bands; for the giant the storm's blades fold in on the heart while
 * the giant's blades fly in from a sphere round it, feet first. On top: the heart's glow, a column of light from the
 * heart into the sky, coloured light on the ground, glints in the glass, attack warnings and the death.
 */
public class TheThousandFacetsRenderer extends EntityRenderer<TheThousandFacetsEntity> {
    static final String SMALL = "the_thousand_facets_small", STORM = "the_thousand_facets_storm", GIANT = "the_thousand_facets_giant";
    /** Heart of each model above its own ground, blocks (the kit's heart joints). */
    private static final float SMALL_HEART = 26 / 16F, STORM_HEART = 104 / 16F, GIANT_HEART = 72 / 16F;
    /** Heart of each model in model space (pixels, y down from the root). */
    private static final Vector3f SMALL_HC = new Vector3f(0, 24 - 26, 0), STORM_HC = new Vector3f(0, 24 - 104, 0),
            GIANT_HC = new Vector3f(0, 24 - 72, -2);

    public TheThousandFacetsRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.4F;
    }

    private static ResourceLocation tex(String name) {
        return PrismaticAnomalyMod.id("textures/entity/" + name + ".png");
    }

    private static ResourceLocation glowTex(String name) {
        return PrismaticAnomalyMod.id("textures/entity/" + name + "_glow.png");
    }

    @Override
    public ResourceLocation getTextureLocation(TheThousandFacetsEntity entity) {
        return tex(SMALL);
    }

    @Override
    public boolean shouldRender(TheThousandFacetsEntity entity, Frustum frustum, double x, double y, double z) {
        // the storm and giant reach far past the hit box, and the light column runs up into the sky
        return entity.distanceToSqr(x, y, z) < 192 * 192 && frustum.isVisible(entity.getBoundingBox().inflate(10, 40, 10));
    }

    @Override
    public void render(TheThousandFacetsEntity entity, float entityYaw, float pt, PoseStack pose, MultiBufferSource buffers,
                       int packedLight) {
        com.oculifelis.prismaticanomaly.client.FacetsProfiler.bossBegin();
        try {
            renderBoss(entity, entityYaw, pt, pose, buffers, packedLight);
        } finally {
            com.oculifelis.prismaticanomaly.client.FacetsProfiler.bossEnd();
        }
    }

    private void renderBoss(TheThousandFacetsEntity entity, float entityYaw, float pt, PoseStack pose, MultiBufferSource buffers,
                            int packedLight) {
        float t = entity.tickCount + pt;
        Vec3 heart = entity.heartPosition().subtract(entity.position());
        float yaw = Mth.rotLerp(pt, entity.yBodyRotO, entity.yBodyRot);
        if (entity.isDeadOrDying()) {
            renderDeath(entity, pt, pose, buffers, heart, yaw);
            return;
        }
        int phase = entity.getPhase();
        float reform = entity.isReforming() ? entity.reformProgress(pt) : 1.0F;
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        int light = LightTexture.pack(Math.max(11, LightTexture.block(packedLight)), LightTexture.sky(packedLight));
        float sec = t / 20.0F + entity.getId() * 0.37F;

        if (phase == 1) {
            float summon = entity.isSummoning() ? entity.summonProgress(pt) : 1.0F;
            drawSmall(entity, pose, buffers, light, overlay, sec, yaw, heart, 1.0F, summon, pt);
        } else if (phase == 2) {
            if (reform < 1) {
                // the small form swells and comes apart as the sky's crystals land
                float fade = 1 - PrismaticFxHelper.clamp01(reform / 0.6F);
                if (fade > 0) drawSmall(entity, pose, buffers, light, overlay, sec, yaw, heart, fade, 1.0F, pt);
            }
            drawStorm(entity, pose, buffers, light, overlay, sec, yaw, heart, reform, 0.0F, pt);
        } else {
            if (reform < 1) {
                float fold = PrismaticFxHelper.clamp01(reform / 0.55F);
                if (fold < 1) drawStorm(entity, pose, buffers, light, overlay, sec, yaw, heart, 1.0F, fold, pt);
            }
            drawGiant(entity, pose, buffers, light, overlay, sec, yaw, heart, reform, pt);
        }
        renderHeartGlow(entity, t, pose, buffers, heart);
        renderSkyColumn(entity, t, pt, pose, buffers, heart, reform);
        renderGroundLight(entity, t, pose, buffers, heart);
        renderGlints(entity, t, pose, buffers, heart);
        renderTelegraphs(entity, pt, pose, buffers, entity.getPosition(pt), yaw);
        super.render(entity, entityYaw, pt, pose, buffers, packedLight);
    }

    // ---------------------------------------------------------------- shared

    /** Pose into a model's space with its heart at the given height above the boss's feet. */
    private static void enterModel(PoseStack pose, float yaw, float lift) {
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.translate(0, lift, 0);
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0, -1.501F, 0);
    }

    /** A point relative to the boss's feet (world axes, blocks) in a model's space (pixels). */
    private static Vector3f toModel(Vec3 local, float yaw, float lift) {
        double a = Math.toRadians(180.0F - yaw);
        // undo the turn about y
        double x = local.x * Math.cos(a) - local.z * Math.sin(a);
        double z = local.x * Math.sin(a) + local.z * Math.cos(a);
        double y = local.y - lift;
        return new Vector3f((float) (-x * 16), (float) ((-y + 1.501) * 16), (float) (z * 16));
    }

    /** A model-space point (pixels) back to the boss's feet frame, before the turn: blocks. */
    private static Vec3 fromModel(Vector3f m, float lift) {
        return new Vec3(-m.x / 16.0, -(m.y / 16.0 - 1.501) + lift, m.z / 16.0);
    }

    private static void draw(KitModel model, String name, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex(name))), light, overlay, -1, KitModel.Layer.ALL);
        model.render(pose, buffers.getBuffer(RenderType.eyes(glowTex(name))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                -1, KitModel.Layer.LIT);
    }

    private static float hash(int i, int salt) {
        int h = i * 0x9E3779B1 + salt * 0x85EBCA77;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    private static float ease(float x) {
        x = PrismaticFxHelper.clamp01(x);
        return x * x * x * (x * (x * 6 - 15) + 10);
    }

    /** Every part with cubes except the heart gem may be moved one by one; joints carry no cubes. */
    private static KitModel prepared(String name) {
        KitModel m = KitModel.get(name);
        if (m != null && !m.displaceMarked()) {
            boolean[] mask = new boolean[m.size()];
            for (int i = 0; i < mask.length; i++) mask[i] = m.cubeCount(i) > 0 && !m.partName(i).startsWith("heart");
            m.markDisplaceable(mask);
        }
        return m;
    }

    /** Spread factor of the glass round the heart: wider while the heart is bared or the swarm grinds. */
    private static float openSpread(TheThousandFacetsEntity entity, float pt, float radiusPx) {
        float spread = 1.0F;
        if (entity.heartState() == 2) spread *= 1.45F;
        else if (entity.heartState() == 1) spread *= 1.25F;
        if (entity.attack() == TheThousandFacetsEntity.ORBIT) {
            float open = PrismaticFxHelper.clamp01(entity.attackAge(pt) / 10F);
            float radius = entity.getPhase() == 2 ? entity.fight().forms().stormOrbitRadius() : entity.fight().orbitGrind().radius();
            spread *= 1 + Math.max(0, radius * 16 / radiusPx - 1) * open;
        }
        return spread;
    }

    // ---------------------------------------------------------------- the three forms

    private void drawSmall(TheThousandFacetsEntity entity, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                           float sec, float yaw, Vec3 heart, float keep, float summon, float pt) {
        KitModel m = prepared(SMALL);
        if (m == null) return;
        m.reset();
        m.apply("idle", sec, 1);
        float spread = openSpread(entity, pt, 28);
        float in = ease(summon);
        float swell = 1 + (1 - keep) * 1.6F;
        if (keep < 1) {
            int heartPart = m.part("heart");
            if (heartPart >= 0) m.visible[heartPart] = keep > 0.5F;
        }
        m.displace((i, x, y, z, out) -> {
            float dx = x - SMALL_HC.x, dy = y - SMALL_HC.y, dz = z - SMALL_HC.z;
            float k = spread * swell - 1;
            if (in < 1) {
                // summoned: the blades sweep in from far out
                float far = (1 - ease((summon - hash(i, 3) * 0.4F) / 0.6F)) * (120 + 160 * hash(i, 4));
                float len = Math.max(1, (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
                out.set(dx / len * far, dy / len * far - far * 0.3F, dz / len * far);
            }
            out.add(dx * k, dy * k, dz * k);
            if (keep < 1) {
                // and blink out one by one as the storm lands
                if (hash(i, 9) > keep) out.add(0, 4000, 0);
            }
        });
        pose.pushPose();
        enterModel(pose, yaw, (float) heart.y - SMALL_HEART);
        draw(m, SMALL, pose, buffers, light, overlay);
        pose.popPose();
    }

    /**
     * call: 0..1 progress of the sky call (1 = landed). fold: 0..1 of the storm folding into the giant (1 = gone).
     */
    private void drawStorm(TheThousandFacetsEntity entity, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                           float sec, float yaw, Vec3 heart, float call, float fold, float pt) {
        KitModel m = prepared(STORM);
        if (m == null) return;
        m.reset();
        m.apply("idle", sec, 1);
        float lift = (float) heart.y - STORM_HEART;
        poseStormFists(entity, m, yaw, lift, pt);
        float spread = openSpread(entity, pt, 90);
        int heartPart = m.part("heart");
        if (heartPart >= 0 && call < 1) {
            float g = 0.3F + 0.7F * ease(call / 0.7F);
            m.sx[heartPart] *= g;
            m.sy[heartPart] *= g;
            m.sz[heartPart] *= g;
        }
        if (heartPart >= 0 && fold > 0) m.visible[heartPart] = fold < 0.5F;
        m.displace((i, x, y, z, out) -> {
            float dx = x - STORM_HC.x, dy = y - STORM_HC.y, dz = z - STORM_HC.z;
            float k = spread - 1;
            out.set(dx * k, dy * k, dz * k);
            if (call < 1) {
                // called down from the sky: each blade waits its turn up high, then drops into place
                float start = hash(i, 1) * 0.62F;
                float u = ease((call - start) / 0.34F);
                float high = (1 - u) * (560 + 260 * hash(i, 2));
                float side = (1 - u) * 90;
                out.add((hash(i, 5) - 0.5F) * 2 * side, -high, (hash(i, 6) - 0.5F) * 2 * side);
            }
            if (fold > 0) {
                // folding into the giant: pulled in on the heart, then gone
                float u = ease((fold - hash(i, 7) * 0.4F) / 0.6F);
                out.add(-dx * u, -dy * u, -dz * u);
                if (u > 0.92F) out.add(0, 4000, 0);
            }
        });
        pose.pushPose();
        enterModel(pose, yaw, lift);
        draw(m, STORM, pose, buffers, light, overlay);
        pose.popPose();
        if (call < 1) renderFallStreaks(entity, m, pose, buffers, yaw, lift, call);
    }

    /** Light trails above the blades that are still falling: one for every fifth blade in the air. */
    private void renderFallStreaks(TheThousandFacetsEntity entity, KitModel m, PoseStack pose, MultiBufferSource buffers,
                                   float yaw, float lift, float call) {
        var out = PrismaticLightGeometry.light(buffers);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        for (int i = 0; i < m.size(); i += 5) {
            float start = hash(i, 1) * 0.62F;
            float u = (call - start) / 0.34F;
            if (u <= 0.02F || u >= 1) continue;
            float e = ease(u);
            float high = (1 - e) * (560 + 260 * hash(i, 2)) / 16F;
            Vector3f rest = m.locate(i, new Vector3f()).mul(16);
            Vec3 at = fromModel(rest, lift).add(0, high, 0);
            float len = 2.5F + 5 * (1 - e);
            int color = i % 3 == 0 ? PrismaticPalette.ELECTRIC_CYAN : i % 3 == 1 ? PrismaticPalette.FESTIVAL_MAGENTA : 0xE8E0FF;
            PrismaticLightGeometry.beam(pose, out, at, at.add(0, len, 0), 0.07, color, 0.55F * (1 - e * 0.6F));
        }
        pose.popPose();
    }

    /** The storm's fists: held out at the sides, or raised over the target and brought down in a slam. */
    private static void poseStormFists(TheThousandFacetsEntity entity, KitModel m, float yaw, float lift, float pt) {
        if (entity.attack() != TheThousandFacetsEntity.FIST) return;
        int core = m.part("core"), root = m.part("root");
        int[] fists = {m.part("fist_l"), m.part("fist_r")};
        if (core < 0 || root < 0 || fists[0] < 0 || fists[1] < 0) return;
        FacetsFightData.Fist fist = entity.fight().facetFist();
        float age = entity.attackAge(pt);
        float rise = ease(age / 8F);
        float drop = PrismaticFxHelper.clamp01(age / fist.windupTicks());
        float fall = drop * drop * drop;
        Vec3 target = entity.attackPos().subtract(entity.getPosition(pt));
        double side = Math.toRadians(yaw);
        Vec3 across = new Vec3(Math.cos(side), 0, Math.sin(side));
        float cx = m.x[root] + m.x[core], cy = m.y[root] + m.y[core], cz = m.z[root] + m.z[core];
        for (int s = 0; s < 2; s++) {
            int f = fists[s];
            Vec3 aim = target.add(across.scale(s == 0 ? 1.3 : -1.3)).add(0, 7 * (1 - fall) + 1.0, 0);
            Vector3f to = toModel(aim, yaw, lift);
            float rx = m.restX(f), ry = m.restY(f), rz = m.restZ(f);
            m.x[f] = Mth.lerp(rise, m.x[f], to.x - cx);
            m.y[f] = Mth.lerp(rise, m.y[f], to.y - cy);
            m.z[f] = Mth.lerp(rise, m.z[f], to.z - cz);
            // knuckles down as it falls
            m.xRot[f] += 1.1F * rise;
            if (Float.isNaN(m.x[f])) {
                m.x[f] = rx;
                m.y[f] = ry;
                m.z[f] = rz;
            }
        }
    }

    private void drawGiant(TheThousandFacetsEntity entity, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                           float sec, float yaw, Vec3 heart, float form, float pt) {
        KitModel m = prepared(GIANT);
        if (m == null) return;
        m.reset();
        m.apply("idle", sec, 1);
        poseGiantAttack(entity, m, pt);
        float spread = entity.heartState() > 0 ? 1.0F : 0.0F;
        int cage = m.part("cage");
        if (cage >= 0 && spread > 0) {
            // the rib cage opens round the bared heart
            m.sx[cage] *= 1.25F;
            m.sz[cage] *= 1.25F;
        }
        if (form < 1) {
            int heartPart = m.part("heart");
            if (heartPart >= 0) m.visible[heartPart] = form > 0.45F;
            m.displace((i, x, y, z, out) -> {
                // feet first: low blades land early, the crest last
                float height = PrismaticFxHelper.clamp01((24 - y) / 260F);
                float start = 0.12F + height * 0.45F + hash(i, 11) * 0.12F;
                float u = ease((form - start) / 0.3F);
                if (u >= 1) return;
                // where it comes from: a point on the old storm's sphere round the chest
                float a = hash(i, 12) * 6.2832F, b = (hash(i, 13) - 0.5F) * 3.1416F;
                float r = 80 + 40 * hash(i, 14);
                float sx = GIANT_HC.x + r * Mth.cos(b) * Mth.cos(a);
                float sy = GIANT_HC.y - 70 + r * 0.8F * Mth.sin(b);
                float sz = GIANT_HC.z + r * Mth.cos(b) * Mth.sin(a);
                out.set((sx - x) * (1 - u), (sy - y) * (1 - u), (sz - z) * (1 - u));
            });
        }
        pose.pushPose();
        enterModel(pose, yaw, (float) heart.y - GIANT_HEART);
        draw(m, GIANT, pose, buffers, light, overlay);
        pose.popPose();
    }

    /** The giant's three moves on top of its idle: the overhead slam, the long sweep, arms raised to call the rain. */
    private static void poseGiantAttack(TheThousandFacetsEntity entity, KitModel m, float pt) {
        int attack = entity.attack();
        if (attack == TheThousandFacetsEntity.NONE) return;
        float age = entity.attackAge(pt);
        int armL = m.part("arm_l"), armR = m.part("arm_r"), chest = m.part("chest"), elbowL = m.part("arm_l_elbow"),
                elbowR = m.part("arm_r_elbow"), head = m.part("head");
        if (armL < 0 || armR < 0 || chest < 0) return;
        switch (attack) {
            case TheThousandFacetsEntity.POUND -> {
                float up = ease(age / 16F) * (1 - ease((age - 17) / 3F));
                float slam = ease((age - 17) / 3F) * (1 - ease((age - 26) / 10F));
                m.xRot[armL] += -2.5F * up + 0.55F * slam;
                m.xRot[armR] += -2.5F * up + 0.55F * slam;
                m.xRot[chest] += -0.22F * up + 0.35F * slam;
                if (elbowL >= 0) m.xRot[elbowL] += -0.4F * up;
                if (elbowR >= 0) m.xRot[elbowR] += -0.4F * up;
                if (head >= 0) m.xRot[head] += -0.2F * up;
            }
            case TheThousandFacetsEntity.SWEEP -> {
                FacetsFightData.Sweep sweep = entity.fight().sweep();
                float wind = ease(age / sweep.windupTicks());
                float strike = ease((age - sweep.windupTicks()) / 4F);
                float back = 1 - ease((age - sweep.windupTicks() - 6) / 8F);
                float turn = (0.9F * wind - 1.9F * strike) * (strike > 0 ? back : 1);
                m.yRot[chest] += turn;
                m.zRot[armR] += -1.1F * wind * (1 - strike) - 0.3F;
                m.xRot[armR] += -0.6F * wind;
                m.zRot[armL] += 0.4F * strike * back;
            }
            case TheThousandFacetsEntity.RAIN -> {
                FacetsFightData.Rain rain = entity.fight().shardRain();
                float up = ease(age / 12F) * (1 - ease((age - rain.warnTicks() - 40) / 12F));
                m.xRot[armL] += -2.9F * up;
                m.xRot[armR] += -2.9F * up;
                m.zRot[armL] += -0.35F * up;
                m.zRot[armR] += 0.35F * up;
                m.xRot[chest] += -0.18F * up;
                if (head >= 0) m.xRot[head] += -0.45F * up;
            }
            default -> { }
        }
    }

    // ---------------------------------------------------------------- light

    private void renderHeartGlow(TheThousandFacetsEntity entity, float t, PoseStack pose, MultiBufferSource buffers, Vec3 heart) {
        float pulse = 0.8F + 0.2F * (float) Math.sin(t * 0.4);
        float size = entity.getPhase() == 1 ? 1.0F : 2.2F;
        float open = entity.isHeartExposed() ? 1.0F : 0.45F;
        pose.pushPose();
        pose.translate(heart.x, heart.y, heart.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        PrismaticLightGeometry.glow(pose, buffers, size * 1.1F * pulse, PrismaticPalette.FESTIVAL_MAGENTA, 0.55F * open);
        PrismaticLightGeometry.glow(pose, buffers, size * 0.4F, 0xFFFFFF, 0.8F * open);
        pose.popPose();
    }

    /** A column of light from the heart up into the sky, much brighter while the sky is called down. */
    private void renderSkyColumn(TheThousandFacetsEntity entity, float t, float pt, PoseStack pose, MultiBufferSource buffers,
                                 Vec3 heart, float reform) {
        float on = entity.isSummoning() ? entity.summonProgress(pt) : 1.0F;
        float calling = entity.getPhase() == 2 && reform < 1 ? (float) Math.sin(Math.PI * reform) : 0.0F;
        float alpha = (0.22F + 0.08F * (float) Math.sin(t * 0.13)) * on + 0.55F * calling;
        if (alpha <= 0.01F) return;
        var out = PrismaticLightGeometry.light(buffers);
        Vec3 top = heart.add(0, 160, 0);
        float w = entity.getPhase() == 1 ? 0.18F : 0.4F;
        PrismaticLightGeometry.beam(pose, out, heart, top, w * (1 + calling * 2), 0xFFE8FF, alpha);
        PrismaticLightGeometry.beam(pose, out, heart, top, w * 3.2F * (1 + calling), PrismaticPalette.FESTIVAL_MAGENTA, alpha * 0.35F);
        PrismaticLightGeometry.beam(pose, out, heart, top, w * 6.5F, PrismaticPalette.NEON_VIOLET, alpha * 0.12F);
    }

    /** Coloured light thrown on the floor by the glass, turning slowly. */
    private void renderGroundLight(TheThousandFacetsEntity entity, float t, PoseStack pose, MultiBufferSource buffers, Vec3 heart) {
        int phase = entity.getPhase();
        float floor = (float) (TheThousandFacetsEntity.groundY(entity.level(), entity.getX(), entity.getY() + heart.y, entity.getZ())
                - entity.getY());
        float height = (float) heart.y - floor;
        if (height > 14) return;
        float reach = phase == 1 ? 3.0F : 8.0F;
        float fade = 1 - PrismaticFxHelper.clamp01((height - 6) / 8);
        var out = PrismaticLightGeometry.light(buffers);
        pose.pushPose();
        pose.translate(heart.x, floor + 0.04, heart.z);
        int[] colours = {PrismaticPalette.ELECTRIC_CYAN, PrismaticPalette.FESTIVAL_MAGENTA, PrismaticPalette.NEON_VIOLET, 0xFFD86B, 0x55FF9C};
        for (int k = 0; k < 5; k++) {
            double a = t * 0.012 * (k % 2 == 0 ? 1 : -1) + k * 1.2566;
            double r = reach * (0.35 + 0.18 * k);
            pose.pushPose();
            pose.translate(Math.cos(a) * r * 0.6, 0.005 * k, Math.sin(a) * r * 0.6);
            PrismaticLightGeometry.halo(pose, out, 0.0, reach * (0.22 + 0.05 * k), 0, 18, colours[k], 0.10F * fade);
            pose.popPose();
        }
        PrismaticLightGeometry.halo(pose, out, reach * 0.95, 0.12, 0.01, 64, 0xFFE8FF, 0.16F * fade);
        pose.popPose();
    }

    /** A handful of bright glints flashing on and off through the glass. */
    private void renderGlints(TheThousandFacetsEntity entity, float t, PoseStack pose, MultiBufferSource buffers, Vec3 heart) {
        int phase = entity.getPhase();
        float spread = phase == 1 ? 1.8F : 5.5F;
        int count = phase == 1 ? 5 : 14;
        for (int k = 0; k < count; k++) {
            float cycle = 9 + k % 5;
            int beat = (int) ((t + k * 3.1F) / cycle);
            float f = ((t + k * 3.1F) % cycle) / cycle;
            float flash = (float) Math.sin(Math.PI * PrismaticFxHelper.clamp01(f * 3));
            if (flash <= 0.01F) continue;
            int seed = entity.getId() * 131 + k * 977 + beat * 31;
            Vec3 at;
            if (phase >= 3) {
                at = new Vec3((hash(seed, 1) - 0.5) * 9, hash(seed, 2) * TheThousandFacetsEntity.GIANT_HEIGHT, (hash(seed, 3) - 0.5) * 5);
            } else {
                at = heart.add((hash(seed, 1) - 0.5) * 2 * spread, (hash(seed, 2) - 0.5) * 1.6 * spread, (hash(seed, 3) - 0.5) * 2 * spread);
            }
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.mulPose(Axis.ZP.rotationDegrees(45));
            int c = k % 3 == 0 ? 0xFFFFFF : k % 3 == 1 ? 0xC8F6FF : 0xFFD0F0;
            PrismaticLightGeometry.glow(pose, buffers, 0.35F + 0.5F * flash, c, 0.9F * flash);
            pose.popPose();
        }
    }

    // ---------------------------------------------------------------- warnings

    private void renderTelegraphs(TheThousandFacetsEntity entity, float pt, PoseStack pose, MultiBufferSource buffers, Vec3 origin,
                                  float yaw) {
        int attack = entity.attack();
        if (attack == TheThousandFacetsEntity.NONE) return;
        float age = entity.attackAge(pt);
        FacetsFightData fight = entity.fight();
        var out = PrismaticLightGeometry.light(buffers);
        switch (attack) {
            case TheThousandFacetsEntity.ORBIT -> {
                float open = PrismaticFxHelper.clamp01(age / 10F);
                float radius = entity.getPhase() == 2 ? fight.forms().stormOrbitRadius() : fight.orbitGrind().radius();
                Vec3 h = entity.heartPosition().subtract(origin);
                pose.pushPose();
                pose.translate(h.x, h.y, h.z);
                PrismaticLightGeometry.halo(pose, out, radius - 0.2, 0.14, 0.05, 72, PrismaticPalette.FESTIVAL_MAGENTA, 0.45F * open);
                pose.popPose();
            }
            case TheThousandFacetsEntity.FIST -> {
                FacetsFightData.Fist fist = fight.facetFist();
                if (age >= fist.windupTicks()) return;
                float drop = PrismaticFxHelper.clamp01(age / fist.windupTicks());
                float radius = entity.fistRadius();
                Vec3 target = entity.attackPos().subtract(origin);
                pose.pushPose();
                pose.translate(target.x, target.y + 0.05, target.z);
                PrismaticLightGeometry.halo(pose, out, radius - 0.12, 0.12, 0, 56, PrismaticPalette.FESTIVAL_MAGENTA, 0.35F + 0.5F * drop);
                PrismaticLightGeometry.halo(pose, out, radius * drop, 0.08, 0.01, 56, 0xFFFFFF, 0.5F);
                pose.popPose();
            }
            case TheThousandFacetsEntity.POUND -> {
                if (age >= 20) return;
                Vec3 slam = entity.poundPoint().subtract(origin);
                float radius = fight.forms().giantPoundRadius();
                float grow = PrismaticFxHelper.clamp01(age / 20F);
                pose.pushPose();
                pose.translate(slam.x, slam.y + 0.05, slam.z);
                PrismaticLightGeometry.halo(pose, out, radius - 0.4, 0.14, 0, 64, PrismaticPalette.FESTIVAL_MAGENTA, 0.3F + 0.5F * grow);
                PrismaticLightGeometry.halo(pose, out, (radius - 0.4) * grow, 0.1, 0.01, 64, 0xFFFFFF, 0.55F);
                pose.popPose();
            }
            case TheThousandFacetsEntity.RAIN -> {
                for (TheThousandFacetsEntity.RainStrike strike : entity.rainStrikes()) {
                    float left = strike.tick() - age;
                    if (left < -2) continue;
                    Vec3 at = strike.pos().subtract(origin);
                    pose.pushPose();
                    pose.translate(at.x, at.y + 0.05, at.z);
                    float warn = PrismaticFxHelper.clamp01(1 - left / fight.shardRain().warnTicks());
                    // The falling shard below switches render type, which ends the previous buffer; fetch it fresh.
                    PrismaticLightGeometry.halo(pose, PrismaticLightGeometry.light(buffers), TheThousandFacetsEntity.RAIN_RADIUS - 0.1, 0.1, 0, 32,
                            PrismaticPalette.ELECTRIC_CYAN, 0.25F + 0.55F * warn);
                    if (left < 10 && left > 0) {
                        float h = left / 10F;
                        FacetShardMesh.drawAt(pose, buffers, new Vec3(0, 14 * h * h + 0.4, 0), 1.3F, 0, 180,
                                PrismaticPalette.ELECTRIC_CYAN, 0.95F, LightTexture.FULL_BRIGHT);
                    }
                    pose.popPose();
                }
            }
            case TheThousandFacetsEntity.SWEEP -> {
                FacetsFightData.Sweep sweep = fight.sweep();
                if (age >= sweep.windupTicks()) return;
                Vec3 to = entity.attackPos().subtract(origin);
                double centre = Math.atan2(to.z, to.x);
                double half = Math.toRadians(sweep.arcDegrees() / 2);
                float grow = PrismaticFxHelper.clamp01(age / sweep.windupTicks());
                float reach = sweep.reach() + entity.getBbWidth() * 0.5F;
                int steps = 32;
                for (int s = 0; s < steps; s++) {
                    double a = centre - half + 2 * half * s / steps;
                    double b = centre - half + 2 * half * (s + 1) / steps;
                    PrismaticLightGeometry.quad(pose, out, PrismaticLightGeometry.polar(1.5, a, 0.05),
                            PrismaticLightGeometry.polar(reach, a, 0.05), PrismaticLightGeometry.polar(reach, b, 0.05),
                            PrismaticLightGeometry.polar(1.5, b, 0.05), PrismaticPalette.FESTIVAL_MAGENTA, 0.12F + 0.25F * grow);
                }
                pose.pushPose();
                PrismaticLightGeometry.halo(pose, out, reach * grow, 0.1, 0.06, 64, 0xFFFFFF, 0.25F);
                pose.popPose();
            }
            default -> { }
        }
    }

    // ---------------------------------------------------------------- death

    private void renderDeath(TheThousandFacetsEntity entity, float pt, PoseStack pose, MultiBufferSource buffers, Vec3 heart, float yaw) {
        float age = entity.deathTime + pt;
        int hold = PrismaticBossEntity.whitePointTick();
        float floor = (float) (TheThousandFacetsEntity.groundY(entity.level(), entity.getX(), entity.getY() + 0.5, entity.getZ())
                - entity.getY());
        float fade = 1 - PrismaticFxHelper.clamp01((age - 40) / 20F);
        if (age < 44) renderBodyCollapse(entity, age, pose, buffers, heart, yaw, floor);
        if (fade > 0) {
            // beat 1: everything that is not the heart falls as glass rain
            int phase = entity.getPhase();
            List<Vec3> pieces = pieces(phase, (float) heart.y);
            int count = Math.min(pieces.size(), Math.max(12, BossDeathRenderFx.budget(pieces.size())));
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
            float size = phase >= 3 ? 1.1F : phase == 2 ? 0.75F : 0.36F;
            for (int i = 0; i < count; i++) {
                Vec3 from = pieces.get(i);
                RandomSource random = RandomSource.create(entity.getId() * 17L + i);
                Vec3 velocity = new Vec3(random.nextGaussian() * 0.06, random.nextDouble() * 0.08, random.nextGaussian() * 0.06);
                Vec3 at = FacetShardMesh.fall(from, velocity, age, floor + 0.08F);
                float spin = age < 30 ? age * (6 + i % 7) : 30 * (6 + i % 7);
                FacetShardMesh.drawAt(pose, buffers, at, size, spin + i * 47, spin * 0.6F + i * 29, shardColor(i),
                        0.92F * fade, LightTexture.FULL_BRIGHT);
            }
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(heart.x, heart.y, heart.z);
        if (age >= hold) {
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            PrismaticLightGeometry.glow(pose, buffers, 0.74F, 0xFFE8FF, 0.74F);
            PrismaticLightGeometry.glow(pose, buffers, 0.21F, 0xFFFFFF, 1);
        } else {
            BossDeathRenderFx.buildup(pose, buffers, entity, age, 0.90F);
        }
        pose.popPose();
    }

    /**
     * Beat 1 of the death: the form itself comes apart. Every blade flies out from the heart a little and falls under
     * gravity to the floor, then the fallen glass winks out piece by piece; the small debris shards keep falling after.
     */
    private void renderBodyCollapse(TheThousandFacetsEntity entity, float age, PoseStack pose, MultiBufferSource buffers,
                                    Vec3 heart, float yaw, float floor) {
        int phase = entity.getPhase();
        String name = phase >= 3 ? GIANT : phase == 2 ? STORM : SMALL;
        KitModel m = prepared(name);
        if (m == null) return;
        float modelHeart = phase >= 3 ? GIANT_HEART : phase == 2 ? STORM_HEART : SMALL_HEART;
        Vector3f hc = phase >= 3 ? GIANT_HC : phase == 2 ? STORM_HC : SMALL_HC;
        float lift = (float) heart.y - modelHeart;
        float floorPx = (-(floor - lift) + 1.501F) * 16 - 1.5F;
        m.reset();
        int heartPart = m.part("heart");
        if (heartPart >= 0) m.visible[heartPart] = false;
        m.displace((i, x, y, z, out) -> {
            float dx = x - hc.x, dy = y - hc.y, dz = z - hc.z;
            float len = Math.max(1, (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
            float burst = (2.5F + 3.5F * hash(i, 21)) * Math.min(age, 10);
            float ox = dx / len * burst, oz = dz / len * burst;
            // gravity in model pixels (y points down): 0.04 blocks per tick squared, each blade a moment late
            float t = Math.max(0, age - hash(i, 22) * 8);
            float drop = 0.64F * t * t - dy / len * burst * 0.4F;
            float oy = Math.min(drop, floorPx - y);
            out.set(ox, oy, oz);
            // landed glass winks out, the last of it by the end of the beat
            if (oy >= floorPx - y - 0.01F && hash(i, 23) * 44 < age) out.add(0, 4000, 0);
        });
        int light = LightTexture.FULL_BRIGHT;
        pose.pushPose();
        enterModel(pose, yaw, lift);
        draw(m, name, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static int shardColor(int i) {
        return switch (i % 5) {
            case 0 -> PrismaticPalette.ELECTRIC_CYAN;
            case 1 -> PrismaticPalette.FESTIVAL_MAGENTA;
            case 2 -> PrismaticPalette.NEON_VIOLET;
            case 3 -> 0xE8F4FF;
            default -> PrismaticLightGeometry.SPECTRUM[i % 7];
        };
    }

    /** Rest places of some of the form's blades (blocks, the boss's frame before its turn): the glass rain's start points. */
    private static List<Vec3> pieces(int phase, float heartY) {
        String name = phase >= 3 ? GIANT : phase == 2 ? STORM : SMALL;
        float modelHeart = phase >= 3 ? GIANT_HEART : phase == 2 ? STORM_HEART : SMALL_HEART;
        List<Vec3> out = new ArrayList<>();
        KitModel m = KitModel.get(name);
        if (m == null) return out;
        m.reset();
        int step = Math.max(1, m.size() / 140);
        Vector3f v = new Vector3f();
        for (int i = 0; i < m.size(); i += step) {
            m.locate(i, v);
            out.add(fromModel(v.mul(16), heartY - modelHeart));
        }
        return out;
    }
}
