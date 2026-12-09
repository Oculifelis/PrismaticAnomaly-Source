package com.oculifelis.prismaticanomaly.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.oculifelis.prismaticanomaly.client.gui.PrismaticBossBars;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The vanilla overlay stops adding bars once they reach a third of the screen. The themed bars are taller, so while one
 * is up the stack may reach half the screen instead; otherwise a second boss bar would never show.
 */
@Mixin(BossHealthOverlay.class)
abstract class BossHealthOverlayMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void prismaticAnomaly$startStack(GuiGraphics g, CallbackInfo ci) {
        PrismaticBossBars.startStack();
    }

    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;guiHeight()I"))
    private int prismaticAnomaly$tallerStack(int height) {
        return PrismaticBossBars.themedInStack() ? height * 3 / 2 : height;
    }
}
