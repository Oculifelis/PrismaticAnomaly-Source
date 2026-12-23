package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModTags;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * A glass shard of the Thousand Facets. Small ones fly in the boss's Shard Spray; a fist (a cluster of shards, thrown
 * by the Facet Gauntlets finisher) is bigger and passes through every target in its path.
 */
public class FacetShardProjectile extends Projectile {
    private static final EntityDataAccessor<Boolean> FIST = SynchedEntityData.defineId(FacetShardProjectile.class, EntityDataSerializers.BOOLEAN);

    private float damage = 6.0F;
    private int maxLife = 60;
    private int life;
    private final IntSet hit = new IntOpenHashSet();

    public FacetShardProjectile(EntityType<? extends FacetShardProjectile> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public FacetShardProjectile(Level level, LivingEntity owner, float damage, boolean fist, int maxLife) {
        this(ModEntities.FACET_SHARD.get(), level);
        setOwner(owner);
        this.damage = damage;
        this.maxLife = maxLife;
        entityData.set(FIST, fist);
    }

    public boolean isFist() {
        return entityData.get(FIST);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FIST, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (++life > maxLife) {
            discard();
            return;
        }
        if (!level().isClientSide) {
            HitResult result = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (result.getType() != HitResult.Type.MISS) onHit(result);
            if (isRemoved()) return;
        }
        Vec3 motion = getDeltaMovement();
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        ProjectileUtil.rotateTowardsMovement(this, 1.0F);
        if (level() instanceof ServerLevel sl && tickCount % 2 == 0) {
            sl.sendParticles(ModParticles.RAINBOW_SPARK.get(), getX(), getY(), getZ(), isFist() ? 3 : 1, 0.05, 0.05, 0.05, 0.01);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        if (target == owner || hit.contains(target.getId())) return false;
        if (target instanceof PartEntity<?> part && part.getParent() == owner) return false;
        // the boss's own glass walls let its shards through
        if (target instanceof FacetGlassWallEntity) return false;
        if (owner != null && (target.isAlliedTo(owner) || ModTags.Entities.areKin(owner, target))) return false;
        return target.isAlive() && target.isPickable() && !target.isSpectator();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!(level() instanceof ServerLevel sl)) return;
        Entity target = result.getEntity();
        hit.add(target.getId());
        Entity owner = getOwner();
        boolean hurt = target.hurt(ModDamageTypes.refraction(sl, this, owner), damage);
        if (hurt && target instanceof LivingEntity victim) PrismaticSynergyHandler.applyRefraction(victim, 130, 1);
        sl.sendParticles(ModParticles.RAINBOW_SPARK.get(), getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.1);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.HOSTILE, 0.8F, 1.2F + random.nextFloat() * 0.3F);
        if (!isFist()) discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.5F, 1.4F + random.nextFloat() * 0.3F);
            sl.sendParticles(ModParticles.RAINBOW_SPARK.get(), getX(), getY(), getZ(), 6, 0.15, 0.15, 0.15, 0.08);
            discard();
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
        tag.putInt("MaxLife", maxLife);
        tag.putBoolean("Fist", isFist());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getFloat("Damage");
        maxLife = tag.contains("MaxLife") ? tag.getInt("MaxLife") : 60;
        entityData.set(FIST, tag.getBoolean("Fist"));
    }
}
