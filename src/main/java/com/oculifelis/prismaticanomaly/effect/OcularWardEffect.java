package com.oculifelis.prismaticanomaly.effect;

import com.fundamentum.thrown.ThrownWeapon;
import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.spell.echo.ChromaticEchoManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class OcularWardEffect extends MobEffect {
    public OcularWardEffect() {
        super(MobEffectCategory.BENEFICIAL, PrismaticPalette.ASTRAL_GOLD);
    }

    /** How far past the wearer's body the ward catches projectiles; the eyes orbit right at this edge. */
    public static double catchRadius(int amplifier) {
        return 2.6 + amplifier * 0.3;
    }

    /** Orbit radius of the eyes, measured from the wearer's centre: the body half-width plus the catch radius. */
    public static float eyeOrbit(LivingEntity entity, int amplifier) {
        return (float) (entity.getBbWidth() * 0.5 + catchRadius(amplifier));
    }

    /** Whether the ward should stop {@code shot}: not one that has landed, nor one of the wearer's own side. */
    public static boolean threatens(Projectile shot, LivingEntity wearer) {
        Entity shooter = shot.getOwner();
        if (shooter == wearer || landed(shot)) return false;
        return shooter == null || !(shooter.isAlliedTo(wearer) || wearer.isAlliedTo(shooter)
                || CasterRules.spares(shooter, wearer) || ChromaticEchoManager.isFriendlyToEcho(shooter, wearer));
    }

    /** Stuck in a block, waiting to be picked up. */
    private static boolean landed(Projectile shot) {
        if (shot instanceof ThrownWeapon thrown) return thrown.isStuck();
        return shot instanceof AbstractArrow && shot.tickCount > 1
                && shot.getX() == shot.xo && shot.getY() == shot.yo && shot.getZ() == shot.zo;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            double radius = catchRadius(amplifier);
            AABB box = entity.getBoundingBox().inflate(radius);
            List<Projectile> incoming = serverLevel.getEntitiesOfClass(Projectile.class, box,
                    p -> !p.isRemoved() && threatens(p, entity));
            if (!incoming.isEmpty()) {
                Projectile intercepted = incoming.get(0);
                serverLevel.sendParticles(ModParticles.STAR_SPARK.get(),
                        intercepted.getX(), intercepted.getY(), intercepted.getZ(),
                        8, 0.2, 0.2, 0.2, 0.08);
                intercepted.discard();
            }
            if (entity.tickCount % 6 == 0) {
                double angle = (entity.tickCount * 0.18) % (Math.PI * 2);
                double orbit = eyeOrbit(entity, amplifier);
                double px = entity.getX() + Math.cos(angle) * orbit;
                double py = entity.getY() + entity.getBbHeight() * 0.65;
                double pz = entity.getZ() + Math.sin(angle) * orbit;
                serverLevel.sendParticles(ModParticles.PRISMATIC_EYE.get(), px, py, pz, 1, 0, 0, 0, 0);
            }
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
