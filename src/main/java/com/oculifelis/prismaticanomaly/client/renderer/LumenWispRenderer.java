package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.model.LumenWispModel;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import com.oculifelis.prismaticanomaly.entity.mob.LumenWispEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * The Lumen Wisp: a small cut core with three sparks circling it, inside a see-through flame of light. The flame is a
 * camera-facing ribbon with a 16-frame strip (12 x 18 pixels a frame), drawn see-through, then its white heart drawn
 * additive on top.
 */
public class LumenWispRenderer extends EntityRenderer<LumenWispEntity> {
    private static final ResourceLocation TEXTURE = PrismaticAnomalyMod.id("textures/entity/lumen_wisp.png");
    private static final ResourceLocation GLOW = PrismaticAnomalyMod.id("textures/entity/lumen_wisp_glow.png");
    private static final ResourceLocation FLAME = PrismaticAnomalyMod.id("textures/entity/lumen_wisp_flame.png");
    private static final ResourceLocation FLAME_CORE = PrismaticAnomalyMod.id("textures/entity/lumen_wisp_flame_core.png");
    private static final int FRAMES = 16;
    private static final float FLAME_W = 12 / 16.0F;
    private static final float FLAME_H = 18 / 16.0F;
    /** The flame's root sits this many pixels below the core's centre. */
    private static final float FLAME_DROP = 5.0F;

    private final LumenWispModel model = new LumenWispModel();

    public LumenWispRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(LumenWispEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float ticks = entity.tickCount + partialTick;
        float phase = (entity.getId() * 0.37F) % Mth.TWO_PI;
        model.pose(ticks / 20.0F, phase);

        poseStack.pushPose();
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        model.render(poseStack, buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE)), LightTexture.FULL_BRIGHT, 0xFFFFFFFF);
        model.render(poseStack, buffer.getBuffer(PrismaticRenderTypes.additiveGlow(GLOW)), LightTexture.FULL_BRIGHT, 0x59FFFFFF);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.0F, (model.bodyHeight() - FLAME_DROP) / 16.0F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-this.entityRenderDispatcher.camera.getYRot()));
        int frame = ((int) ticks + (entity.getId() & (FRAMES - 1))) & (FRAMES - 1);
        ribbon(poseStack, buffer.getBuffer(PrismaticRenderTypes.translucentGlow(FLAME)), frame, 0xFFFFFFFF);
        ribbon(poseStack, buffer.getBuffer(PrismaticRenderTypes.additiveGlow(FLAME_CORE)), frame, 0xFFFFFFFF);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** One flame frame on a quad standing on the pose origin; texture row 0 is the tip. */
    private static void ribbon(PoseStack poseStack, VertexConsumer vc, int frame, int argb) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES;
        float x = FLAME_W / 2;
        vertex(vc, m, pose, -x, 0, u0, 1, argb);
        vertex(vc, m, pose, x, 0, u1, 1, argb);
        vertex(vc, m, pose, x, FLAME_H, u1, 0, argb);
        vertex(vc, m, pose, -x, FLAME_H, u0, 0, argb);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, PoseStack.Pose pose, float x, float y, float u, float v, int argb) {
        vc.addVertex(m, x, y, 0).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    }

    @Override
    public ResourceLocation getTextureLocation(LumenWispEntity entity) {
        return TEXTURE;
    }
}
