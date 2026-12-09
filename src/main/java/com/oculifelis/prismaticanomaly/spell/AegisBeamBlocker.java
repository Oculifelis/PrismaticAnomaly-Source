package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionAegisEntity;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModTags;
import io.redspace.ironsspellbooks.api.events.SpellDamageEvent;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Beam spells (the {@code prismatic_anomaly:aegis_beams} spell tag) hit instantly with no projectile, so
 * the mirror wall stops them where their damage lands: when the line from caster to target crosses a wall
 * from its front, the hit is cancelled and the wall takes the damage instead.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class AegisBeamBlocker {
    private AegisBeamBlocker() {}

    @SubscribeEvent
    public static void onSpellDamage(SpellDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel sl)) return;
        AbstractSpell spell = event.getSpellDamageSource().spell();
        if (spell == null || !isBeam(spell)) return;
        Entity caster = event.getSpellDamageSource().getEntity();
        if (caster == null || caster == target) return;

        Vec3 from = caster.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter();
        RefractionAegisEntity best = null;
        Vec3 bestHit = null;
        double bestDist = Double.MAX_VALUE;
        for (RefractionAegisEntity wall : sl.getEntitiesOfClass(RefractionAegisEntity.class, new AABB(from, to).inflate(4.0))) {
            if (caster.getUUID().equals(wall.getOwnerUuid())) continue;
            Vec3 hit = wall.crossing(from, to, 0.1, wall.facing());
            if (hit == null) continue;
            double d = hit.distanceToSqr(from);
            if (d < bestDist) {
                bestDist = d;
                best = wall;
                bestHit = hit;
            }
        }
        if (best == null) return;

        event.setCanceled(true);
        sl.sendParticles(ModParticles.STAR_SPARK.get(), bestHit.x, bestHit.y, bestHit.z, 10, 0.25, 0.25, 0.25, 0.1);
        sl.playSound(null, bestHit.x, bestHit.y, bestHit.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 1.9F);
        best.markHit(bestHit);
        best.damageWall(event.getAmount());
    }

    public static boolean isBeam(AbstractSpell spell) {
        return SpellRegistry.REGISTRY.wrapAsHolder(spell).is(ModTags.Spells.AEGIS_BEAMS);
    }
}
