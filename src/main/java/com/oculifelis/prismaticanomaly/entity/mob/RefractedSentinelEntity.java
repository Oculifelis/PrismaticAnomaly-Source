package com.oculifelis.prismaticanomaly.entity.mob;

import com.oculifelis.prismaticanomaly.entity.spell.ChoirSlashEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionAegisEntity;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RefractedSentinelEntity extends Monster {
    private int aegisCooldown = 80;
    private int cleaveCooldown = 50;

    public RefractedSentinelEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 28;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 75.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65D)
                .add(Attributes.FOLLOW_RANGE, 26.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.75D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;

        double distSqr = distanceToSqr(target);

        // Deploy a frontal Refraction Aegis barrier when ranged attackers are 6-18 blocks away
        if (distSqr > 36.0 && distSqr < 324.0 && --aegisCooldown <= 0) {
            Vec3 toTarget = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            float wallYaw = (float) Math.toDegrees(Math.atan2(-toTarget.x, toTarget.z));
            RefractionAegisEntity aegis = new RefractionAegisEntity(sl, this, wallYaw);
            aegis.setPos(getX() + toTarget.x * 2.2, getY(), getZ() + toTarget.z * 2.2);
            sl.addFreshEntity(aegis);
            sl.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.8F, 0.9F);
            aegisCooldown = 160;
        }

        // Prismatic Greatsword Cleave at close range
        if (distSqr <= 25.0 && --cleaveCooldown <= 0) {
            ChoirSlashEntity slash = new ChoirSlashEntity(sl, 4.5F, this.getYRot());
            slash.setPos(getX(), getY() + 1.2, getZ());
            sl.addFreshEntity(slash);
            sl.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6F, 0.75F);
            AABB aoe = getBoundingBox().inflate(4.2);
            for (LivingEntity victim : sl.getEntitiesOfClass(LivingEntity.class, aoe, e -> e != this && e.isAlive() && !e.isAlliedTo(this))) {
                victim.hurt(sl.damageSources().mobAttack(this), 8.5F);
                PrismaticSynergyHandler.applyRefraction(victim, 140, 1);
            }
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 1.2, getZ(), 20, 1.4, 0.5, 1.4, 0.12);
            cleaveCooldown = 70;
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }
}
