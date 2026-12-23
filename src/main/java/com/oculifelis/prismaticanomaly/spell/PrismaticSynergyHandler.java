package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionArcEntity;
import com.oculifelis.prismaticanomaly.item.PrismaticCurioEvents;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.List;

public final class PrismaticSynergyHandler {
    public static void applyRefraction(LivingEntity target, int durationTicks, int stacksToAdd) {
        MobEffectInstance existing = target.getEffect(ModEffects.PRISMATIC_REFRACTION);
        int nextAmp = existing == null ? Math.max(0, stacksToAdd - 1) : Math.min(4, existing.getAmplifier() + stacksToAdd);
        target.addEffect(new MobEffectInstance(ModEffects.PRISMATIC_REFRACTION, durationTicks, nextAmp));
    }

    public static void detonateRefraction(ServerLevel level, LivingEntity caster, LivingEntity primaryTarget, float baseDamage, double chainRadius) {
        MobEffectInstance effect = primaryTarget.getEffect(ModEffects.PRISMATIC_REFRACTION);
        if (effect == null) return;
        int stacks = effect.getAmplifier() + 1;
        primaryTarget.removeEffect(ModEffects.PRISMATIC_REFRACTION);

        boolean hasRing = Feature.ACCESSORIES.on() && PrismaticCurioEvents.isWearingCurio(caster, ModItems.RING_OF_ENDLESS_REFRACTION.get());
        float shatterDmg = baseDamage * (0.45F * stacks) * (hasRing ? 1.25F : 1.0F);
        primaryTarget.hurt(ModDamageTypes.refraction(level, caster), shatterDmg);
        level.playSound(null, primaryTarget.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.8F, 1.45F);
        level.sendParticles(ModParticles.STAR_SPARK.get(), primaryTarget.getX(), primaryTarget.getY() + 1.0, primaryTarget.getZ(), 18 * stacks, 0.7, 0.7, 0.7, 0.12);

        AABB box = primaryTarget.getBoundingBox().inflate(chainRadius);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != primaryTarget && e != caster && e.isAlive() && !e.isAlliedTo(caster) && !CasterRules.spares(caster, e));
        int maxChains = Math.min(hasRing ? 6 : 4, stacks + (hasRing ? 3 : 1));
        for (int i = 0; i < Math.min(maxChains, nearby.size()); i++) {
            LivingEntity chained = nearby.get(i);
            chained.hurt(ModDamageTypes.refraction(level, caster), shatterDmg * 0.75F);
            RefractionArcEntity arc = new RefractionArcEntity(level,
                    primaryTarget.getX(), primaryTarget.getY() + primaryTarget.getBbHeight() * 0.6, primaryTarget.getZ(),
                    chained.getX(), chained.getY() + chained.getBbHeight() * 0.6, chained.getZ());
            level.addFreshEntity(arc);
        }
    }

    private PrismaticSynergyHandler() {}
}
