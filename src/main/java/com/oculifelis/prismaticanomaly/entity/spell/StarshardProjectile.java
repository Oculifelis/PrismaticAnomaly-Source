package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import com.oculifelis.prismaticanomaly.spell.echo.ChromaticEchoManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public class StarshardProjectile extends Projectile {
    private static final EntityDataAccessor<Integer> LAUNCH_DELAY =
            SynchedEntityData.defineId(StarshardProjectile.class, EntityDataSerializers.INT);

    private float damage = 6.5F;
    private int life = 0;
    private Vec3 queuedVel = Vec3.ZERO;

    public StarshardProjectile(EntityType<? extends StarshardProjectile> type, Level level) {
        super(type, level);
    }

    public StarshardProjectile(Level level, LivingEntity owner, float damage) {
        this(ModEntities.STARSHARD.get(), level);
        this.setOwner(owner);
        this.damage = damage;
    }

    public void setStaggeredLaunch(int delayTicks, Vec3 velocity) {
        this.entityData.set(LAUNCH_DELAY, delayTicks);
        this.queuedVel = velocity;
        if (delayTicks > 0) this.setDeltaMovement(Vec3.ZERO);
        else this.setDeltaMovement(velocity);
    }

    public int getLaunchDelay() { return entityData.get(LAUNCH_DELAY); }

    /** Its shooter, kept for when they are no longer in the world. */
    @javax.annotation.Nullable private java.util.UUID shooter;

    @Override
    public void setOwner(@javax.annotation.Nullable Entity owner) {
        super.setOwner(owner);
        this.shooter = owner == null ? null : owner.getUUID();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LAUNCH_DELAY, 0);
    }

    @Override
    public void tick() {
        super.tick();
        int delay = getLaunchDelay();
        if (life < delay) {
            life++;
            setDeltaMovement(Vec3.ZERO);
            if (level().isClientSide) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.starshardCharge(position(), delay - life);
            return;
        } else if (life == delay && delay > 0 && queuedVel.lengthSqr() > 1e-4) {
            setDeltaMovement(queuedVel);
            if (level().isClientSide) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.starshardLaunch(position());
            if (level() instanceof ServerLevel sl) {
                sl.playSound(null, blockPosition(), ModSounds.STARSHARD_LAUNCH.get(), SoundSource.PLAYERS, 0.9F, 0.94F + (delay % 6) * 0.025F);
            }
        }

        if (++life > delay + 75) {
            discard();
            return;
        }
        Vec3 motion = getDeltaMovement();
        if (!level().isClientSide && life > delay + 3) {
            Entity owner = getOwner();
            List<LivingEntity> candidates = level().getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(10.0),
                    e -> e != owner && e.isAlive() && !e.isSpectator() && canHitEntity(e)
                            && (owner == null || !e.isAlliedTo(owner)));
            candidates.stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(this)))
                    .ifPresent(target -> {
                        Vec3 toTarget = target.getBoundingBox().getCenter().subtract(position()).normalize().scale(Math.max(1.25, motion.length()));
                        setDeltaMovement(motion.lerp(toTarget, 0.18));
                    });
        }

        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            onHit(hit);
        }

        Vec3 next = position().add(getDeltaMovement());
        setPos(next.x, next.y, next.z);

        if (level().isClientSide) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.starshardTrail(position(), getDeltaMovement());
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ModParticles.RAINBOW_SPARK.get(), getX(), getY(), getZ(), 2, 0.05, 0.05, 0.05, 0.02);
        }
    }

    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        if (life > getLaunchDelay() && life < getLaunchDelay() + 74) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.starshardImpact(position());
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !CasterRules.spares(level(), shooter, target) && !ChromaticEchoManager.isFriendlyToEcho(getOwner(), target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide) {
            Entity target = result.getEntity();
            Entity owner = getOwner();
            if (owner instanceof LivingEntity livingOwner) {
                DamageSources.applyDamage(target, damage, ModSpells.STARSHARD_VOLLEY.get().getDamageSource(this, livingOwner));
                if (target instanceof LivingEntity victim) {
                    PrismaticSynergyHandler.applyRefraction(victim, 130, 1);
                }
            } else {
                target.hurt(ModDamageTypes.burn(level()), damage);
            }
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ModParticles.RAINBOW_SPARK.get(), getX(), getY(), getZ(), 10, 0.2, 0.2, 0.2, 0.1);
                playImpactSound(sl);
            }
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level() instanceof ServerLevel sl) {
            playImpactSound(sl);
            discard();
        }
    }

    private void playImpactSound(ServerLevel sl) {
        sl.playSound(null, getX(), getY(), getZ(), ModSounds.STARSHARD_IMPACT.get(), SoundSource.PLAYERS, 0.8F, 0.92F + random.nextFloat() * 0.16F);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
    }
}
