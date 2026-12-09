package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticRiftEntity;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * The rift over the invasion: a slowly turning singularity eye inside a wide rift disk, three gold torus rings that
 * tumble on their own axes, and forked lightning dropping from the rim toward the ground. Later waves widen it.
 * It opens as a tear across the sky that swells into the disk.
 */
public class PrismaticRiftRenderer extends EntityRenderer<PrismaticRiftEntity> {
    private static final int[] PALETTE = {PrismaticPalette.NEON_VIOLET, PrismaticPalette.FESTIVAL_MAGENTA,
            PrismaticPalette.ELECTRIC_CYAN, PrismaticPalette.ASTRAL_GOLD};

    public PrismaticRiftRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PrismaticRiftEntity e, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buf, int light) {
        float t = e.tickCount + partialTick;
        float grow = PrismaticFxHelper.easeOutCubic(t / 80.0F);
        float fade = 1.0F - e.fadeOut(partialTick);
        float a = grow * fade;
        int wave = Math.min(e.getWave(), 4);
        float size = (9.0F + 2.5F * wave) * (0.35F + 0.65F * grow) * (0.4F + 0.6F * fade);

        // the opening: a tear splits across the sky first and swells into the disk, then gives way to it
        if (t < 120.0F) {
            float slit = PrismaticFxHelper.easeOutCubic(t / 30.0F);
            float widen = PrismaticFxHelper.easeOutCubic((t - 20.0F) / 60.0F);
            float handOver = 1.0F - PrismaticFxHelper.clamp01((t - 80.0F) / 40.0F);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(35.0F + t * 0.2F));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            RiftTearFx.render(pose, buf, t, (9.0F + 2.5F * wave) * 3.2F * slit, PrismaticFxHelper.clamp01(widen),
                    0.0F, Math.min(1.0F, t / 4.0F) * handOver * fade);
            pose.popPose();
        }

        if (a <= 0.01F) {
            return;
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(t * 0.6F));
        PrismaticRiftRenderHelper.renderHorizontalRift(pose, buf, size * 1.6F, PrismaticPalette.NEON_VIOLET, 0.85F * a);
        pose.translate(0.0F, -0.05F, 0.0F);
        PrismaticFxHelper.renderSingularityDisk(pose, buf, size * 0.75F, PrismaticPalette.FESTIVAL_MAGENTA, a);
        pose.popPose();

        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(t * (0.8F + 0.5F * i) * (i % 2 == 0 ? 1 : -1) + i * 60.0F));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F + 25.0F * (float) Math.sin(t * 0.012F + i * 2.1F)));
            PrismaticFxHelper.render3DTorusRing(pose, buf, size * (0.9F + 0.28F * i), 0.32F + 0.08F * i, 48, 8,
                    PrismaticPalette.ASTRAL_GOLD, 0.9F * a);
            pose.popPose();
        }

        int bolts = 3 + wave;
        int seed = e.tickCount / 3;
        for (int i = 0; i < bolts; i++) {
            if ((seed + i * 7) % 5 > 2) {
                continue;
            }
            double ang = i * (Math.PI * 2 / bolts) + t * 0.01;
            float r0 = size * 0.85F;
            float x0 = (float) Math.cos(ang) * r0, z0 = (float) Math.sin(ang) * r0;
            PrismaticFxHelper.renderLightningBolt(pose, buf, x0, -0.5F, z0, x0 * 1.6F,
                    -PrismaticRiftEntity.HEIGHT_ABOVE + 2.0F, z0 * 1.6F, 12, 1.6F, 0.18F,
                    seed * 31 + i * 17, PALETTE[(i + seed) % PALETTE.length], 0.9F * a);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(PrismaticRiftEntity e) {
        return PrismaticShaders.FALLBACK_TEXTURE;
    }
}
