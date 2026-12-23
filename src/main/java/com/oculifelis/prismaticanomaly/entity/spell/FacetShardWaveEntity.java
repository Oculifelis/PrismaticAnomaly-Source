package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModTags;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Shard Wave: a rolling line of glass shards across the floor. It hits anything standing in its path once; a jump or
 * a side step dodges it. Moves the same way on both sides from its yaw and speed.
 */
public class FacetShardWaveEntity extends Entity {
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(FacetShardWaveEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(FacetShardWaveEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(FacetShardWaveEntity.class, EntityDataSerializers.INT);
    /** How high above the wave a foot must be to clear it. */
    public static final double CLEAR_HEIGHT = 0.7;

    private @Nullable LivingEntity owner;
    private float damage;
    private final IntSet hit = new IntOpenHashSet();

    public FacetShardWaveEntity(EntityType<? extends FacetShardWaveEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public FacetShardWaveEntity(Level level, LivingEntity owner, Vec3 from, Vec3 dir, float damage, float length, float speed, float width) {
        this(ModEntities.FACET_SHARD_WAVE.get(), level);
        this.owner = owner;
        this.damage = damage;
        setPos(from.x, from.y, from.z);
        setYRot((float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F);
        entityData.set(SPEED, speed);
        entityData.set(WIDTH, width);
        entityData.set(LIFE, Math.max(1, Math.round(length / speed)));
    }

    public float waveWidth() { return entityData.get(WIDTH); }
    public int lifeTicks() { return entityData.get(LIFE); }

    public Vec3 direction() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPEED, 0.6F);
        builder.define(WIDTH, 6.0F);
        builder.define(LIFE, 30);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 step = direction().scale(entityData.get(SPEED));
        setPos(getX() + step.x, getY(), getZ() + step.z);
        if (!(level() instanceof ServerLevel sl)) return;
        if (tickCount > lifeTicks()) {
            discard();
            return;
        }
        Vec3 dir = direction();
        Vec3 across = new Vec3(-dir.z, 0, dir.x);
        double half = waveWidth() * 0.5;
        AABB box = getBoundingBox().inflate(half + 1, 2, half + 1);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != owner && e.isAlive() && !e.isSpectator()
                && !(e instanceof Player p && p.isCreative()) && !hit.contains(e.getId()) && !ModTags.Entities.areKin(owner, e))) {
            Vec3 rel = e.position().subtract(position());
            double along = rel.dot(dir);
            double side = Math.abs(rel.dot(across));
            double up = e.getY() - getY();
            if (Math.abs(along) <= 0.9 + e.getBbWidth() * 0.5 && side <= half && up > -1.0 && up < CLEAR_HEIGHT) {
                hit.add(e.getId());
                if (e.hurt(ModDamageTypes.refraction(sl, this, owner), damage)) {
                    PrismaticSynergyHandler.applyRefraction(e, 130, 1);
                }
            }
        }
    }

    @Override
    public boolean isPickable() {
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
