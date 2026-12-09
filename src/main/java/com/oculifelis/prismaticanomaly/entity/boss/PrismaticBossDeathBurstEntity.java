package com.oculifelis.prismaticanomaly.entity.boss;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A tracked, short-lived effect with no collision, damage or terrain interaction. */
public final class PrismaticBossDeathBurstEntity extends Entity {
    private static final EntityDataAccessor<Byte> STYLE = SynchedEntityData.defineId(PrismaticBossDeathBurstEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> GROUND = SynchedEntityData.defineId(PrismaticBossDeathBurstEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(PrismaticBossDeathBurstEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> LIFETIME = SynchedEntityData.defineId(PrismaticBossDeathBurstEntity.class, EntityDataSerializers.INT);

    public PrismaticBossDeathBurstEntity(EntityType<? extends PrismaticBossDeathBurstEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    static void spawn(ServerLevel level, PrismaticBossEntity boss) {
        Vec3 center = boss.deathCore();
        Vec3 floor = center.add(0, -64, 0);
        var hit = level.clip(new ClipContext(center, floor, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss));
        PrismaticBossDeathBurstEntity effect = new PrismaticBossDeathBurstEntity(ModEntities.PRISMATIC_BOSS_DEATH_BURST.get(), level);
        effect.setPos(center);
        effect.entityData.set(STYLE, (byte) boss.deathStyle().ordinal());
        float ground = hit.getType() == HitResult.Type.MISS ? Float.NaN : (float) (hit.getLocation().y + 0.08 - center.y);
        effect.entityData.set(GROUND, ground);
        effect.entityData.set(START, level.getGameTime());
        effect.entityData.set(LIFETIME, boss.deathStyle().burstLifetime());
        effect.setYRot(boss.getYRot());
        level.addFreshEntity(effect);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STYLE, (byte) 0).define(GROUND, Float.NaN).define(START, 0L).define(LIFETIME, 60);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSquared) {
        return distanceSquared < 96 * 96;
    }

    public BossDeathStyle style() { return BossDeathStyle.byIndex(entityData.get(STYLE)); }
    public float ground() { return entityData.get(GROUND); }
    public int lifetime() { return entityData.get(LIFETIME); }
    public int age() { return (int) Math.max(0, level().getGameTime() - entityData.get(START)); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && age() >= lifetime()) discard();
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
}
