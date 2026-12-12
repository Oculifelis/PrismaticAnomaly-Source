package com.oculifelis.prismaticanomaly.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerSpearMixin {
    @WrapOperation(method = {"aiStep", "canStartSprinting"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"), require = 3)
    private boolean prismaticAnomaly$allowSpearChargeMovement(LocalPlayer player, Operation<Boolean> original) {
        return original.call(player) && (player.isShiftKeyDown() || !ModItems.REFRACTED_SPEAR.isBound()
                || !player.getUseItem().is(ModItems.REFRACTED_SPEAR.get()));
    }
}
