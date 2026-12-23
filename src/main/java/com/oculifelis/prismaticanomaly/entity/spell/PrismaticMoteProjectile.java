package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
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

/**
 * Enemy-only Prismatic shots. They fly dead straight (no homing, no gravity) so a player can sidestep them.
 * ORB: a slow, fat energy ball. BOLT: one round of a rapid burst, fast and thin.
 */
public class PrismaticMoteProjectile extends Projectile {
    public static final int ORB = 0;
    public static final int BOLT = 1;

    /** Energy ball: blocks per tick, damage, lifetime in ticks. */
    public static final float ORB_SPEED = 0.45F, ORB_DAMAGE = 3.0F;
    public static final int ORB_LIFE = 90;
    /** Burst bolt: blocks per tick, damage per bolt, lifetime in ticks. */
    public static final float BOLT_SPEED = 0.6F, BOLT_DAMAGE = 1.0F;
    public static final int BOLT_LIFE = 55;

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(PrismaticMoteProjectile.class, EntityDataSerializers.INT);

    private float damage = ORB_DAMAGE;
    private int life = 0;

    public PrismaticMoteProjectile(EntityType<? extends PrismaticMoteProjectile> type, Level level) {
        super(type, level);
    }

    private PrismaticMoteProjectile(Level level, LivingEntity owner, int kind) {
        this(ModEntities.PRISMATIC_MOTE.get(), level);
        setOwner(owner);
        entityData.set(KIND, kind);
        damage = kind == BOLT ? BOLT_DAMAGE : ORB_DAMAGE;
    }

    /** Fires one shot from {@code from} straight at where {@code target} is now, with a little spread. */
    public static PrismaticMoteProjectile fire(ServerLevel level, LivingEntity owner, Vec3 from, LivingEntity target, int kind, float spreadDeg) {
        PrismaticMoteProjectile p = new PrismaticMoteProjectile(level, owner, kind);
        p.setPos(from.x, from.y, from.z);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(from).normalize();
        if (spreadDeg > 0) {
            float s = (float) Math.toRadians(spreadDeg);
            aim = aim.yRot((level.random.nextFloat() - 0.5F) * 2.0F * s).xRot((level.random.nextFloat() - 0.5F) * 2.0F * s);
        }
        p.setDeltaMovement(aim.scale(kind == BOLT ? BOLT_SPEED : ORB_SPEED));
        level.addFreshEntity(p);
        if (kind == BOLT) {
            level.playSound(null, from.x, from.y, from.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 0.7F, 1.7F + level.random.nextFloat() * 0.3F);
        } else {
            level.playSound(null, from.x, from.y, from.z, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
        return p;
    }

    public int getKind() { return entityData.get(KIND); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, ORB);
    }

    @Override
    public void tick() {
        super.tick();
        if (++life > (getKind() == BOLT ? BOLT_LIFE : ORB_LIFE)) {
            if (!level().isClientSide) discard();
            return;
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            onHit(hit);
            if (isRemoved()) return;
        }
        Vec3 next = position().add(getDeltaMovement());
        setPos(next.x, next.y, next.z);
        if (level() instanceof ServerLevel sl && (getKind() == ORB || life % 2 == 0)) {
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY(), getZ(), 1, 0.04, 0.04, 0.04, 0.01);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        if (owner != null && (target == owner || target.isAlliedTo(owner))) return false;
        // enemy shots pass through other Prismatic shots and the casters' own kind
        if (owner != null && target.getType() == owner.getType()) return false;
        // and the creatures that guard the same places
        if (com.oculifelis.prismaticanomaly.registry.ModTags.Entities.areKin(owner, target)) return false;
        return super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide) return;
        result.getEntity().hurt(ModDamageTypes.refraction(level(), this, getOwner()), damage);
        burst();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!level().isClientSide) burst();
    }

    private void burst() {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY(), getZ(), getKind() == BOLT ? 3 : 9, 0.15, 0.15, 0.15, 0.08);
            if (getKind() == ORB) {
                sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 0.9F, 1.3F);
            }
        }
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", getKind());
        tag.putFloat("Damage", damage);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Kind")) entityData.set(KIND, tag.getInt("Kind"));
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
    }
}
