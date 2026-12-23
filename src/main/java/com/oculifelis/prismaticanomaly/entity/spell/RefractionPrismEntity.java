package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class RefractionPrismEntity extends Entity {
    public static final int ACTIVE_TICKS = 110;

    private static final EntityDataAccessor<Float> BEAM_DX = SynchedEntityData.defineId(RefractionPrismEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BEAM_DY = SynchedEntityData.defineId(RefractionPrismEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BEAM_DZ = SynchedEntityData.defineId(RefractionPrismEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> FIRE_STATE = SynchedEntityData.defineId(RefractionPrismEntity.class, EntityDataSerializers.INT); // 0=idle, 1=lock-on, 2=firing!
    private static final EntityDataAccessor<Float> HUE = SynchedEntityData.defineId(RefractionPrismEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SPAWN_DELAY = SynchedEntityData.defineId(RefractionPrismEntity.class, EntityDataSerializers.INT);

    private float damage = 10.5F;
    @Nullable private UUID ownerUuid;

    public RefractionPrismEntity(EntityType<? extends RefractionPrismEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public RefractionPrismEntity(Level level, LivingEntity owner, float damage, float hue, int spawnDelay) {
        this(ModEntities.REFRACTION_PRISM.get(), level);
        this.ownerUuid = owner.getUUID();
        this.damage = damage;
        this.entityData.set(HUE, hue);
        this.entityData.set(SPAWN_DELAY, spawnDelay);
    }

    public RefractionPrismEntity(Level level, LivingEntity owner, float damage, float hue) {
        this(level, owner, damage, hue, 0);
    }

    public int getFireState() { return entityData.get(FIRE_STATE); }
    public float getHue() { return entityData.get(HUE); }
    public int getSpawnDelay() { return entityData.get(SPAWN_DELAY); }
    public Vec3 getBeamVec() { return new Vec3(entityData.get(BEAM_DX), entityData.get(BEAM_DY), entityData.get(BEAM_DZ)); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BEAM_DX, 0.0F);
        builder.define(BEAM_DY, -1.0F);
        builder.define(BEAM_DZ, 1.0F);
        builder.define(FIRE_STATE, 0);
        builder.define(HUE, 0.0F);
        builder.define(SPAWN_DELAY, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        int delay = getSpawnDelay();
        int activeAge = tickCount - delay;
        if (activeAge < 0) return;

        // Fanfare arrival burst!
        if (activeAge == 0) {
            sl.playSound(null, blockPosition(), SoundEvents.SHULKER_BULLET_HIT, SoundSource.PLAYERS, 2.0F, 1.15F + getHue() * 0.55F);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY(), getZ(), 24, 0.65, 0.65, 0.65, 0.14);
            sl.sendParticles(ModParticles.NEON_RUNE.get(), getX(), getY(), getZ(), 10, 0.5, 0.5, 0.5, 0.08);
        }

        if (activeAge >= ACTIVE_TICKS) {
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY(), getZ(), 18, 0.4, 0.4, 0.4, 0.10);
            discard();
            return;
        }

        LivingEntity owner = ownerUuid != null && sl.getEntity(ownerUuid) instanceof LivingEntity le ? le : null;
        int cycle = activeAge % 16;
        if (activeAge >= 8 && (cycle == 0 || cycle == 5)) {
            AABB box = getBoundingBox().inflate(24.0);
            List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != owner && e.isAlive() && !e.isSpectator() && (owner == null || !e.isAlliedTo(owner)) && !CasterRules.spares(sl, ownerUuid, e));
            LivingEntity target = targets.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);

            if (target != null) {
                Vec3 to = target.getBoundingBox().getCenter().subtract(position());
                entityData.set(BEAM_DX, (float) to.x);
                entityData.set(BEAM_DY, (float) to.y);
                entityData.set(BEAM_DZ, (float) to.z);

                if (cycle == 0) {
                    // Phase A: Thin laser lock-on telegraph!
                    entityData.set(FIRE_STATE, 1);
                    sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.PLAYERS, 1.0F, 1.8F);
                } else {
                    // Phase B: High-energy refracted laser blast + 2 secondary split bounces!
                    entityData.set(FIRE_STATE, 2);
                    if (owner != null) {
                        DamageSources.applyDamage(target, damage, ModSpells.PRISM_BARRAGE.get().getDamageSource(this, owner));
                        PrismaticSynergyHandler.applyRefraction(target, 150, 1);
                    } else {
                        target.hurt(ModDamageTypes.burn(level()), damage);
                    }
                    sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.6F, 1.45F + getHue() * 0.35F);
                    sl.sendParticles(ModParticles.STAR_SPARK.get(), target.getX(), target.getY() + 1.0, target.getZ(), 16, 0.4, 0.5, 0.4, 0.16);

                    // Split-refract onto up to 2 nearby secondary targets!
                    int bounces = 0;
                    for (LivingEntity extra : targets) {
                        if (extra == target || extra.distanceToSqr(target) > 100.0) continue;
                        sl.addFreshEntity(new RefractionArcEntity(sl,
                                target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                                extra.getX(), extra.getY() + extra.getBbHeight() * 0.6, extra.getZ()));
                        if (owner != null) {
                            DamageSources.applyDamage(extra, damage * 0.6F, ModSpells.PRISM_BARRAGE.get().getDamageSource(this, owner));
                            PrismaticSynergyHandler.applyRefraction(extra, 140, 1);
                        }
                        if (++bounces >= 2) break;
                    }
                }
            } else {
                entityData.set(FIRE_STATE, 0);
            }
        } else if (cycle == 12) {
            entityData.set(FIRE_STATE, 0);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Damage", damage);
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
    }
}
