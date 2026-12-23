package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** Acid crater: a pool of bubbling rainbow acid that corrodes anything standing in it, then surges. */
public class ChromaticCrucibleEntity extends Entity {
    public static final int BUILDUP_END = 38;
    public static final int MAX_DURATION = 138; // 5.5 seconds of escalating corrosion + explosive finale!

    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(ChromaticCrucibleEntity.class, EntityDataSerializers.FLOAT);

    private float damage = 11.0F;
    private int amplifier = 1;
    private int age = 0;
    @Nullable private UUID ownerUuid;

    public ChromaticCrucibleEntity(EntityType<? extends ChromaticCrucibleEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public ChromaticCrucibleEntity(Level level, LivingEntity owner, float damage, float radius, int amplifier) {
        this(ModEntities.CHROMATIC_CRUCIBLE.get(), level);
        this.ownerUuid = owner.getUUID();
        this.damage = damage;
        this.entityData.set(RADIUS, Math.max(5.5F, radius));
        this.amplifier = amplifier;
    }

    public float getRadius() { return this.entityData.get(RADIUS); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 6.5F);
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (!(level() instanceof ServerLevel sl)) return;

        float r = getRadius();
        LivingEntity owner = ownerUuid != null && sl.getEntity(ownerUuid) instanceof LivingEntity le ? le : null;
        AABB box = new AABB(getX() - r, getY() - 2.5, getZ() - r, getX() + r, getY() + 6.5, getZ() + r);
        List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && (owner == null || !e.isAlliedTo(owner)) && !CasterRules.spares(sl, ownerUuid, e));

        // Every 12 ticks: Erupt caustic geysers under enemies, strip resistance/armor, stack Void Burn & Refraction!
        if (age >= BUILDUP_END && age % 12 == 0 && age < MAX_DURATION) {
            sl.playSound(null, blockPosition(), SoundEvents.LAVA_POP, SoundSource.PLAYERS, 1.8F, 1.35F);
            for (LivingEntity v : victims) {
                v.addEffect(new MobEffectInstance(ModEffects.VOID_BURN, 100, amplifier));
                v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
                PrismaticSynergyHandler.applyRefraction(v, 140, 1);
                if (owner != null) {
                    DamageSources.applyDamage(v, damage * 0.55F, ModSpells.CHROMATIC_CRUCIBLE.get().getDamageSource(this, owner));
                } else {
                    v.hurt(ModDamageTypes.burn(level()), damage * 0.55F);
                }
                // An acid geyser bursts up under each enemy and rains back down.
                sl.sendParticles(ModParticles.STAR_SPARK.get(), v.getX(), v.getY() + 0.5, v.getZ(), 10, 0.35, 1.2, 0.35, 0.12);
                sl.sendParticles(ParticleTypes.SPLASH, v.getX(), getY() + 0.4, v.getZ(), 30, 0.4, 0.6, 0.4, 0.4);
                sl.sendParticles(acidDust(sl), v.getX(), getY() + 1.5, v.getZ(), 10, 0.5, 1.2, 0.5, 0.0);
                sl.addFreshEntity(new RefractionArcEntity(sl, v.getX(), getY() + 0.2, v.getZ(), v.getX(), v.getY() + 3.5, v.getZ()));
            }
        }

        // Bubbling, splashing acid: pops, thrown droplets, and spray around anything wading through.
        if (age % 3 == 0) {
            double ang = sl.random.nextDouble() * Math.PI * 2.0;
            double dist = Math.sqrt(sl.random.nextDouble()) * r * 0.85;
            double x = getX() + Math.cos(ang) * dist, z = getZ() + Math.sin(ang) * dist;
            sl.sendParticles(ParticleTypes.SPLASH, x, getY() + 0.25, z, 6, 0.2, 0.05, 0.2, 0.1);
            sl.sendParticles(acidDust(sl), x, getY() + 0.3, z, 2, 0.15, 0.1, 0.15, 0.0);
        }
        if (age % 7 == 0) {
            sl.playSound(null, getX(), getY() + 0.3, getZ(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 1.2F, 0.7F + sl.random.nextFloat() * 0.6F);
        }
        if (age % 11 == 0) {
            sl.playSound(null, getX(), getY() + 0.3, getZ(), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.PLAYERS, 0.8F, 1.3F);
        }
        for (LivingEntity v : victims) {
            double sx = v.getX() - v.xo, sz = v.getZ() - v.zo;
            if (sx * sx + sz * sz < 0.0009) continue;
            if (age % 2 == 0) {
                sl.sendParticles(ParticleTypes.SPLASH, v.getX(), getY() + 0.3, v.getZ(), 10, v.getBbWidth() * 0.5, 0.1, v.getBbWidth() * 0.5, 0.2);
                sl.sendParticles(acidDust(sl), v.getX(), getY() + 0.5, v.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
            }
            if ((age + v.getId()) % 9 == 0) {
                sl.playSound(null, v.getX(), getY() + 0.3, v.getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.6F, 1.1F + sl.random.nextFloat() * 0.3F);
            }
        }

        // Finale: Corrosive Supernova Detonation + Acidic Ground Afterburn!
        if (age >= MAX_DURATION) {
            sl.playSound(null, blockPosition(), ModSounds.CHROMATIC_CRUCIBLE_ERUPT.get(), SoundSource.PLAYERS, 3.0F, 0.85F);
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.2F, 1.3F);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 1.5, getZ(), 90, r * 0.65, 2.2, r * 0.65, 0.25);
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5, getZ(), 160, r * 0.6, 0.8, r * 0.6, 0.6);
            for (int i = 0; i < 40; i++) sl.sendParticles(acidDust(sl), getX(), getY() + 2.0, getZ(), 1, r * 0.5, 2.0, r * 0.5, 0.0);
            sl.playSound(null, blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 2.0F, 0.8F);
            PrismaticAfterburnEntity.spawn(sl, getX(), getY(), getZ(), r * 1.25F, 240, 0x2CEFA8, PrismaticAfterburnEntity.STYLE_HEX_CRYSTAL);

            for (LivingEntity v : victims) {
                if (owner != null) {
                    DamageSources.applyDamage(v, damage * 1.45F, ModSpells.CHROMATIC_CRUCIBLE.get().getDamageSource(this, owner));
                    PrismaticSynergyHandler.detonateRefraction(sl, owner, v, damage, 10.0);
                } else {
                    v.hurt(ModDamageTypes.burn(level()), damage * 1.45F);
                }
                v.setDeltaMovement(v.getDeltaMovement().add(0, 0.75, 0));
                v.hurtMarked = true;
            }
            discard();
        }
    }

    /** Rainbow dust tinted toward acid green. */
    private static DustParticleOptions acidDust(ServerLevel sl) {
        int rgb = RAINBOW[sl.random.nextInt(RAINBOW.length)];
        return new DustParticleOptions(new Vector3f(((rgb >> 16) & 0xFF) / 255F, ((rgb >> 8) & 0xFF) / 255F, (rgb & 0xFF) / 255F), 1.3F);
    }

    private static final int[] RAINBOW = {0x2CEFA8, 0x2BE8FF, 0xFF3CA6, 0xFFD86B, 0x9B5CFF, 0x7CFF6B};

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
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
