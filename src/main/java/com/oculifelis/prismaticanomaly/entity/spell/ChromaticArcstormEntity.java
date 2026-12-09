package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ChromaticArcstormEntity extends Entity {
    /** Short fade after the cast ends, so the storm goes out at once instead of lingering. */
    public static final int FADE_TICKS = 5;
    /** Released when the cast has not refreshed it for this many ticks (dropped casts, lost owner). */
    private static final int REFRESH_TIMEOUT = 4;
    private static final EntityDataAccessor<Float> LENGTH =
            SynchedEntityData.defineId(ChromaticArcstormEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(ChromaticArcstormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RELEASE_TICK =
            SynchedEntityData.defineId(ChromaticArcstormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_0 =
            SynchedEntityData.defineId(ChromaticArcstormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_1 =
            SynchedEntityData.defineId(ChromaticArcstormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_2 =
            SynchedEntityData.defineId(ChromaticArcstormEntity.class, EntityDataSerializers.INT);

    private int lastRefreshTick = 0;

    public ChromaticArcstormEntity(EntityType<? extends ChromaticArcstormEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public static ChromaticArcstormEntity getOrCreate(Level level, LivingEntity owner, float length, List<LivingEntity> targets) {
        List<ChromaticArcstormEntity> existing = level.getEntitiesOfClass(ChromaticArcstormEntity.class,
                owner.getBoundingBox().inflate(6.0),
                e -> e.getOwnerId() == owner.getId() && e.isAlive() && e.getReleaseTick() < 0);
        ChromaticArcstormEntity active;
        if (!existing.isEmpty()) {
            active = existing.get(0);
            active.refresh(length, targets);
        } else {
            active = new ChromaticArcstormEntity(ModEntities.CHROMATIC_ARCSTORM.get(), level);
            active.entityData.set(OWNER_ID, owner.getId());
            active.refresh(length, targets);
            active.syncToOwner(owner);
            level.addFreshEntity(active);
        }
        return active;
    }

    /** Puts out every storm this caster is holding, starting the short fade now. */
    public static void releaseFor(Level level, LivingEntity owner) {
        for (ChromaticArcstormEntity e : level.getEntitiesOfClass(ChromaticArcstormEntity.class,
                owner.getBoundingBox().inflate(8.0), e -> e.getOwnerId() == owner.getId() && e.isAlive())) {
            if (e.getReleaseTick() < 0) e.entityData.set(RELEASE_TICK, e.tickCount);
        }
    }

    public void refresh(float length, List<LivingEntity> targets) {
        this.lastRefreshTick = this.tickCount;
        this.entityData.set(LENGTH, length);
        this.entityData.set(RELEASE_TICK, -1);
        this.entityData.set(TARGET_0, targets.size() > 0 ? targets.get(0).getId() : -1);
        this.entityData.set(TARGET_1, targets.size() > 1 ? targets.get(1).getId() : -1);
        this.entityData.set(TARGET_2, targets.size() > 2 ? targets.get(2).getId() : -1);
    }

    public float getLength() { return entityData.get(LENGTH); }
    public int getOwnerId() { return entityData.get(OWNER_ID); }
    public int getReleaseTick() { return entityData.get(RELEASE_TICK); }

    public int getTargetId(int idx) {
        return switch (idx) {
            case 0 -> entityData.get(TARGET_0);
            case 1 -> entityData.get(TARGET_1);
            case 2 -> entityData.get(TARGET_2);
            default -> -1;
        };
    }

    private void syncToOwner(LivingEntity owner) {
        Vec3 eye = owner.getEyePosition();
        this.setPos(eye.x, eye.y - 0.22, eye.z);
        this.setYRot(owner.getYRot());
        this.setXRot(owner.getXRot());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LENGTH, 26.0F);
        builder.define(OWNER_ID, -1);
        builder.define(RELEASE_TICK, -1);
        builder.define(TARGET_0, -1);
        builder.define(TARGET_1, -1);
        builder.define(TARGET_2, -1);
    }

    @Override
    public void tick() {
        super.tick();
        int oid = getOwnerId();
        if (oid >= 0 && level().getEntity(oid) instanceof LivingEntity owner && owner.isAlive()) {
            syncToOwner(owner);
        }
        if (level().isClientSide && getReleaseTick() < 0) {
            net.minecraft.world.phys.Vec3 look = net.minecraft.world.phys.Vec3.directionFromRotation(getXRot(), getYRot());
            com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.arcCrackle(position(), look, getLength() * 0.6F);
            if (tickCount % 2 == 0) {
                for (int i = 0; i < 3; i++) {
                    int id = getTargetId(i);
                    if (id >= 0 && level().getEntity(id) instanceof LivingEntity t) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.arcStrike(t.getBoundingBox().getCenter());
                }
            }
        }
        if (!level().isClientSide) {
            if (tickCount - lastRefreshTick > REFRESH_TIMEOUT && getReleaseTick() < 0) {
                entityData.set(RELEASE_TICK, tickCount);
            }
            if (getReleaseTick() >= 0 && tickCount - getReleaseTick() > FADE_TICKS) {
                discard();
            }
        }
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
