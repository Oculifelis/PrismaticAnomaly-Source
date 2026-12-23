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

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class RiftJavelinProjectile extends Projectile {
    private static final EntityDataAccessor<Boolean> RIFT_OPEN =
            SynchedEntityData.defineId(RiftJavelinProjectile.class, EntityDataSerializers.BOOLEAN);

    private float damage = 18.0F;
    private int life = 0;
    private int riftTicks = 0;
    private int piercesRemaining = 4;
    private final Set<UUID> hitEntities = new HashSet<>();
    private boolean clientSawOpen = false;
    private int clientRiftTicks = 0;

    public RiftJavelinProjectile(EntityType<? extends RiftJavelinProjectile> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public RiftJavelinProjectile(Level level, LivingEntity owner, float damage) {
        this(ModEntities.RIFT_JAVELIN.get(), level);
        this.setOwner(owner);
        this.damage = damage;
    }

    public boolean isRiftOpen() { return entityData.get(RIFT_OPEN); }

    /** Its shooter, kept for when they are no longer in the world. */
    @javax.annotation.Nullable private java.util.UUID shooter;

    @Override
    public void setOwner(@javax.annotation.Nullable Entity owner) {
        super.setOwner(owner);
        this.shooter = owner == null ? null : owner.getUUID();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RIFT_OPEN, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (isRiftOpen() && level().isClientSide) {
            if (!clientSawOpen) { clientSawOpen = true; com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.riftOpen(position()); }
            com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.riftPull(position(), ++clientRiftTicks);
        }
        if (isRiftOpen()) {
            // Torn-open dimensional rift stays open for 32 ticks, pulling enemies in before imploding!
            setDeltaMovement(Vec3.ZERO);
            if (level() instanceof ServerLevel sl) {
                riftTicks++;
                Entity owner = getOwner();
                AABB pullBox = getBoundingBox().inflate(7.0);
                List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, pullBox,
                        e -> e != owner && e.isAlive() && (owner == null || !e.isAlliedTo(owner)) && !CasterRules.spares(sl, shooter, e));

                for (LivingEntity v : victims) {
                    Vec3 pull = position().subtract(v.position()).normalize().scale(0.24);
                    v.setDeltaMovement(v.getDeltaMovement().add(pull));
                    v.hurtMarked = true;
                }

                if (riftTicks == 16) {
                    // Spatial implosion!
                    sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.2F, 1.35F);
                    sl.sendParticles(ModParticles.NEON_RUNE.get(), getX(), getY(), getZ(), 40, 1.5, 1.5, 1.5, 0.2);
                    PrismaticAfterburnEntity.spawn(sl, getX(), getY(), getZ(), 5.8F, 150, 0xA844FF, PrismaticAfterburnEntity.STYLE_RIFT_TEAR);
                    for (LivingEntity v : victims) {
                        if (owner instanceof LivingEntity le) {
                            DamageSources.applyDamage(v, damage * 0.75F, ModSpells.RIFT_JAVELIN.get().getDamageSource(this, le));
                            PrismaticSynergyHandler.detonateRefraction(sl, le, v, damage, 9.0);
                        } else {
                            v.hurt(ModDamageTypes.burn(level()), damage * 0.75F);
                        }
                    }
                    discard();
                }
            }
            return;
        }

        if (++life > 75) {
            discard();
            return;
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, e -> canHitEntity(e) && !hitEntities.contains(e.getUUID()));
        if (hit.getType() != HitResult.Type.MISS) {
            onHit(hit);
        }
        if (!isRiftOpen()) {
            Vec3 next = position().add(getDeltaMovement());
            setPos(next.x, next.y, next.z);
        }

        if (level().isClientSide) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.javelinTrail(position(), getDeltaMovement());
    }

    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        if (clientSawOpen) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.riftCollapse(position());
    }

    private void tearOpenRift(Vec3 loc) {
        setPos(loc.x, loc.y + 0.8, loc.z);
        setDeltaMovement(Vec3.ZERO);
        this.entityData.set(RIFT_OPEN, true);
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 2.2F, 0.65F);
            sl.sendParticles(ModParticles.PRISMATIC_EYE.get(), loc.x, loc.y + 0.8, loc.z, 10, 0.6, 0.6, 0.6, 0.08);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !CasterRules.spares(level(), shooter, target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!level().isClientSide && !isRiftOpen()) {
            Entity target = result.getEntity();
            hitEntities.add(target.getUUID());
            Entity owner = getOwner();
            if (owner instanceof LivingEntity livingOwner) {
                DamageSources.applyDamage(target, damage, ModSpells.RIFT_JAVELIN.get().getDamageSource(this, livingOwner));
                if (target instanceof LivingEntity victim && level() instanceof ServerLevel sl) {
                    PrismaticSynergyHandler.detonateRefraction(sl, livingOwner, victim, damage * 0.9F, 9.5);
                }
            } else {
                target.hurt(ModDamageTypes.burn(level()), damage);
            }
            if (--piercesRemaining <= 0) {
                tearOpenRift(result.getLocation());
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!level().isClientSide && !isRiftOpen()) {
            tearOpenRift(result.getLocation());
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
