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

public class IridescentTendrilsEntity extends Entity {
    public static final int FADE_TICKS = 65;
    private static final EntityDataAccessor<Float> LENGTH =
            SynchedEntityData.defineId(IridescentTendrilsEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(IridescentTendrilsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RELEASE_TICK =
            SynchedEntityData.defineId(IridescentTendrilsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_0 =
            SynchedEntityData.defineId(IridescentTendrilsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_1 =
            SynchedEntityData.defineId(IridescentTendrilsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_2 =
            SynchedEntityData.defineId(IridescentTendrilsEntity.class, EntityDataSerializers.INT);

    private int lastRefreshTick = 0;

    public IridescentTendrilsEntity(EntityType<? extends IridescentTendrilsEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public static IridescentTendrilsEntity getOrCreate(Level level, LivingEntity owner, float length, List<LivingEntity> targets) {
        List<IridescentTendrilsEntity> existing = level.getEntitiesOfClass(IridescentTendrilsEntity.class,
                owner.getBoundingBox().inflate(6.0),
                e -> e.getOwnerId() == owner.getId() && e.isAlive());
        IridescentTendrilsEntity active;
        if (!existing.isEmpty()) {
            active = existing.get(0);
            active.refresh(length, targets);
        } else {
            active = new IridescentTendrilsEntity(ModEntities.IRIDESCENT_TENDRILS.get(), level);
            active.entityData.set(OWNER_ID, owner.getId());
            active.refresh(length, targets);
            active.syncToOwner(owner);
            level.addFreshEntity(active);
        }
        return active;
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

    public int getTargetId(int index) {
        return switch (index) {
            case 0 -> entityData.get(TARGET_0);
            case 1 -> entityData.get(TARGET_1);
            case 2 -> entityData.get(TARGET_2);
            default -> -1;
        };
    }

    private void syncToOwner(LivingEntity owner) {
        Vec3 eye = owner.getEyePosition();
        this.setPos(eye.x, eye.y - 0.25, eye.z);
        this.setYRot(owner.getYRot());
        this.setXRot(owner.getXRot());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LENGTH, 14.0F);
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
            if (level().isClientSide && getReleaseTick() < 0) rootClouds(owner);
        }
        if (!level().isClientSide) {
            if (tickCount - lastRefreshTick > 14 && getReleaseTick() < 0) { // the spell recasts every ~10 ticks
                entityData.set(RELEASE_TICK, tickCount);
            }
            if (getReleaseTick() >= 0 && tickCount - getReleaseTick() > FADE_TICKS) {
                discard();
            }
        }
    }

    /** Soft clouds at the six openings the renderer grows the tendrils from (same layout as the renderer). */
    private void rootClouds(LivingEntity owner) {
        Vec3 eye = owner.getEyePosition();
        Vec3 origin = new Vec3(eye.x, eye.y - 0.25, eye.z);
        Vec3 bodyForward = Vec3.directionFromRotation(0, owner.getYRot());
        Vec3 bodyRight = bodyForward.cross(new Vec3(0, 1, 0));
        float hue = tickCount * 0.012F;
        int count = 6;
        for (int i = 0; i < count; i++) {
            double ringAng = (i * Math.PI * 2.0 / count) + Math.PI / 6.0;
            Vec3 outward = bodyRight.scale(Math.cos(ringAng)).add(bodyForward.scale(Math.sin(ringAng)));
            Vec3 root = origin.add(outward.scale(0.92)).add(0, -0.28 - (i % 2) * 0.26, 0);
            int rgb = com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper.rainbowRgb(hue + i / (float) count);
            com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.tendrilRootCloud(root, outward, rgb, tickCount + i);
        }
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
