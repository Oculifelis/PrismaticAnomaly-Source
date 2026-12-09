package com.oculifelis.prismaticanomaly.test;

import com.oculifelis.prismaticanomaly.entity.spell.ShatteredSelfEntity;
import com.oculifelis.prismaticanomaly.entity.spell.tertiary.SanctumSigilEntity;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import java.util.UUID;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@Mod("prismatic_anomaly_test")
@GameTestHolder("prismatic_anomaly_test")
@PrefixGameTestTemplate(false)
public class PrismaticGameTests {

    /**
     * A plain survival ServerPlayer in the test level. The vanilla mock player joins through the player list, where
     * Iron's config sync tries to send to a connection with no channels and throws, so this one is added straight to the
     * level with a connection that drops every packet.
     */
    private static ServerPlayer testPlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        GameProfile profile = new GameProfile(UUID.randomUUID(), "test-mage");
        ServerPlayer player = new ServerPlayer(server, level, profile, ClientInformation.createDefault());
        player.connection = new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(profile, false)) {
            @Override public void send(Packet<?> packet) { }
            @Override public void send(Packet<?> packet, PacketSendListener listener) { }
        };
        player.getAttribute(io.redspace.ironsspellbooks.api.registry.AttributeRegistry.MAX_MANA).setBaseValue(10000);
        level.addNewPlayer(player);
        helper.onEachTick(() -> { if (!player.isRemoved()) player.doTick(); });
        return player;
    }

    /**
     * Shattered Self casts from a scroll and a spellbook without being learned, stays a learnable spell, and a right
     * click while dispersed pulls the shards back together and ends the recast.
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void shatteredSelfCastsWithoutManuscript(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5)));
        AbstractSpell spell = ModSpells.SHATTERED_SELF.get();
        MagicData magic = MagicData.getPlayerMagicData(player);

        helper.assertFalse(spell.isLearned(player), "fresh player should not know Shattered Self");
        helper.assertTrue(spell.requiresLearning(), "Shattered Self should stay a learnable spell");
        helper.assertTrue(spell.canBeCastedBy(1, CastSource.SCROLL, magic, player).isSuccess(), "scroll cast refused");

        magic.setMana(0);
        helper.assertFalse(spell.canBeCastedBy(1, CastSource.SPELLBOOK, magic, player).isSuccess(), "spellbook cast with no mana allowed");
        magic.setMana(10000);
        helper.assertTrue(spell.canBeCastedBy(1, CastSource.SPELLBOOK, magic, player).isSuccess(), "spellbook cast refused");
        helper.assertTrue(spell.requiresLearning(), "learning check left switched off after the cast check");

        spell.onCast(player.level(), 1, player, CastSource.SCROLL, magic);
        helper.assertTrue(ShatteredSelfEntity.active(player) != null, "no shards after the scroll cast");
        helper.assertTrue(magic.getPlayerRecasts().hasRecastForSpell(spell), "no recast after the scroll cast");

        helper.runAfterDelay(ShatteredSelfEntity.CRACK_TICKS + 4, () -> {
            ShatteredSelfEntity form = ShatteredSelfEntity.active(player);
            helper.assertTrue(form != null && form.phase() == ShatteredSelfEntity.FLIGHT, "player not dispersed");
            NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
            helper.assertTrue(form.phase() == ShatteredSelfEntity.REFORM, "right click did not reform");
            helper.assertFalse(magic.getPlayerRecasts().hasRecastForSpell(spell), "recast left after the right-click reform");
            form.finish();
            player.discard();
            helper.succeed();
        });
    }

    /**
     * Sanctum Sigil gives the caster Resistance, stops a new harmful effect and lights a glyph for it, and casting
     * again ends it early with a bolt at the nearest enemy.
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void sanctumSigilBlocksAndFires(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2.0, 1.5)));
        Husk zombie = helper.spawnWithNoFreeWill(EntityType.HUSK, new net.minecraft.world.phys.Vec3(3.0, 2.0, 1.5));
        AbstractSpell spell = ModSpells.SANCTUM_SIGIL.get();
        MagicData magic = MagicData.getPlayerMagicData(player);

        spell.onCast(player.level(), 5, player, CastSource.SPELLBOOK, magic);
        SanctumSigilEntity sigil = SanctumSigilEntity.active(player);
        helper.assertTrue(sigil != null, "no sigil after the cast");
        helper.assertTrue(magic.getPlayerRecasts().hasRecastForSpell(spell), "no recast after the cast");

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "caster has no Resistance inside the sigil");
            helper.assertFalse(player.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0)), "poison got through the sigil");
            helper.assertFalse(player.hasEffect(MobEffects.POISON), "caster is poisoned inside the sigil");
            helper.assertTrue(sigil.lit() == 1, "blocked poison lit " + sigil.lit() + " glyphs, expected 1");
            float before = zombie.getHealth();
            spell.onCast(player.level(), 5, player, CastSource.SPELLBOOK, magic);
            helper.assertTrue(SanctumSigilEntity.active(player) == null, "recast did not end the sigil");
            helper.assertTrue(zombie.getHealth() < before, "glyph bolt did not hit the husk");
            player.discard();
            helper.succeed();
        });
    }
}
