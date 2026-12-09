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

public class StarlightCanopyEntity extends Entity {
    public static final int FADE_TICKS = 30;
    /** Height of the vault above the aimed ground point. */
    public static final double HEIGHT = 13.8;
    /** Share of the gap to the aimed point closed each tick, on both sides. */
    private static final double FOLLOW = 0.35;
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(StarlightCanopyEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(StarlightCanopyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RELEASE_TICK =
            SynchedEntityData.defineId(StarlightCanopyEntity.class, EntityDataSerializers.INT);

    private int lastRefreshTick = 0;

    public StarlightCanopyEntity(EntityType<? extends StarlightCanopyEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public static StarlightCanopyEntity getOrCreate(Level level, LivingEntity owner, Vec3 centerPos, float radius) {
        List<StarlightCanopyEntity> existing = level.getEntitiesOfClass(StarlightCanopyEntity.class,
                owner.getBoundingBox().inflate(64.0),
                e -> e.getOwnerId() == owner.getId() && e.isAlive() && e.getReleaseTick() < 0);
        if (!existing.isEmpty()) {
            StarlightCanopyEntity active = existing.get(0);
            active.refresh(centerPos, radius);
            return active;
        }
        StarlightCanopyEntity created = new StarlightCanopyEntity(ModEntities.STARLIGHT_CANOPY.get(), level);
        created.entityData.set(OWNER_ID, owner.getId());
        created.setPos(centerPos.x, centerPos.y, centerPos.z);
        created.refresh(centerPos, radius);
        level.addFreshEntity(created);
        return created;
    }

    public void refresh(Vec3 targetPos, float radius) {
        this.lastRefreshTick = this.tickCount;
        this.entityData.set(RADIUS, radius);
        this.entityData.set(RELEASE_TICK, -1);
        // Smoothly track caster's target zone
        Vec3 cur = position();
        setPos(cur.x + (targetPos.x - cur.x) * FOLLOW, cur.y + (targetPos.y - cur.y) * FOLLOW, cur.z + (targetPos.z - cur.z) * FOLLOW);
    }

    /** Ends the vault for this caster now, starting the fade. */
    public static void releaseFor(Level level, LivingEntity owner) {
        for (StarlightCanopyEntity e : level.getEntitiesOfClass(StarlightCanopyEntity.class,
                owner.getBoundingBox().inflate(64.0), e -> e.getOwnerId() == owner.getId() && e.isAlive())) {
            if (e.getReleaseTick() < 0) e.entityData.set(RELEASE_TICK, e.tickCount);
        }
    }

    /** True while the client moves the vault itself from the caster's own aim, between server updates. */
    private boolean clientFollowing() {
        return level().isClientSide && getReleaseTick() < 0
                && level().getEntity(getOwnerId()) instanceof LivingEntity owner && owner.isAlive();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        // The server only nudges the vault; while the caster is aiming, the client steers it every tick.
        if (!clientFollowing()) super.lerpTo(x, y, z, yRot, xRot, steps);
    }

    public float getRadius() { return entityData.get(RADIUS); }
    public int getOwnerId() { return entityData.get(OWNER_ID); }
    public int getReleaseTick() { return entityData.get(RELEASE_TICK); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 16.5F);
        builder.define(OWNER_ID, -1);
        builder.define(RELEASE_TICK, -1);
    }

    @Override
    public void tick() {
        super.tick();
        if (clientFollowing() && level().getEntity(getOwnerId()) instanceof LivingEntity owner) {
            // Follow where the caster is looking each tick; the renderer blends between ticks.
            Vec3 ground = com.oculifelis.prismaticanomaly.spell.SpellTargeting.groundTarget(level(), owner, 36.0, 16.0);
            if (ground != null) {
                Vec3 to = ground.add(0, HEIGHT, 0);
                Vec3 cur = position();
                setPos(cur.x + (to.x - cur.x) * FOLLOW, cur.y + (to.y - cur.y) * FOLLOW, cur.z + (to.z - cur.z) * FOLLOW);
            }
        }
        if (!level().isClientSide) {
            if (tickCount - lastRefreshTick > 4 && getReleaseTick() < 0) {
                entityData.set(RELEASE_TICK, tickCount);
            }
            // Fade out briefly after channeling ends.
            if (getReleaseTick() >= 0 && tickCount - getReleaseTick() > FADE_TICKS) {
                discard();
            }
        }
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
