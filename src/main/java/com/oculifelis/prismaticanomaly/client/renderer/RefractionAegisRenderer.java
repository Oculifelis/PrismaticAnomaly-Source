package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionAegisEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/** Mirror wall: five tall flat panes of rainbow mirror glass that rise from the ground in a line. */
public class RefractionAegisRenderer extends EntityRenderer<RefractionAegisEntity> {
    private static final int PANES = 5;
    private static final float[] HEIGHT = {0.86F, 0.95F, 1.0F, 0.95F, 0.86F};

    public RefractionAegisRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(RefractionAegisEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(RefractionAegisEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float t = entity.tickCount + partialTick;
        int max = RefractionAegisEntity.MAX_TICKS;
        float fade = Math.max(0.0F, 1.0F - Math.max(0.0F, (t - (max - 12.0F)) / 12.0F));
        fade *= 0.45F + 0.55F * entity.getHealthFraction(); // the glass thins out as it takes hits
        float width = RefractionAegisEntity.WALL_WIDTH;
        float paneW = width / PANES;
        float hitAge = t - entity.getHitTick();
        float hit = hitAge >= 0.0F && hitAge < 12.0F ? 1.0F - hitAge / 12.0F : 0.0F;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));

        for (int i = 0; i < PANES; i++) {
            float rise = PrismaticFxHelper.easeOutBack((t - i * 1.5F) / 9.0F);
            if (rise <= 0.0F) continue;
            float h = RefractionAegisEntity.WALL_HEIGHT * HEIGHT[i];
            float x = -width * 0.5F + paneW * (i + 0.5F);
            int fill = GeoShapes.mix(PrismaticFxHelper.rainbowRgb(t * 0.01F + i * 0.17F), 0xEAF6FF, 0.45F);
            int rim = i == 2 ? PrismaticPalette.ASTRAL_GOLD : 0xFFFFFF;
            float glint = ((t * 0.022F + i * 0.13F) % 1.6F);
            float flash = hit * Math.max(0.0F, 1.0F - Math.abs(entity.getHitU() - x) / (paneW * 1.5F));
            poseStack.pushPose();
            poseStack.translate(x, -(1.0F - Math.min(1.0F, rise)) * h, 0.0);
            GeoShapes.pane(poseStack, buffer, paneW - 0.06F, h * Math.max(1.0F, rise), 0.12F, fill, rim, (0.9F + flash * 0.3F) * fade, glint);
            renderBands(poseStack, buffer, paneW - 0.06F, h, t, i, fade, flash);
            poseStack.popPose();
        }

        // Gold base line along the foot of the wall.
        poseStack.pushPose();
        VertexConsumer e = GeoShapes.glow(buffer);
        PoseStack.Pose pose = poseStack.last();
        GeoShapes.edge(e, pose, new Vector3f(-width * 0.55F, 0.04F, 0.0F), new Vector3f(width * 0.55F, 0.04F, 0.0F),
                new Vector3f(0, 0, 1), 0.18F, PrismaticPalette.ASTRAL_GOLD, GeoShapes.alpha(0.7F * fade));
        poseStack.popPose();

        // Ripple where the last projectile struck the mirror.
        if (hit > 0.0F) {
            float grow = 1.0F - hit;
            poseStack.pushPose();
            poseStack.translate(entity.getHitU(), entity.getHitV(), 0.09F);
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            PrismaticFxHelper.renderRing(poseStack, buffer, 0.2F + grow * 1.6F, 0.35F + grow * 1.9F, 24, 0xFFFFFF, hit * 0.9F);
            PrismaticFxHelper.renderRing(poseStack, buffer, 0.1F + grow * 0.9F, 0.2F + grow * 1.05F, 20, PrismaticFxHelper.rainbowRgb(t * 0.05F), hit * 0.8F);
            poseStack.popPose();
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            GeoShapes.billboard(poseStack, buffer, 0.6F + grow * 1.2F, 0xFFFFFF, hit * 0.85F);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    /** Thin rainbow bands drifting up both faces of a pane, so the glass reads as a prism mirror. */
    private void renderBands(PoseStack poseStack, MultiBufferSource buffer, float w, float h, float t, int pane, float fade, float flash) {
        VertexConsumer e = GeoShapes.glow(buffer);
        PoseStack.Pose pose = poseStack.last();
        float hw = w * 0.5F - 0.06F;
        for (int b = 0; b < 4; b++) {
            float y = ((t * 0.03F + b * 0.25F + pane * 0.07F) % 1.0F) * h;
            int col = PrismaticFxHelper.rainbowRgb(b * 0.25F + pane * 0.1F + t * 0.01F);
            int a = GeoShapes.alpha((0.35F + flash * 0.4F) * fade * (float) Math.sin(Math.PI * y / h));
            for (float z : new float[]{0.075F, -0.075F}) {
                GeoShapes.edge(e, pose, new Vector3f(-hw, y, z), new Vector3f(hw, y, z), new Vector3f(0, 1, 0), 0.045F, col, a);
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(RefractionAegisEntity entity) {
        return PrismaticShaders.GLOW_RING_TEXTURE;
    }
}
