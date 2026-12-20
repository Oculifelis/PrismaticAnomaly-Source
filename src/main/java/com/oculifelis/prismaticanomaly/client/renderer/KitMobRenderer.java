package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.model.KitModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws a mob from its kit model ({@code kit_models/<name>.json} with {@code textures/entity/<name>.png} and
 * {@code _glow.png}): idle and walk blended by speed, the head turned to where the mob looks, the vanilla death fall, the
 * skin and then the glowing layer. Subclasses add the mob's own clips in {@link #pose} and its light in {@link #effects}.
 */
public abstract class KitMobRenderer<T extends Mob> extends EntityRenderer<T> {
    protected final String model;
    protected final ResourceLocation texture, glow;
    /** Seconds of the walk clip per block walked. */
    private final float walkRate;
    private final Vector3f tmp = new Vector3f();

    protected KitMobRenderer(EntityRendererProvider.Context context, String model, float shadow, float walkRate) {
        super(context);
        this.model = model;
        this.texture = PrismaticAnomalyMod.id("textures/entity/" + model + ".png");
        this.glow = PrismaticAnomalyMod.id("textures/entity/" + model + "_glow.png");
        this.shadowRadius = shadow;
        this.walkRate = walkRate;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return textureOf(modelName(entity));
    }

    /** The kit model this mob is drawn with; a mob with several looks overrides this. */
    protected String modelName(T mob) {
        return model;
    }

    private final java.util.Map<String, ResourceLocation[]> skins = new java.util.HashMap<>();

    private ResourceLocation[] skin(String name) {
        return skins.computeIfAbsent(name, n -> new ResourceLocation[] {
                PrismaticAnomalyMod.id("textures/entity/" + n + ".png"), PrismaticAnomalyMod.id("textures/entity/" + n + "_glow.png")});
    }

    protected ResourceLocation textureOf(String name) {
        return name.equals(model) ? texture : skin(name)[0];
    }

    protected ResourceLocation glowOf(String name) {
        return name.equals(model) ? glow : skin(name)[1];
    }

    /** How far the head turns to where the mob looks, in degrees: a model with a hood, collar or halo close round the
     *  head turns it less so nothing passes through. */
    protected float headYawLimit() {
        return 40.0F;
    }

    protected float headPitchLimit() {
        return 25.0F;
    }

    /** Lay this mob's moves over idle and walk; return false to keep the head off the look direction. */
    protected abstract boolean pose(T mob, KitModel m, float pt);

    /** Light and effects after the model, with the pose stack at the mob's feet. */
    protected void effects(T mob, KitModel m, float body, float pt, PoseStack pose, MultiBufferSource buffers) {
    }

    @Override
    public void render(T mob, float entityYaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        String name = modelName(mob);
        KitModel m = KitModel.get(name);
        if (m == null) return;
        float t = (mob.tickCount + pt) / 20.0F + mob.getId() * 0.41F;
        float body = Mth.rotLerp(pt, mob.yBodyRotO, mob.yBodyRot);
        float head = Mth.rotLerp(pt, mob.yHeadRotO, mob.yHeadRot);
        float speed = mob.isAlive() ? Math.min(1.0F, mob.walkAnimation.speed(pt) * 1.6F) : 0.0F;

        m.reset();
        m.apply("idle", t, 1 - speed);
        m.apply("walk", mob.walkAnimation.position(pt) * walkRate, speed);
        boolean look = pose(mob, m, pt);
        int h = m.part("head");
        if (h >= 0 && look) {
            float yl = headYawLimit(), pl = headPitchLimit();
            m.yRot[h] += Mth.clamp(Mth.wrapDegrees(head - body), -yl, yl) * Mth.DEG_TO_RAD;
            m.xRot[h] += Mth.clamp(mob.getViewXRot(pt), -pl, pl) * Mth.DEG_TO_RAD;
        }

        boolean visible = !mob.isInvisible();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - body));
        if (mob.deathTime > 0) {
            float f = Mth.sqrt(Math.min(1.0F, (mob.deathTime + pt - 1.0F) / 20.0F * 1.6F));
            pose.mulPose(Axis.ZP.rotationDegrees(f * 90.0F));
        }
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0, -1.501F, 0);
        if (visible) {
            int overlay = LivingEntityRenderer.getOverlayCoords(mob, 0);
            m.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(textureOf(name))), light, overlay, -1, KitModel.Layer.ALL);
            m.render(pose, buffers.getBuffer(RenderType.eyes(glowOf(name))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1,
                    KitModel.Layer.GLOWING);
        }
        pose.popPose();
        if (visible && mob.deathTime == 0) effects(mob, m, body, pt, pose, buffers);
        super.render(mob, entityYaw, pt, pose, buffers, light);
    }

    /** Where a part of the posed model is, in blocks from the mob's feet, turned with the body (no death fall). */
    protected Vec3 at(KitModel m, String part, float body) {
        int i = m.part(part);
        if (i < 0) return Vec3.ZERO;
        m.locate(i, tmp);
        double x = -tmp.x(), y = 1.501 - tmp.y(), z = tmp.z();
        double a = Math.toRadians(180.0 - body);
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(x * c + z * s, y, -x * s + z * c);
    }

    /** A soft camera-facing glow at a point given in blocks from the feet. */
    protected void glowAt(Vec3 p, PoseStack pose, MultiBufferSource buffers, float radius, int color, float alpha) {
        pose.pushPose();
        pose.translate(p.x, p.y, p.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        PrismaticLightGeometry.glow(pose, buffers, radius, color, alpha);
        pose.popPose();
    }
}
