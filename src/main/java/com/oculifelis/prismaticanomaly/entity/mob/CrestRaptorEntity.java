package com.oculifelis.prismaticanomaly.entity.mob;

import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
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
 * Crest Raptor: the fast one. Pounces from a few blocks out, and rears to open the fan of glass behind its skull into a
 * rainbow disc whose light slows players around it.
 */
public class CrestRaptorEntity extends WardenBeastEntity {
    public static final int POUNCE_TICKS = 20, FLARE_TICKS = 25, FLARE_HIT = 10;
    public static final double FLARE_RANGE = 8.0;
    private int pounceCooldown = 40;
    private int flareCooldown = 140;
    private boolean pounceHit = false;

    public CrestRaptorEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.33D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.1D)
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    @Override
    protected double meleeStandoff() {
        return 1.85D;
    }

    @Override
    public String beastId() {
        return "crest_raptor";
    }

    @Override
    protected double meleeSpeed() {
        return 1.1D;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (pounceCooldown > 0) pounceCooldown--;
        if (flareCooldown > 0) flareCooldown--;
    }

    @Override
    protected void chooseMove(ServerLevel level, LivingEntity target, double distSqr) {
        if (pounceCooldown <= 0 && onGround() && distSqr > 16 && distSqr < 100 && hasLineOfSight(target)) {
            pounceCooldown = 100;
            pounceHit = false;
            startMove(SPECIAL, POUNCE_TICKS);
        } else if (flareCooldown <= 0 && distSqr < 64) {
            flareCooldown = 280;
            startMove(CAST, FLARE_TICKS);
        }
    }

    @Override
    protected void moveTick(ServerLevel level, int action, int elapsed, LivingEntity target) {
        if (action == SPECIAL) {
            if (elapsed < 6) {
                if (target != null) faceToward(flatToward(target));
                setDeltaMovement(0, getDeltaMovement().y, 0);
                return;
            }
            if (elapsed == 6 && target != null) {
                Vec3 flat = target.position().subtract(position()).multiply(1, 0, 1);
                double d = Math.min(flat.length(), 10.0);
                Vec3 v = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize().scale(0.18 * d);
                setDeltaMovement(v.x, 0.55, v.z);
                hurtMarked = true;
                level.playSound(null, blockPosition(), SoundEvents.GOAT_LONG_JUMP, SoundSource.HOSTILE, 1.0F, 1.2F);
            }
            if (elapsed > 6 && !pounceHit) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.5),
                        e -> e != this && e.isAlive() && (e == target || e instanceof Player))) {
                    e.hurt(damageSources().mobAttack(this), 7.0F);
                    pounceHit = true;
                    level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.0F, 1.4F);
                    break;
                }
            }
            if (elapsed > 8 && onGround()) setDeltaMovement(getDeltaMovement().multiply(0.4, 1, 0.4));
        } else if (action == CAST) {
            if (target != null) faceToward(flatToward(target));
            if (elapsed == FLARE_HIT) {
                level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.0F, 1.6F);
                level.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 1.8, getZ(), 28, 1.2, 0.5, 1.2, 0.12);
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(FLARE_RANGE),
                        p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
                    if (p.distanceToSqr(this) > FLARE_RANGE * FLARE_RANGE) continue;
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
                    PrismaticSynergyHandler.applyRefraction(p, 120, 1);
                }
            }
        }
    }
}
