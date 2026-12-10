package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.spell.ArcForkEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the forked arc as one camera-facing pixel strip stretched from the kill to the struck mob. The strip has three
 * frames that swap every tick (cyan, violet, pink), each drawn in three tinted layers like the pixel spell rings.
 */
public class ArcForkRenderer extends EntityRenderer<ArcForkEntity> {
    private static final ResourceLocation[] LAYERS = {
            PrismaticAnomalyMod.id("textures/entity/arc_fork/bolt_hi.png"),
            PrismaticAnomalyMod.id("textures/entity/arc_fork/bolt_mid.png"),
            PrismaticAnomalyMod.id("textures/entity/arc_fork/bolt_lo.png")
    };
    private static final int FRAMES = 3;
    private static final int[] FRAME_RGB = {0x2BC8F0, 0xA050F0, 0xF060B0};

    public ArcForkRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ArcForkEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float dx = entity.getDx(), dy = entity.getDy(), dz = entity.getDz();
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-3F) return;
        Vec3 origin = entity.getPosition(partialTick);
        Vec3 mid = origin.add(dx * 0.5, dy * 0.5, dz * 0.5);
        Vec3 toCam = this.entityRenderDispatcher.camera.getPosition().subtract(mid);
        Vec3 dir = new Vec3(dx / len, dy / len, dz / len);
        Vec3 side = dir.cross(toCam);
        if (side.lengthSqr() < 1.0E-6) side = dir.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-6) side = new Vec3(1, 0, 0);
        // Keep the drawn 8 by 32 pixel shape: the strip is a quarter as wide as it is long.
        float half = Mth.clamp(len * 0.25F, 0.35F, 1.0F) * 0.5F;
        side = side.normalize().scale(half);

        int frame = Math.floorMod(entity.tickCount, FRAMES);
        float v0 = (float) frame / FRAMES, v1 = (float) (frame + 1) / FRAMES;
        int rgb = FRAME_RGB[frame];
        float r = ((rgb >> 16) & 0xFF) / 255.0F, g = ((rgb >> 8) & 0xFF) / 255.0F, b = (rgb & 0xFF) / 255.0F;
        float[][] colours = {
                {r + (1 - r) * 0.85F, g + (1 - g) * 0.85F, b + (1 - b) * 0.85F},
                {r + (1 - r) * 0.3F, g + (1 - g) * 0.3F, b + (1 - b) * 0.3F},
                {r * 0.75F, g * 0.75F, b * 0.75F}
        };
        PoseStack.Pose pose = poseStack.last();
        float sx = (float) side.x, sy = (float) side.y, sz = (float) side.z;
        for (int layer = 0; layer < LAYERS.length; layer++) {
            VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(LAYERS[layer]));
            float[] c = colours[layer];
            vertex(vc, pose, -sx, -sy, -sz, 0.0F, v0, c);
            vertex(vc, pose, sx, sy, sz, 1.0F, v0, c);
            vertex(vc, pose, dx + sx, dy + sy, dz + sz, 1.0F, v1, c);
            vertex(vc, pose, dx - sx, dy - sy, dz - sz, 0.0F, v1, c);
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v, float[] c) {
        vc.addVertex(pose, x, y, z).setColor(c[0], c[1], c[2], 1.0F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(ArcForkEntity entity) {
        return LAYERS[0];
    }
}
