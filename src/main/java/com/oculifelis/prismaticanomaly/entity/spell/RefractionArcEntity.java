package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class RefractionArcEntity extends Entity {
    private static final EntityDataAccessor<Float> TARGET_DX = SynchedEntityData.defineId(RefractionArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_DY = SynchedEntityData.defineId(RefractionArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TARGET_DZ = SynchedEntityData.defineId(RefractionArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SPECTRUM = SynchedEntityData.defineId(RefractionArcEntity.class, EntityDataSerializers.BOOLEAN);

    public RefractionArcEntity(EntityType<? extends RefractionArcEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public RefractionArcEntity(Level level, double x0, double y0, double z0, double x1, double y1, double z1) {
        this(ModEntities.REFRACTION_ARC.get(), level);
        this.setPos(x0, y0, z0);
        this.entityData.set(TARGET_DX, (float) (x1 - x0));
        this.entityData.set(TARGET_DY, (float) (y1 - y0));
        this.entityData.set(TARGET_DZ, (float) (z1 - z0));
    }

    /** The longbow's shot splits into a band of colours; pylon arcs stay cyan. */
    public RefractionArcEntity spectrum() { this.entityData.set(SPECTRUM, true); return this; }
    public boolean isSpectrum() { return entityData.get(SPECTRUM); }

    public float getDx() { return entityData.get(TARGET_DX); }
    public float getDy() { return entityData.get(TARGET_DY); }
    public float getDz() { return entityData.get(TARGET_DZ); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TARGET_DX, 0.0F);
        builder.define(TARGET_DY, 1.0F);
        builder.define(TARGET_DZ, 0.0F);
        builder.define(SPECTRUM, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 10) discard();
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
