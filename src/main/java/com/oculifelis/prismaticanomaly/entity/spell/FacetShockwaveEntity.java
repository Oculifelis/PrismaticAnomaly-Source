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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Ground Pound ring: a shockwave that spreads across the floor and hits anything standing on it once. Jumping over the
 * edge as it passes dodges it.
 */
public class FacetShockwaveEntity extends Entity {
    private static final EntityDataAccessor<Float> MAX_RADIUS = SynchedEntityData.defineId(FacetShockwaveEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(FacetShockwaveEntity.class, EntityDataSerializers.FLOAT);
    public static final double BAND = 0.9;

    private @Nullable LivingEntity owner;
    private float damage;
    private final IntSet hit = new IntOpenHashSet();

    public FacetShockwaveEntity(EntityType<? extends FacetShockwaveEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public FacetShockwaveEntity(Level level, LivingEntity owner, Vec3 centre, float damage, float maxRadius, float speed) {
        this(ModEntities.FACET_SHOCKWAVE.get(), level);
        this.owner = owner;
        this.damage = damage;
        setPos(centre.x, centre.y, centre.z);
        entityData.set(MAX_RADIUS, maxRadius);
        entityData.set(SPEED, speed);
    }

    public float maxRadius() { return entityData.get(MAX_RADIUS); }

    public float radius(float partialTick) {
        return (tickCount + partialTick) * entityData.get(SPEED);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MAX_RADIUS, 10.0F);
        builder.define(SPEED, 0.5F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        float r = radius(0);
        if (r > maxRadius() + BAND) {
            discard();
            return;
        }
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r + 1.5, 2.0, r + 1.5),
                e -> e != owner && e.isAlive() && !e.isSpectator() && !(e instanceof Player p && p.isCreative()) && !hit.contains(e.getId()) && !ModTags.Entities.areKin(owner, e))) {
            double dx = e.getX() - getX(), dz = e.getZ() - getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            double up = e.getY() - getY();
            if (Math.abs(d - r) <= BAND + e.getBbWidth() * 0.5 && up > -1.0 && up < 0.6) {
                hit.add(e.getId());
                if (e.hurt(ModDamageTypes.refraction(sl, this, owner), damage)) {
                    PrismaticSynergyHandler.applyRefraction(e, 130, 1);
                    e.push(dx / Math.max(0.1, d) * 0.6, 0.35, dz / Math.max(0.1, d) * 0.6);
                    e.hurtMarked = true;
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
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
