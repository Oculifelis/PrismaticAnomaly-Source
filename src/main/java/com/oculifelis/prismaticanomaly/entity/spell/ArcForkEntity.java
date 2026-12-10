package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The Chromatic Arcstorm forked arc: one short pixel bolt from a kill to the nearest mob. Visual only, never saved. */
public class ArcForkEntity extends Entity {
    private static final EntityDataAccessor<Float> TARGET_DX = SynchedEntityData.defineId(ArcForkEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_DY = SynchedEntityData.defineId(ArcForkEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_DZ = SynchedEntityData.defineId(ArcForkEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(ArcForkEntity.class, EntityDataSerializers.INT);

    public ArcForkEntity(EntityType<? extends ArcForkEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public ArcForkEntity(Level level, double x0, double y0, double z0, double x1, double y1, double z1, int life) {
        this(ModEntities.ARC_FORK.get(), level);
        this.setPos(x0, y0, z0);
        this.entityData.set(TARGET_DX, (float) (x1 - x0));
        this.entityData.set(TARGET_DY, (float) (y1 - y0));
        this.entityData.set(TARGET_DZ, (float) (z1 - z0));
        this.entityData.set(LIFE, Math.max(1, life));
    }

    public float getDx() { return entityData.get(TARGET_DX); }
    public float getDy() { return entityData.get(TARGET_DY); }
    public float getDz() { return entityData.get(TARGET_DZ); }
    public int getLife() { return entityData.get(LIFE); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TARGET_DX, 0.0F);
        builder.define(TARGET_DY, 1.0F);
        builder.define(TARGET_DZ, 0.0F);
        builder.define(LIFE, 3);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= getLife()) discard();
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
