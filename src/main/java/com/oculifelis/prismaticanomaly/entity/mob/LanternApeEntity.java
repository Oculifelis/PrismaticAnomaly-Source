package com.oculifelis.prismaticanomaly.entity.mob;

import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Lantern Ape: a low black knuckle-walking gorilla with crystal knuckles and a prism lantern hung in front of its face on a
 * gold pole. It slams both fists into the ground around it, and swings the lantern up to flare it and blind nearby players.
 */
public class LanternApeEntity extends WardenBeastEntity {
    public static final int SLAM_TICKS = 22, SLAM_HIT = 11, FLARE_TICKS = 25, FLARE_HIT = 10;
    public static final double SLAM_RADIUS = 3.5, FLARE_RANGE = 10.0;
    private int slamCooldown = 40;
    private int flareCooldown = 120;

    public LanternApeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 16;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.23D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5D)
                .add(Attributes.FOLLOW_RANGE, 20.0D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    @Override
    protected double meleeStandoff() {
        return 1.3D;
    }

    @Override
    public String beastId() {
        return "lantern_ape";
    }

    @Override
    protected double meleeSpeed() {
        return 1.2D;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (slamCooldown > 0) slamCooldown--;
        if (flareCooldown > 0) flareCooldown--;
    }

    @Override
    protected void chooseMove(ServerLevel level, LivingEntity target, double distSqr) {
        if (slamCooldown <= 0 && onGround() && distSqr < 3.5 * 3.5) {
            slamCooldown = 120;
            startMove(SPECIAL, SLAM_TICKS);
        } else if (flareCooldown <= 0 && distSqr < 100 && hasLineOfSight(target)) {
            flareCooldown = 240;
            startMove(CAST, FLARE_TICKS);
        }
    }

    @Override
    protected void moveTick(ServerLevel level, int action, int elapsed, LivingEntity target) {
        if (target != null) faceToward(flatToward(target));
        if (action == SPECIAL && elapsed == SLAM_HIT) {
            level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.6F, 1.4F);
            level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.2, getZ(), 2, 1.0, 0.1, 1.0, 0.0);
            level.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 0.2, getZ(), 30, 2.0, 0.2, 2.0, 0.08);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.5, 1.0, 3.5),
                    e -> e != this && e.isAlive() && !(e instanceof WardenBeastEntity) && !com.oculifelis.prismaticanomaly.registry.ModTags.Entities.areKin(this, e))) {
                if (e.distanceToSqr(this) > 3.5 * 3.5) continue;
                e.hurt(damageSources().mobAttack(this), 7.0F);
                Vec3 out = e.position().subtract(position()).multiply(1, 0, 1);
                out = out.lengthSqr() < 1.0E-4 ? Vec3.ZERO : out.normalize().scale(0.5);
                e.push(out.x, 0.6, out.z);
                e.hurtMarked = true;
            }
        } else if (action == CAST && elapsed == FLARE_HIT) {
            level.playSound(null, blockPosition(), SoundEvents.POLAR_BEAR_WARNING, SoundSource.HOSTILE, 1.0F, 0.8F);
            level.sendParticles(ParticleTypes.FLASH, getX(), getY() + 2.6, getZ(), 1, 0, 0, 0, 0);
            level.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 2.6, getZ(), 24, 0.6, 0.6, 0.6, 0.1);
            for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(10.0),
                    p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
                if (p.distanceToSqr(this) > 100 || !hasLineOfSight(p)) continue;
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0), this);
                PrismaticSynergyHandler.applyRefraction(p, 120, 1);
            }
        }
    }
}
