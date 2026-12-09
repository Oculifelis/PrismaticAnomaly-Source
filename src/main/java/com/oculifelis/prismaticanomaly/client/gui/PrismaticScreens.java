package com.oculifelis.prismaticanomaly.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

/** Client-only entry point, called from item code only when the level is client side. */
public final class PrismaticScreens {
    public static void openUnlock(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new PrismaticUnlockScreen(
                Component.translatable("ui.prismatic_anomaly.unlock_title"), hand));
    }

    private PrismaticScreens() {}
}
