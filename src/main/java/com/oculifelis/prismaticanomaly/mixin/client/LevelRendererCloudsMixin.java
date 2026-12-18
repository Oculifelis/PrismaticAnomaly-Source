package com.oculifelis.prismaticanomaly.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.client.FacetsSky;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Thousand Facets' glass dome is the sky: clouds fade out under it and fade back in after. */
@Mixin(LevelRenderer.class)
public class LevelRendererCloudsMixin {
    private boolean prismaticAnomaly$cloudsFaded;

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void prismaticAnomaly$fadeClouds(PoseStack pose, Matrix4f view, Matrix4f projection, float partialTick,
                                             double camX, double camY, double camZ, CallbackInfo ci) {
        prismaticAnomaly$cloudsFaded = false;
        float keep = FacetsSky.cloudFactor(partialTick);
        if (keep <= 0.01F) {
            ci.cancel();
        } else if (keep < 0.999F) {
            float[] c = RenderSystem.getShaderColor();
            RenderSystem.setShaderColor(c[0], c[1], c[2], c[3] * keep);
            prismaticAnomaly$cloudsFaded = true;
        }
    }

    @Inject(method = "renderClouds", at = @At("RETURN"))
    private void prismaticAnomaly$restoreClouds(PoseStack pose, Matrix4f view, Matrix4f projection, float partialTick,
                                                double camX, double camY, double camZ, CallbackInfo ci) {
        if (prismaticAnomaly$cloudsFaded) RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        prismaticAnomaly$cloudsFaded = false;
    }
}
