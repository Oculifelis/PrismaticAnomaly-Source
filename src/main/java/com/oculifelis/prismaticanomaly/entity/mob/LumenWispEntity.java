package com.oculifelis.prismaticanomaly.entity.mob;

import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticMoteProjectile;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class LumenWispEntity extends Monster {
    private int zapCooldown = 35;

    public LumenWispEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 18.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 12.0F));
        // Neutral until provoked!
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;

        LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            double ang = tickCount * 0.08 + getId();
            Vec3 desired = target.position().add(Math.cos(ang) * 4.5, 2.2 + Math.sin(tickCount * 0.14) * 0.7, Math.sin(ang) * 4.5);
            setDeltaMovement(desired.subtract(position()).scale(0.10));

            if (distanceToSqr(target) < 144.0 && --zapCooldown <= 0) {
                if (hasLineOfSight(target)) {
                    PrismaticMoteProjectile.fire(sl, this, new Vec3(getX(), getY() + 0.4, getZ()), target, PrismaticMoteProjectile.ORB, 0.0F);
                }
                zapCooldown = 50;
            }
        } else {
            // Gentle ambient drifting bob
            double bob = Math.sin(tickCount * 0.09 + getId()) * 0.02;
            setDeltaMovement(getDeltaMovement().scale(0.92).add(0, bob, 0));
        }

        if (tickCount % 8 == 0) {
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 0.4, getZ(), 1, 0.15, 0.15, 0.15, 0.01);
        }
    }
}
