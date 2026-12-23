package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.damage.DamageSources;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class AstralBladeProjectile extends Projectile {
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(AstralBladeProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BLADE_SCALE =
            SynchedEntityData.defineId(AstralBladeProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LAUNCH_DELAY =
            SynchedEntityData.defineId(AstralBladeProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> EMBEDDED =
            SynchedEntityData.defineId(AstralBladeProjectile.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> AIM_DX =
            SynchedEntityData.defineId(AstralBladeProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_DY =
            SynchedEntityData.defineId(AstralBladeProjectile.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_DZ =
            SynchedEntityData.defineId(AstralBladeProjectile.class, EntityDataSerializers.FLOAT);

    private float damage = 12.0F;
    private int embeddedTicks = 0;
    private boolean detonateRefraction = false;

    public AstralBladeProjectile(EntityType<? extends AstralBladeProjectile> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public AstralBladeProjectile(Level level, LivingEntity owner, float damage, Vec3 aimDir, int variant, float scale, int launchDelay, boolean detonateRefraction) {
        this(ModEntities.ASTRAL_BLADE.get(), level);
        this.setOwner(owner);
        this.damage = damage;
        this.detonateRefraction = detonateRefraction;
        Vec3 dir = aimDir.lengthSqr() > 1e-5 ? aimDir.normalize() : new Vec3(0, -1, 0);
        this.entityData.set(VARIANT, variant);
        this.entityData.set(BLADE_SCALE, scale);
        this.entityData.set(LAUNCH_DELAY, launchDelay);
        this.entityData.set(AIM_DX, (float) dir.x);
        this.entityData.set(AIM_DY, (float) dir.y);
        this.entityData.set(AIM_DZ, (float) dir.z);
        this.setDeltaMovement(Vec3.ZERO);
    }

    public int getVariant() { return entityData.get(VARIANT); }
    public float getBladeScale() { return entityData.get(BLADE_SCALE); }
    public int getLaunchDelay() { return entityData.get(LAUNCH_DELAY); }
    public boolean isEmbedded() { return entityData.get(EMBEDDED); }
    public Vec3 getAimDir() { return new Vec3(entityData.get(AIM_DX), entityData.get(AIM_DY), entityData.get(AIM_DZ)).normalize(); }

    /** Its shooter, kept for when they are no longer in the world. */
    @javax.annotation.Nullable private java.util.UUID shooter;

    @Override
    public void setOwner(@javax.annotation.Nullable Entity owner) {
        super.setOwner(owner);
        this.shooter = owner == null ? null : owner.getUUID();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(VARIANT, 0);
        builder.define(BLADE_SCALE, 1.0F);
        builder.define(LAUNCH_DELAY, 10);
        builder.define(EMBEDDED, false);
        builder.define(AIM_DX, 0.0F);
        builder.define(AIM_DY, -1.0F);
        builder.define(AIM_DZ, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (isEmbedded()) {
            // Stay planted in the battlefield like Unlimited Blade Works!
            setDeltaMovement(Vec3.ZERO);
            if (!level().isClientSide && ++embeddedTicks > 70) {
                if (level() instanceof ServerLevel sl) {
                    sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 0.5, getZ(), 5, 0.25, 0.4, 0.25, 0.03);
                }
                discard();
            }
            return;
        }

        int delay = getLaunchDelay();
        if (tickCount < delay) {
            // Phase 1: Materializing out of the Gate portal & hovering in midair
            setDeltaMovement(Vec3.ZERO);
            return;
        } else if (tickCount == delay) {
            // Phase 2: Rocket toward the locked target!
            double speed = getBladeScale() > 1.8F ? 2.2 : 2.75;
            setDeltaMovement(getAimDir().scale(speed));
            if (!level().isClientSide && level() instanceof ServerLevel sl) {
                sl.playSound(null, blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS,
                        getBladeScale() > 1.8F ? 2.2F : 0.9F, 0.75F + (getVariant() * 0.05F));
            }
        }

        if (tickCount > delay + 75) {
            discard();
            return;
        }

        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            onHit(hit);
        }

        if (!isEmbedded()) {
            Vec3 next = position().add(getDeltaMovement());
            setPos(next.x, next.y, next.z);
        }
    }

    private void dealImpactExplosion(Vec3 impactPos) {
        if (!(level() instanceof ServerLevel sl)) return;
        float scale = getBladeScale();
        double splashR = 2.4 * scale;
        Entity owner = getOwner();
        LivingEntity livingOwner = owner instanceof LivingEntity le ? le : null;

        AABB box = new AABB(impactPos, impactPos).inflate(splashR);
        List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && (livingOwner == null || !e.isAlliedTo(livingOwner)) && !CasterRules.spares(sl, shooter, e));

        for (LivingEntity victim : victims) {
            if (livingOwner != null) {
                DamageSources.applyDamage(victim, damage, ModSpells.STARLIGHT_DELUGE.get().getDamageSource(this, livingOwner));
                if (detonateRefraction) {
                    PrismaticSynergyHandler.detonateRefraction(sl, livingOwner, victim, damage * 0.85F, 8.5);
                } else {
                    PrismaticSynergyHandler.applyRefraction(victim, 140, 1);
                }
            } else {
                victim.hurt(ModDamageTypes.burn(level()), damage);
            }
        }

        int particleCount = scale > 1.8F ? 42 : 12;
        sl.sendParticles(ModParticles.STAR_SPARK.get(), impactPos.x, impactPos.y + 0.3, impactPos.z, particleCount, 0.5 * scale, 0.4 * scale, 0.5 * scale, 0.14);
        sl.sendParticles(ModParticles.NEON_RUNE.get(), impactPos.x, impactPos.y + 0.2, impactPos.z, particleCount / 2, 0.6 * scale, 0.2, 0.6 * scale, 0.08);
        if (scale > 1.8F) {
            PrismaticAfterburnEntity.spawn(sl, impactPos.x, impactPos.y, impactPos.z, 8.2F, 92, 0xFFD86B, PrismaticAfterburnEntity.STYLE_STARLIGHT_CRATER);
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 0.7F);
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 3.0F, 0.55F);
            sl.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0F, 0.6F);
        } else {
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.1F, 0.95F + random.nextFloat() * 0.2F);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !CasterRules.spares(level(), shooter, target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide && !isEmbedded()) {
            dealImpactExplosion(result.getLocation());
            // Large Noble Phantasm greatswords pierce straight through to embed in the ground!
            if (getBladeScale() <= 1.8F) {
                discard();
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!level().isClientSide && !isEmbedded()) {
            Vec3 hitLoc = result.getLocation();
            setPos(hitLoc.x, hitLoc.y, hitLoc.z);
            dealImpactExplosion(hitLoc);
            this.entityData.set(EMBEDDED, true);
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
    }
}
