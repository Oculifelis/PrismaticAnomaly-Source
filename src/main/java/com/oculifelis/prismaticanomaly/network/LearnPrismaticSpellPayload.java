package com.oculifelis.prismaticanomaly.network;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.item.PrismaticManuscriptItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Sent by the unlock screen when a spell node has been held long enough. The server checks everything again. */
public record LearnPrismaticSpellPayload(boolean mainHand, String spellId) implements CustomPacketPayload {
    public static final Type<LearnPrismaticSpellPayload> TYPE = new Type<>(PrismaticAnomalyMod.id("learn_prismatic_spell"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LearnPrismaticSpellPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, LearnPrismaticSpellPayload::mainHand,
            ByteBufCodecs.STRING_UTF8, LearnPrismaticSpellPayload::spellId,
            LearnPrismaticSpellPayload::new);

    public static void handle(LearnPrismaticSpellPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                InteractionHand hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                PrismaticManuscriptItem.learnFromScreen(player, hand, payload.spellId());
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
