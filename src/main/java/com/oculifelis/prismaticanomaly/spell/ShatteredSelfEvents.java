package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.spell.ShatteredSelfEntity;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.capabilities.magic.RecastResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class ShatteredSelfEvents {
    private static final Set<UUID> PROTECTED_LANDINGS = new HashSet<>();

    public static void protectLanding(ServerPlayer player) {
        PROTECTED_LANDINGS.add(player.getUUID());
    }

    public static boolean dispersed(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return false;
        ShatteredSelfEntity form = ShatteredSelfEntity.active(serverPlayer);
        return form != null && form.isDispersed();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (dispersed(player) || (event.getSource().is(DamageTypeTags.IS_FALL)
                && PROTECTED_LANDINGS.remove(player.getUUID()))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLanding(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.onGround()
                && !dispersed(player)) PROTECTED_LANDINGS.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (dispersed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUse(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player player && dispersed(player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        // right click while dispersed pulls the shards back together instead of using the held item
        if (dispersed(event.getEntity()) && event.getEntity() instanceof ServerPlayer player) {
            ShatteredSelfEntity form = ShatteredSelfEntity.active(player);
            if (form != null) {
                form.reform();
                // end the spell's recast too, so a later recast press cannot start a new flight
                var recasts = MagicData.getPlayerMagicData(player).getPlayerRecasts();
                RecastInstance recast = recasts.getRecastInstance(ModSpells.SHATTERED_SELF.get().getSpellId());
                if (recast != null) recasts.removeRecast(recast, RecastResult.USER_CANCEL);
            }
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (dispersed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (dispersed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        if (dispersed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseEntityPart(PlayerInteractEvent.EntityInteractSpecific event) {
        if (dispersed(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onCast(SpellPreCastEvent event) {
        if (dispersed(event.getEntity())
                && !event.getSpellId().equals(ModSpells.SHATTERED_SELF.get().getSpellId())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);
    }

    @SubscribeEvent
    public static void onServerStop(ServerStoppingEvent event) {
        ShatteredSelfEntity.stopAll();
        PROTECTED_LANDINGS.clear();
    }

    private static void clear(ServerPlayer player) {
        ShatteredSelfEntity form = ShatteredSelfEntity.active(player);
        if (form != null) form.finish();
        PROTECTED_LANDINGS.remove(player.getUUID());
    }

    private ShatteredSelfEvents() {}
}
