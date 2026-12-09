package com.oculifelis.prismaticanomaly.network;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.effect.HardlightSkinEffect;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Tells clients when an entity's Hardlight Skin breaks or grows back, so the shell is drawn only while it holds. */
public record HardlightSkinStatePayload(int entityId, boolean intact) implements CustomPacketPayload {
    public static final Type<HardlightSkinStatePayload> TYPE = new Type<>(PrismaticAnomalyMod.id("hardlight_skin_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HardlightSkinStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HardlightSkinStatePayload::entityId,
            ByteBufCodecs.BOOL, HardlightSkinStatePayload::intact,
            HardlightSkinStatePayload::new);

    public static void handle(HardlightSkinStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (payload.intact()) HardlightSkinEffect.BROKEN_CLIENT.remove(payload.entityId());
            else HardlightSkinEffect.BROKEN_CLIENT.add(payload.entityId());
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
