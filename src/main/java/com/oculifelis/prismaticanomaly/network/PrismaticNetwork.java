package com.oculifelis.prismaticanomaly.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class PrismaticNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(LearnPrismaticSpellPayload.TYPE, LearnPrismaticSpellPayload.STREAM_CODEC, LearnPrismaticSpellPayload::handle);
        registrar.playToClient(HardlightSkinStatePayload.TYPE, HardlightSkinStatePayload.STREAM_CODEC, HardlightSkinStatePayload::handle);
    }

    private PrismaticNetwork() {}
}
