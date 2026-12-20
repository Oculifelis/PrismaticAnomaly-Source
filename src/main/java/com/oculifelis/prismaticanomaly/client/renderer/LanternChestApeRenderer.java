package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.model.KitModel;
import com.oculifelis.prismaticanomaly.entity.mob.LanternChestApeEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The lantern-chest ape from its kit model: idle and walk blended by speed, the backhand swipe on a melee hit, and the
 * grab and flash moves from the synced move. While the cage is open a cone of amber light pours out of the chest.
 */
public class LanternChestApeRenderer extends EntityRenderer<LanternChestApeEntity> {
    private static final String MODEL = "lantern_chest_ape";
    private static final ResourceLocation TEXTURE = PrismaticAnomalyMod.id("textures/entity/lantern_chest_ape.png");
    private static final ResourceLocation GLOW = PrismaticAnomalyMod.id("textures/entity/lantern_chest_ape_glow.png");
    private static final ResourceLocation TEXTURE_VIOLET = PrismaticAnomalyMod.id("textures/entity/lantern_chest_ape_violet.png");
    private static final ResourceLocation GLOW_VIOLET = PrismaticAnomalyMod.id("textures/entity/lantern_chest_ape_violet_glow.png");
    /** Height of the lantern's prism above the feet, in blocks. */
    private static final double LANTERN_Y = 2.37;
    private static final int AMBER = 0xFFB040, PALE_GOLD = 0xFFE6A6;

    public LanternChestApeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.75F;
    }

    @Override
    public ResourceLocation getTextureLocation(LanternChestApeEntity entity) {
        return violet() ? TEXTURE_VIOLET : TEXTURE;
    }

    /** The coat picked in the client config (both coats share the one model). */
    private static boolean violet() {
        return !com.oculifelis.prismaticanomaly.config.PrismaticClientConfig.SPEC.isLoaded()
                || com.oculifelis.prismaticanomaly.config.PrismaticClientConfig.LANTERN_CHEST_APE_COAT.get()
                == com.oculifelis.prismaticanomaly.config.PrismaticClientConfig.ApeCoat.VIOLET;
    }

    @Override
    public void render(LanternChestApeEntity ape, float entityYaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        KitModel m = KitModel.get(MODEL);
        if (m == null) return;
        float t = (ape.tickCount + pt) / 20.0F + ape.getId() * 0.41F;
        float body = Mth.rotLerp(pt, ape.yBodyRotO, ape.yBodyRot);
        float head = Mth.rotLerp(pt, ape.yHeadRotO, ape.yHeadRot);
        float speed = ape.isAlive() ? Math.min(1.0F, ape.walkAnimation.speed(pt) * 1.6F) : 0.0F;
        float walkPos = ape.walkAnimation.position(pt);

        m.reset();
        m.apply("idle", t, 1 - speed);
        // the walk clip runs with the legs, one loop every 1.6 s at a normal pace
        m.apply("walk", walkPos * 0.17F, speed);
        float flashOpen = 0;
        int move = ape.shownMove();
        if (move != 0) {
            float age = ape.shownAge(pt);
            if (move == LanternChestApeEntity.GRAB_MOVE && age < LanternChestApeEntity.GRAB_TICKS) {
                m.apply("grab", age / 20.0F, 1);
            } else {
                float fa = move == LanternChestApeEntity.GRAB_MOVE ? age - LanternChestApeEntity.GRAB_TICKS : age;
                m.apply("flash", fa / 20.0F, 1);
                flashOpen = Mth.clamp(fa / 7.0F, 0, 1) * (1 - Mth.clamp((fa - 20) / 8.0F, 0, 1));
            }
        } else {
            float strike = ape.meleeAge(pt);
            if (strike >= 0 && strike < ape.meleeLength()) m.apply("attack", strike / 20.0F, 1);
        }
        int h = m.part("head");
        if (h >= 0 && move == 0) {
            m.yRot[h] += Mth.clamp(Mth.wrapDegrees(head - body), -40, 40) * Mth.DEG_TO_RAD;
            m.xRot[h] += Mth.clamp(ape.getViewXRot(pt), -25, 25) * Mth.DEG_TO_RAD;
        }

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - body));
        if (ape.deathTime > 0) {
            float f = Mth.sqrt(Math.min(1.0F, (ape.deathTime + pt - 1.0F) / 20.0F * 1.6F));
            pose.mulPose(Axis.ZP.rotationDegrees(f * 90.0F));
        }
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0, -1.501F, 0);
        int overlay = LivingEntityRenderer.getOverlayCoords(ape, 0);
        boolean visible = !ape.isInvisible();
        if (visible) {
            boolean v = violet();
            m.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(v ? TEXTURE_VIOLET : TEXTURE)), light, overlay, -1, KitModel.Layer.ALL);
            m.render(pose, buffers.getBuffer(RenderType.eyes(v ? GLOW_VIOLET : GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1,
                    KitModel.Layer.GLOWING);
        }
        pose.popPose();

        if (visible && flashOpen > 0) renderCone(ape, body, pt, pose, buffers, flashOpen);
        if (visible && ape.isAlive()) renderChestGlow(ape, pt, pose, buffers, flashOpen);
        super.render(ape, entityYaw, pt, pose, buffers, light);
    }

    /** Soft amber light round the lantern, always lit a little, blazing while the cage is open. */
    private void renderChestGlow(LanternChestApeEntity ape, float pt, PoseStack pose, MultiBufferSource buffers, float open) {
        float t = ape.tickCount + pt;
        pose.pushPose();
        pose.translate(0, LANTERN_Y, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        float flicker = 0.85F + 0.15F * Mth.sin(t * 0.7F) * Mth.sin(t * 0.23F);
        PrismaticLightGeometry.glow(pose, buffers, (0.55F + 1.4F * open) * flicker, AMBER, 0.35F + 0.45F * open);
        PrismaticLightGeometry.glow(pose, buffers, 0.2F + 0.5F * open, PALE_GOLD, 0.6F + 0.4F * open);
        pose.popPose();
    }

    /** The cone of light out of the open cage: rays fanning forward to the flash's reach. */
    private void renderCone(LanternChestApeEntity ape, float body, float pt, PoseStack pose, MultiBufferSource buffers, float open) {
        var out = PrismaticLightGeometry.light(buffers);
        double yaw = Math.toRadians(body);
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 side = new Vec3(fwd.z, 0, -fwd.x);
        Vec3 chest = new Vec3(0, LANTERN_Y, 0).add(fwd.scale(0.5));
        double reach = LanternChestApeEntity.FLASH_RANGE * (0.35 + 0.65 * open);
        double spread = Math.tan(Math.toRadians(LanternChestApeEntity.FLASH_HALF_ANGLE));
        float t = ape.tickCount + pt;
        for (int i = 0; i < 9; i++) {
            double a = (i / 8.0 - 0.5) * 2 * spread;
            double tilt = Math.sin(i * 2.3 + t * 0.05) * 0.25;
            Vec3 end = chest.add(fwd.scale(reach)).add(side.scale(a * reach)).add(0, tilt * reach * 0.5 - 0.4, 0);
            float w = (float) (0.18 + 0.1 * Math.sin(i * 1.7 + t * 0.3));
            PrismaticLightGeometry.beam(pose, out, chest, end, w, i % 2 == 0 ? AMBER : PALE_GOLD, 0.30F * open);
        }
        PrismaticLightGeometry.beam(pose, out, chest, chest.add(fwd.scale(reach * 0.8)), 0.9, AMBER, 0.12F * open);
    }
}
