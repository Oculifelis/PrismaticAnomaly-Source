package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.registry.ModTags;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Who a spell left in the world has to spare for its caster's sake. The game only checks its PvP rules when a hit names
 * a player as the attacker, which an effect, a push, or a spell whose caster has died or logged out does not. A spell
 * cast by an echo counts as its player's.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class CasterRules {
    /** Every player seen since the server started, and every echo stand-in, by the player it stands for. */
    private static final Map<UUID, UUID> PLAYERS = new ConcurrentHashMap<>();

    private CasterRules() {}

    /** Spells cast by {@code standIn} are {@code player}'s. */
    public static void standIn(UUID standIn, UUID player) {
        PLAYERS.put(standIn, player);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !(p instanceof FakePlayer)) PLAYERS.put(p.getUUID(), p.getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        PLAYERS.clear();
    }

    /** The same, for a spell that strikes straight from its caster: no hit, push, pull, fire or effect. */
    public static boolean spares(Entity caster, Entity target) {
        return spares(caster.level(), caster.getUUID(), target);
    }

    /** Whether a spell of {@code caster} must leave {@code target} alone. A mob's spell only spares rift kin. */
    public static boolean spares(Level level, @Nullable UUID caster, Entity target) {
        if (target.isSpectator()) return true;
        UUID player = caster == null || !(level instanceof ServerLevel) ? null : PLAYERS.get(caster);
        if (player == null) return caster != null && level instanceof ServerLevel server && ModTags.Entities.areKin(server.getEntity(caster), target);
        if (player.equals(target.getUUID())) return true;
        Player owner = level.getServer().getPlayerList().getPlayer(player);
        if (owner == null) owner = level.getPlayerByUUID(player);
        if (target instanceof Player other) return owner != null ? !owner.canHarmPlayer(other) : !level.getServer().isPvpAllowed();
        // A stand-in is never in the world, so its spells cannot ask it who its player's friends are.
        return !player.equals(caster) && (owner != null && target.isAlliedTo(owner)
                || target instanceof OwnableEntity pet && player.equals(pet.getOwnerUUID()));
    }
}
