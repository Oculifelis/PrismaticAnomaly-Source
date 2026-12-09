package com.oculifelis.prismaticanomaly.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/**
 * Facet Shell: a slowly turning faceted bubble of spectrum glass with a scan ring sweeping up and down it.
 * Drawn from the review look "B Facet Shell" of the holographic armor round; kept as a ready-made effect for later
 * spells and other addons. Call it with the pose stack at the wearer's feet.
 */
public final class FacetShellFx {
    /** The reviewed size: a 1.25-block bubble centred one block above the feet. */
    public static void render(PoseStack ps, MultiBufferSource buf, float time) {
        render(ps, buf, time, 1.25F, 1.0F, 1.0F);
    }

    /**
     * @param radius bubble radius in blocks
     * @param centreY height of the bubble centre above the pose origin
     * @param alpha  overall strength, 1 for the reviewed look
     */
    public static void render(PoseStack ps, MultiBufferSource buf, float time, float radius, float centreY, float alpha) {
        ps.pushPose();
        ps.translate(0.0, centreY, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(time * 0.8F));
        int rgb = PrismaticFxHelper.rainbowRgb(time * 0.004F);
        PrismaticFxHelper.renderGeodesicSphere(ps, buf, radius, 6, 10, rgb, 0.14F * alpha);
        PrismaticFxHelper.renderGeodesicSphere(ps, buf, radius * 0.944F, 6, 10,
                PrismaticFxHelper.rainbowRgb(time * 0.004F + 0.5F), 0.06F * alpha);
        float sweep = Mth.sin(time * 0.08F) * radius * 0.8F;
        ps.translate(0.0, sweep, 0.0);
        float rr = Mth.sqrt(Math.max(0.05F, radius * radius - sweep * sweep));
        PrismaticFxHelper.renderRing(ps, buf, rr * 0.92F, rr, 32, PrismaticFxHelper.rainbowRgb(time * 0.01F), 0.45F * alpha);
        ps.popPose();
    }

    private FacetShellFx() {}
}
