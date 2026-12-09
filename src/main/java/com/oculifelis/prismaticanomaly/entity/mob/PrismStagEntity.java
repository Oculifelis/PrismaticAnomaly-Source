package com.oculifelis.prismaticanomaly.entity.mob;

import com.oculifelis.prismaticanomaly.entity.spell.PrismaticMoteProjectile;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Prism Stag: charges with its antlers lowered and calls its three hovering shards down on a target at range. */
public class PrismStagEntity extends WardenBeastEntity {
    private int chargeCooldown = 60;
    private int volleyCooldown = 100;
    private Vec3 chargeDir = Vec3.ZERO;
    private boolean chargeHit = false;

    public PrismStagEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 55.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    @Override
    public String beastId() {
        return "prism_stag";
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (chargeCooldown > 0) chargeCooldown--;
        if (volleyCooldown > 0) volleyCooldown--;
    }

    @Override
    protected void chooseMove(ServerLevel level, LivingEntity target, double distSqr) {
        boolean sees = hasLineOfSight(target);
        if (chargeCooldown <= 0 && sees && onGround() && distSqr > 36 && distSqr < 196) {
            chargeDir = flatToward(target);
            chargeHit = false;
            chargeCooldown = 160;
            startMove(SPECIAL, 20);
        } else if (volleyCooldown <= 0 && sees && distSqr > 64 && distSqr < 400) {
            volleyCooldown = 180;
            startMove(CAST, 25);
        }
    }

    @Override
    protected void moveTick(ServerLevel level, int action, int elapsed, LivingEntity target) {
        if (action == SPECIAL) {
            faceToward(chargeDir);
            if (elapsed < 3) {
                setDeltaMovement(0, getDeltaMovement().y, 0);
                return;
            }
            if (elapsed == 3) {
                level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.7F, 1.5F);
            }
            setDeltaMovement(chargeDir.x * 0.9, getDeltaMovement().y, chargeDir.z * 0.9);
            hurtMarked = true;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.4),
                    e -> e != this && e.isAlive() && (e == target || e instanceof Player))) {
                e.hurt(damageSources().mobAttack(this), 9.0F);
                e.knockback(1.6, -chargeDir.x, -chargeDir.z);
                e.push(0, 0.4, 0);
                e.hurtMarked = true;
                chargeHit = true;
                level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.0F, 0.8F);
                break;
            }
            if (chargeHit || horizontalCollision) {
                setDeltaMovement(0, getDeltaMovement().y, 0);
                endMove();
            } else if (elapsed % 2 == 0) {
                level.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 0.3, getZ(), 3, 0.4, 0.1, 0.4, 0.02);
            }
        } else if (action == CAST) {
            if (target != null) faceToward(flatToward(target));
            if (elapsed == 8) {
                level.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.HOSTILE, 1.0F, 1.3F);
            }
            // 5 bolts, 3 ticks apart, from alternating antler tips
            if (target != null && elapsed >= 10 && elapsed <= 22 && (elapsed - 10) % 3 == 0) {
                Vec3 side = flatToward(target).cross(new Vec3(0, 1, 0));
                double off = ((elapsed - 10) / 3 % 2 == 0 ? 1 : -1) * 0.6;
                Vec3 from = new Vec3(getX() + side.x * off, getY() + 2.4, getZ() + side.z * off);
                PrismaticMoteProjectile.fire(level, this, from, target, PrismaticMoteProjectile.BOLT, 3.0F);
            }
        }
    }
}
