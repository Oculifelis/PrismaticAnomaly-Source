package com.oculifelis.prismaticanomaly.entity.spell;

import net.minecraft.world.entity.player.Player;
import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import net.minecraft.core.particles.ParticleTypes;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.registry.ModTags;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class SupernovaRiftEntity extends Entity {
    public static final int CONVERGE_TICK = 32;
    public static final int SILENCE_TICK = 53;
    public static final int DETONATE_TICK = 60;
    public static final int SCAR_TICKS = 106;
    /** The blast itself runs five seconds, then everything is gone within one more. */
    public static final int AFTERMATH_TICK = DETONATE_TICK + 100;
    public static final int END_TICK = AFTERMATH_TICK + 14;

    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(SupernovaRiftEntity.class, EntityDataSerializers.FLOAT);

    private float damage = 52.0F;
    private int age = 0;
    @Nullable private UUID ownerUuid;

    public SupernovaRiftEntity(EntityType<? extends SupernovaRiftEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public SupernovaRiftEntity(Level level, LivingEntity owner, float damage, float radius) {
        this(ModEntities.SUPERNOVA_RIFT.get(), level);
        this.ownerUuid = owner.getUUID();
        this.damage = damage;
        this.entityData.set(RADIUS, radius);
    }

    public float getRadius() { return this.entityData.get(RADIUS); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 16.0F);
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        float radius = getRadius();
        if (!(level() instanceof ServerLevel sl)) return;

        LivingEntity owner = ownerUuid != null && sl.getEntity(ownerUuid) instanceof LivingEntity le ? le : null;
        AABB box = new AABB(getX() - radius * 1.4, getY() - 8.0, getZ() - radius * 1.4,
                getX() + radius * 1.4, getY() + 26.0, getZ() + radius * 1.4);
        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && !e.getType().is(ModTags.Entities.RIFT_IMMUNE) && (owner == null || !e.isAlliedTo(owner)) && !(e instanceof Player p && p.isCreative())
                        && !CasterRules.spares(sl, ownerUuid, e));

        // Phase 1: 7 Ascending Sky Circles lock in with rising harmonic chimes
        if (age == 4 || age == 12 || age == 20 || age == 28 || age == 36 || age == 44 || age == 52) {
            float pitch = 0.65F + (age / 60.0F);
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 4.5F, pitch);
            sl.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.5F, 0.5F + pitch * 0.2F);
        }

        // Phase 1 & 2: Gravitational suspension & inward spiral pull
        if (age < SILENCE_TICK) {
            float pullScale = age < CONVERGE_TICK ? 0.14F : 0.34F;
            for (LivingEntity target : targets) {
                Vec3 liftTarget = position().add(0, age < CONVERGE_TICK ? 1.5 : 5.5, 0);
                Vec3 pull = liftTarget.subtract(target.position()).normalize().scale(pullScale);
                target.setDeltaMovement(target.getDeltaMovement().add(pull));
                target.hurtMarked = true;
            }
            if (age % 2 == 0) {
                for (int i = 0; i < 18; i++) {
                    double ang = (age * 0.18) + (i * Math.PI / 9.0);
                    sl.sendParticles(ModParticles.NEON_RUNE.get(),
                            getX() + Math.cos(ang) * radius, getY() + 0.6, getZ() + Math.sin(ang) * radius,
                            1, 0, 0.35, 0, 0.06);
                }
            }
        } else if (age == SILENCE_TICK) {
            // Phase 3: Eerie split-second collapse hush before nuclear release!
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 5.0F, 0.45F);
        } else if (age == DETONATE_TICK) {
            // Phase 4: CATACLYSMIC SUPERNOVA DETONATION!
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 8.0F, 0.45F);
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 8.0F, 0.5F);
            sl.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 8.0F, 0.6F);
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 6.0F, 0.45F);
            sl.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 6.0F, 0.55F);
            sl.sendParticles(ModParticles.PRISMATIC_EYE.get(), getX(), getY() + 8.0, getZ(), 48, radius * 0.6, 5.0, radius * 0.6, 0.18);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 4.0, getZ(), 520, radius * 0.8, 7.0, radius * 0.8, 0.52);
            sl.sendParticles(ModParticles.NEON_RUNE.get(), getX(), getY() + 2.0, getZ(), 220, radius * 0.8, 3.0, radius * 0.8, 0.34);

            // The fading rift scar follows the expanding shell.
            PrismaticAfterburnEntity.spawn(sl, getX(), getY(), getZ(), radius * 1.45F, SCAR_TICKS, 0xFF3CA6, PrismaticAfterburnEntity.STYLE_RIFT_TEAR);

            for (LivingEntity target : targets) {
                target.addEffect(new MobEffectInstance(ModEffects.VOID_BURN, 280, 2));
                if (owner != null) {
                    DamageSources.applyDamage(target, damage * 1.55F, ModSpells.SUPERNOVA_APOTHEOSIS.get().getDamageSource(this, owner));
                    PrismaticSynergyHandler.detonateRefraction(sl, owner, target, damage * 1.2F, 14.0);
                } else {
                    target.hurt(ModDamageTypes.burn(level()), damage * 1.55F);
                }
                Vec3 blast = target.position().subtract(position()).normalize().scale(2.5).add(0, 1.15, 0);
                target.setDeltaMovement(blast);
                target.hurtMarked = true;
            }
        } else if (age > DETONATE_TICK && age < AFTERMATH_TICK) {
            // The fireball keeps burning: rolling rumbles, rising embers and heat that hurts anyone left inside.
            float post = (float) (age - DETONATE_TICK) / (AFTERMATH_TICK - DETONATE_TICK);
            if (age % 20 == 0) {
                sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 5.0F, 0.5F + post * 0.2F);
            }
            if (age % 2 == 0) {
                float fireY = 2.0F + post * radius * 1.4F;
                int count = (int) (30 * (1.0F - post)) + 6;
                sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + fireY, getZ(), count, radius * 0.45, radius * 0.35, radius * 0.45, 0.08);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + fireY + radius * 0.4, getZ(), count / 2, radius * 0.5, radius * 0.25, radius * 0.5, 0.03);
                sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 1.0, getZ(), count, radius * 0.9, 0.6, radius * 0.9, 0.25);
            }
            if ((age - DETONATE_TICK) % 10 == 8 && post < 0.7F) {
                for (LivingEntity target : targets) {
                    if (target.distanceToSqr(this) > radius * radius) continue;
                    if (owner != null) {
                        DamageSources.applyDamage(target, damage * 0.08F, ModSpells.SUPERNOVA_APOTHEOSIS.get().getDamageSource(this, owner));
                    } else {
                        target.hurt(ModDamageTypes.burn(level()), damage * 0.08F);
                    }
                }
            }
        } else if (age >= AFTERMATH_TICK && age < END_TICK) {
            if (age % 4 == 0) {
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + radius * 1.6, getZ(), 6, radius * 0.6, radius * 0.3, radius * 0.6, 0.02);
            }
        } else if (age >= END_TICK) {
            discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        damage = tag.getFloat("Damage");
        if (tag.contains("Radius")) entityData.set(RADIUS, tag.getFloat("Radius"));
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        age = tag.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Damage", damage);
        tag.putFloat("Radius", getRadius());
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("Age", age);
    }
}
