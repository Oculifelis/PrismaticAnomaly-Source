package com.oculifelis.prismaticanomaly.entity.mob;

import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
 * The lantern-chest ape: a tall pale ape whose ribcage is a gold lantern round an amber prism. Its long arms grab from
 * three blocks out and haul the player in; then it throws its arms wide and opens the cage, a cone of light that blinds
 * and throws back whatever stands in front. At range it opens the cage alone. Guards Refracted Spires and Observatories.
 */
public class LanternChestApeEntity extends WardenBeastEntity {
    /** The moves as the client sees them. */
    public static final int GRAB_MOVE = SPECIAL, FLASH_MOVE = CAST;
    public static final int GRAB_TICKS = 24, FLASH_TICKS = 28;
    /** Tick of the grab clip where the hands close, and of the flash clip where the light goes out. */
    public static final int GRAB_HIT = 9, FLASH_HIT = 8;
    public static final double GRAB_REACH = 3.2, FLASH_RANGE = 8.0, FLASH_HALF_ANGLE = 38.0;

    private int grabCooldown = 60;
    private int flashCooldown = 140;
    private LivingEntity held;

    public LanternChestApeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 70.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    @Override
    protected double meleeStandoff() {
        return 1.4D;
    }

    @Override
    public String beastId() {
        return "lantern_chest_ape";
    }

    @Override
    protected void endMove() {
        super.endMove();
        held = null;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (grabCooldown > 0) grabCooldown--;
        if (flashCooldown > 0) flashCooldown--;
    }

    @Override
    protected void chooseMove(ServerLevel level, LivingEntity target, double distSqr) {
        if (grabCooldown <= 0 && distSqr < (GRAB_REACH + 0.8) * (GRAB_REACH + 0.8) && hasLineOfSight(target)) {
            grabCooldown = 160;
            flashCooldown = Math.max(flashCooldown, 100);
            startMove(SPECIAL, GRAB_TICKS + FLASH_TICKS);
        } else if (flashCooldown <= 0 && distSqr > 16 && distSqr < FLASH_RANGE * FLASH_RANGE && hasLineOfSight(target)) {
            flashCooldown = 220;
            startMove(CAST, FLASH_TICKS);
        }
    }

    @Override
    protected void moveTick(ServerLevel level, int action, int elapsed, LivingEntity target) {
        if (target != null && held == null) faceToward(flatToward(target));
        int flashAt = action == SPECIAL ? GRAB_TICKS : 0;
        if (action == SPECIAL && elapsed < GRAB_TICKS) {
            if (elapsed == 2) level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.7F, 1.5F);
            if (elapsed == GRAB_HIT && target != null && canGrab(target)) {
                held = target;
                target.hurt(damageSources().mobAttack(this), 4.0F);
                level.playSound(null, blockPosition(), SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 1.0F, 0.7F);
            }
            if (held != null && elapsed >= GRAB_HIT && elapsed < GRAB_TICKS - 2) haul(held);
        }
        if (elapsed == flashAt + 2) {
            level.playSound(null, blockPosition(), SoundEvents.IRON_DOOR_OPEN, SoundSource.HOSTILE, 1.0F, 0.6F);
        }
        if (elapsed == flashAt + FLASH_HIT) {
            held = null;
            flash(level);
        }
    }

    /** In reach, in front and seen. */
    private boolean canGrab(LivingEntity target) {
        if (!target.isAlive() || target.isSpectator() || (target instanceof Player p && p.isCreative())) return false;
        Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
        double dist = to.length();
        if (dist > GRAB_REACH + getBbWidth() * 0.5 || Math.abs(target.getY() - getY()) > 2.5) return false;
        return dist < 0.8 || to.normalize().dot(forward()) > 0.3;
    }

    /** Pull the held target to just in front of the chest. */
    private void haul(LivingEntity target) {
        if (!target.isAlive()) {
            held = null;
            return;
        }
        Vec3 hold = position().add(forward().scale(1.3 + getBbWidth() * 0.5));
        Vec3 pull = hold.subtract(target.position()).multiply(1, 0, 1);
        Vec3 v = pull.lengthSqr() > 0.04 ? pull.scale(0.35) : Vec3.ZERO;
        target.setDeltaMovement(v.x, Math.max(target.getDeltaMovement().y, 0.0), v.z);
        target.hurtMarked = true;
        target.fallDistance = 0;
    }

    private Vec3 forward() {
        float yaw = getYRot() * ((float) Math.PI / 180F);
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    /** The cage opens: a cone of light from the chest that blinds and throws back. */
    private void flash(ServerLevel level) {
        Vec3 chest = position().add(0, 2.3, 0);
        Vec3 fwd = forward();
        level.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.0F, 0.6F);
        level.playSound(null, blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.8F, 1.6F);
        level.sendParticles(ParticleTypes.FLASH, chest.x + fwd.x, chest.y, chest.z + fwd.z, 1, 0, 0, 0, 0);
        for (int i = 0; i < 24; i++) {
            double d = 1 + random.nextDouble() * FLASH_RANGE * 0.8;
            Vec3 p = chest.add(fwd.scale(d)).add((random.nextDouble() - 0.5) * d * 0.9, (random.nextDouble() - 0.6) * d * 0.5,
                    (random.nextDouble() - 0.5) * d * 0.9);
            level.sendParticles(ModParticles.STAR_SPARK.get(), p.x, p.y, p.z, 1, 0, 0, 0, 0.02);
        }
        double cos = Math.cos(Math.toRadians(FLASH_HALF_ANGLE));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FLASH_RANGE),
                e -> e != this && e.isAlive() && !e.isSpectator() && !(e instanceof WardenBeastEntity) && !com.oculifelis.prismaticanomaly.registry.ModTags.Entities.areKin(this, e)
                        && !(e instanceof Player p && p.isCreative()))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(chest);
            double dist = to.length();
            if (dist > FLASH_RANGE || dist < 1.0E-3) continue;
            Vec3 flat = to.multiply(1, 0, 1);
            if (flat.lengthSqr() > 1.0E-4 && flat.normalize().dot(fwd) < cos && dist > 1.6) continue;
            if (!hasLineOfSight(e)) continue;
            e.hurt(damageSources().mobAttack(this), 5.0F);
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0), this);
            PrismaticSynergyHandler.applyRefraction(e, 120, 1);
            double push = 1.3 * (1 - dist / (FLASH_RANGE + 2));
            e.push(fwd.x * push, 0.35, fwd.z * push);
            e.hurtMarked = true;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("GrabCooldown", grabCooldown);
        tag.putInt("FlashCooldown", flashCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        grabCooldown = tag.getInt("GrabCooldown");
        flashCooldown = tag.getInt("FlashCooldown");
    }
}
