package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class ChoirSlashEntity extends Entity {
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(ChoirSlashEntity.class, EntityDataSerializers.FLOAT);

    public ChoirSlashEntity(EntityType<? extends ChoirSlashEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public ChoirSlashEntity(Level level, float radius, float yRot) {
        this(ModEntities.CHOIR_SLASH.get(), level);
        this.entityData.set(RADIUS, radius);
        this.setYRot(yRot);
    }

    public float getRadius() { return this.entityData.get(RADIUS); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 5.5F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount == 1) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.choirCleave(position(), getYRot(), getRadius());
        if (!level().isClientSide && tickCount > 14) discard();
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
