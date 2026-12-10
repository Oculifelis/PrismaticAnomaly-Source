package com.oculifelis.prismaticanomaly.client;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.network.casting.CancelCastPacket;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import io.redspace.ironsspellbooks.player.KeyMappings;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.lang.reflect.Field;

/**
 * Chromatic Arcstorm has no duration cap: it channels while the cast key is held. Iron's spellbook key only
 * starts a cast on press and sends nothing on release, so this watches the key and cancels the channel when
 * it is let go (quick-cast keys count too). Scroll and item casts already stop when the use button is released.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class HeldChannelClientEvents {
    private static final String HELD_SPELL = PrismaticAnomalyMod.MOD_ID + ":chromatic_arcstorm";
    private static Field magicDataField;
    private static boolean lookupFailed;
    private static boolean sent;

    private HeldChannelClientEvents() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !ClientMagicData.isCasting() || !HELD_SPELL.equals(ClientMagicData.getCastingSpellId())) {
            sent = false;
            return;
        }
        if (sent || castSource() != CastSource.SPELLBOOK || castKeyHeld()) {
            return;
        }
        sent = true;
        PacketDistributor.sendToServer(new CancelCastPacket(true));
    }

    /** The active-spell key or any quick-cast key; quick casts also report the spellbook as their source. */
    private static boolean castKeyHeld() {
        if (KeyMappings.SPELLBOOK_CAST_ACTIVE_KEYMAP.isDown()) {
            return true;
        }
        for (var key : KeyMappings.QUICK_CAST_MAPPINGS) {
            if (key.isDown()) {
                return true;
            }
        }
        return false;
    }

    private static CastSource castSource() {
        if (lookupFailed) {
            return CastSource.SPELLBOOK;
        }
        try {
            if (magicDataField == null) {
                magicDataField = ClientMagicData.class.getDeclaredField("playerMagicData");
                magicDataField.setAccessible(true);
            }
            return ((MagicData) magicDataField.get(null)).getCastSource();
        } catch (ReflectiveOperationException | RuntimeException e) {
            lookupFailed = true;
            return CastSource.SPELLBOOK;
        }
    }
}
