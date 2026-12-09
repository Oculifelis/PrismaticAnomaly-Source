package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;

/**
 * One block-wide piece of the Thousand Facets' Glass Wall. Solid to players, mobs and projectiles for its lifetime,
 * then it shatters. It never places or changes blocks.
 */
public class FacetGlassWallEntity extends Entity {
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(FacetGlassWallEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(FacetGlassWallEntity.class, EntityDataSerializers.INT);

    public FacetGlassWallEntity(EntityType<? extends FacetGlassWallEntity> type, Level level) {
        super(type, level);
    }

    public FacetGlassWallEntity(Level level, float height, int lifeTicks) {
        this(ModEntities.FACET_GLASS_WALL.get(), level);
        entityData.set(HEIGHT, height);
        entityData.set(LIFE, lifeTicks);
        refreshDimensions();
    }

    public float wallHeight() {
        return entityData.get(HEIGHT);
    }

    public int lifeTicks() {
        return entityData.get(LIFE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HEIGHT, 3.0F);
        builder.define(LIFE, 100);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (HEIGHT.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(1.0F, wallHeight());
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= lifeTicks()) {
            if (level() instanceof ServerLevel sl) {
                sl.playSound(null, getX(), getY() + 1, getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.7F, 0.9F + random.nextFloat() * 0.3F);
            }
            discard();
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // glass of the boss: blows and shots glance off
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
