package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.ArcForkEntity;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.Comparator;

/**
 * What plays when a Chromatic Arcstorm pulse kills a mob: the spark pop (flash and rainbow sparks, visual only) and
 * the forked arc (facet pop plus one short bolt to the nearest mob for a little damage). The fork never makes a burst
 * of its own, so a kill can never chain. Every part can be switched off in {@link KillBurstTuning}.
 */
public final class ArcstormKillBurst {
    private ArcstormKillBurst() {}

    /** Plays the burst for one mob the arc just killed. {@code killedThisPulse} are never picked as fork targets. */
    public static void play(ServerLevel level, LivingEntity caster, LivingEntity killed, DamageSource source,
                            Collection<LivingEntity> killedThisPulse) {
        Vec3 at = killed.getBoundingBox().getCenter();
        if (KillBurstTuning.sparkFlash()) {
            level.sendParticles(ModParticles.ARC_KILL_FLASH.get(), at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (KillBurstTuning.sparks()) {
            int n = KillBurstTuning.sparkCount();
            float turn = level.random.nextFloat();
            for (int i = 0; i < n; i++) {
                double a = (i + turn) / n * Math.PI * 2.0;
                // Count 0 sends one particle with this exact velocity.
                level.sendParticles(ModParticles.ARC_KILL_SPARK.get(), at.x, at.y, at.z, 0,
                        Math.cos(a) * 0.13, 0.09 + level.random.nextDouble() * 0.04, Math.sin(a) * 0.13, 1.0);
            }
        }
        if (KillBurstTuning.facet()) {
            level.sendParticles(ModParticles.ARC_KILL_FACET.get(), at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (KillBurstTuning.fork()) {
            fork(level, caster, killed, at, source, killedThisPulse);
        }
    }

    private static void fork(ServerLevel level, LivingEntity caster, LivingEntity killed, Vec3 at, DamageSource source,
                             Collection<LivingEntity> killedThisPulse) {
        double range = KillBurstTuning.forkRange();
        if (range <= 0.0) return;
        LivingEntity next = level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(range),
                        e -> e != caster && e != killed && e.isAlive() && !killedThisPulse.contains(e)
                                && !(e instanceof ArmorStand) && !e.isAlliedTo(caster) && !CasterRules.spares(caster, e) && ArcstormTargets.mayHit(e)
                                && e.getBoundingBox().getCenter().distanceToSqr(at) <= range * range)
                .stream()
                .min(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().distanceToSqr(at)))
                .orElse(null);
        if (next == null) return;
        Vec3 to = next.getBoundingBox().getCenter();
        level.addFreshEntity(new ArcForkEntity(level, at.x, at.y, at.z, to.x, to.y, to.z, KillBurstTuning.forkTicks()));
        // The hit spark sits on the side the bolt comes in from; at the centre the mob's own model hides it.
        Vec3 in = at.subtract(to);
        Vec3 hit = in.lengthSqr() < 1.0E-4 ? to
                : to.add(in.normalize().scale(Math.min(in.length(), next.getBbWidth() * 0.5 + 0.15)));
        level.sendParticles(ModParticles.ARC_FORK_HIT.get(), hit.x, hit.y, hit.z, 1, 0.0, 0.0, 0.0, 0.0);
        float damage = KillBurstTuning.forkDamage();
        if (damage > 0.0F) {
            // A separate small hit, so the arc's own pulse a moment ago does not swallow it. The fork is not an
            // Arcstorm pulse, so a mob it kills gets no burst and the fork never chains.
            next.invulnerableTime = 0;
            DamageSources.applyDamage(next, damage, source);
        }
    }
}
