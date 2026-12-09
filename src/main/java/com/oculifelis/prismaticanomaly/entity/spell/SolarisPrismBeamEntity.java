package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class SolarisPrismBeamEntity extends Entity {
    private static final EntityDataAccessor<Float> LENGTH =
            SynchedEntityData.defineId(SolarisPrismBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(SolarisPrismBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RELEASE_TICK =
            SynchedEntityData.defineId(SolarisPrismBeamEntity.class, EntityDataSerializers.INT);

    private int lastRefreshTick;
    private float previousVisualLength;
    private float visualLength;

    public SolarisPrismBeamEntity(EntityType<? extends SolarisPrismBeamEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public static SolarisPrismBeamEntity getOrCreate(Level level, LivingEntity owner, float length) {
        List<SolarisPrismBeamEntity> existing = level.getEntitiesOfClass(SolarisPrismBeamEntity.class,
                owner.getBoundingBox().inflate(6.0),
                e -> e.getOwnerId() == owner.getId() && e.isAlive());
        if (!existing.isEmpty()) {
            SolarisPrismBeamEntity active = existing.get(0);
            active.refresh(length);
            return active;
        }
        SolarisPrismBeamEntity created = new SolarisPrismBeamEntity(ModEntities.SOLARIS_PRISM_BEAM.get(), level);
        created.entityData.set(OWNER_ID, owner.getId());
        created.entityData.set(LENGTH, length);
        created.syncToOwner(owner);
        level.addFreshEntity(created);
        return created;
    }

    public void refresh(float length) {
        this.lastRefreshTick = this.tickCount;
        this.entityData.set(LENGTH, length);
        this.entityData.set(RELEASE_TICK, -1);
    }

    public float getLength() { return entityData.get(LENGTH); }
    public float visualLength(float partialTick) {
        return tickCount <= 1 ? getLength() : Mth.lerp(partialTick, previousVisualLength, visualLength);
    }

    public int getOwnerId() { return entityData.get(OWNER_ID); }
    public int getReleaseTick() { return entityData.get(RELEASE_TICK); }

    private void syncToOwner(LivingEntity owner) {
        Vec3 eye = owner.getEyePosition();
        this.setPos(eye.x, eye.y - 0.12, eye.z);
        this.setYRot(owner.getYRot());
        this.setXRot(owner.getXRot());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LENGTH, 20.0F);
        builder.define(OWNER_ID, -1);
        builder.define(RELEASE_TICK, -1);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            previousVisualLength = tickCount <= 1 ? getLength() : visualLength;
            visualLength = Mth.lerp(0.65F, previousVisualLength, getLength());
            return;
        }
        int oid = getOwnerId();
        if (oid >= 0 && level().getEntity(oid) instanceof LivingEntity owner && owner.isAlive()) {
            syncToOwner(owner);
        }
        if (tickCount - lastRefreshTick > 3 && getReleaseTick() < 0) {
            entityData.set(RELEASE_TICK, tickCount);
        }
        if (getReleaseTick() >= 0 && tickCount - getReleaseTick() > 7) {
            discard();
        }
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
