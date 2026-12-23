package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Geode dome: a faceted pink crystal dome grows up from the ground edge and closes over the area,
 * a bright core swells inside while caught mobs are held in, then the dome shatters outward.
 */
public class PrismaticSuperclusterEntity extends Entity {
    private static final int PLAYER_CLOSE = 50;
    private static final int PLAYER_SHATTER = 70;
    private static final int PLAYER_END = 142;
    private static final int CHOIR_CLOSE = 24;
    private static final int CHOIR_SHATTER = 44;
    private static final int CHOIR_END = 78;
    private static final int PULL_TICKS = 12;

    private static final EntityDataAccessor<Boolean> CHOIR_CAST =
            SynchedEntityData.defineId(PrismaticSuperclusterEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(PrismaticSuperclusterEntity.class, EntityDataSerializers.FLOAT);

    private float damage = 18.0F;
    @Nullable private UUID ownerUuid;
    private final Set<UUID> sealed = new HashSet<>();

    public PrismaticSuperclusterEntity(EntityType<? extends PrismaticSuperclusterEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public PrismaticSuperclusterEntity(Level level, LivingEntity owner, float damage, float radius) {
        this(ModEntities.PRISMATIC_SUPERCLUSTER.get(), level);
        this.ownerUuid = owner.getUUID();
        entityData.set(CHOIR_CAST, owner instanceof com.oculifelis.prismaticanomaly.entity.boss.TheChoirOfTheRiftEntity);
        this.damage = damage;
        this.entityData.set(RADIUS, radius);
    }

    public PrismaticSuperclusterEntity(Level level, float radius) {
        this(ModEntities.PRISMATIC_SUPERCLUSTER.get(), level);
        this.entityData.set(RADIUS, radius);
    }

    public int closeTick() { return entityData.get(CHOIR_CAST) ? CHOIR_CLOSE : PLAYER_CLOSE; }
    public int shatterTick() { return entityData.get(CHOIR_CAST) ? CHOIR_SHATTER : PLAYER_SHATTER; }
    public int endTick() { return entityData.get(CHOIR_CAST) ? CHOIR_END : PLAYER_END; }

    public float getRadius() { return this.entityData.get(RADIUS); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 5.2F);
        builder.define(CHOIR_CAST, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;

        float r = getRadius();
        int close = closeTick();
        int shatter = shatterTick();
        if (tickCount > shatter) {
            if (tickCount >= endTick()) {
                discard();
            } else if (tickCount >= endTick() - 16 && tickCount % 4 == 0) {
                sl.sendParticles(ModParticles.RAINBOW_SPARK.get(), getX(), getY() + 0.55, getZ(),
                        14, r * 0.65, 0.3, r * 0.65, 0.025);
            }
            return;
        }
        LivingEntity owner = ownerUuid != null && sl.getEntity(ownerUuid) instanceof LivingEntity le ? le : null;
        AABB box = new AABB(getX() - r, getY() - 2.0, getZ() - r, getX() + r, getY() + 6.0, getZ() + r);
        List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && (owner == null || !e.isAlliedTo(owner)) && !CasterRules.spares(sl, ownerUuid, e)
                        && horizontalDistSqr(e) <= r * r);

        if (tickCount < close) {
            // Crystal walls grind up from the rim and pull prey toward the middle.
            if (tickCount % 6 == 1) {
                float p = tickCount / (float) close;
                sl.playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1.8F, 0.5F + p * 0.5F);
                sl.playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.9F, 0.55F + p * 0.3F);
            }
            if (tickCount <= close - PULL_TICKS) return;
            for (LivingEntity v : victims) {
                Vec3 pull = position().subtract(v.position()).multiply(1, 0, 1);
                if (pull.lengthSqr() > 0.01) pull = pull.normalize().scale(0.14);
                v.setDeltaMovement(v.getDeltaMovement().add(pull.x, 0, pull.z));
                v.hurtMarked = true;
            }
        } else if (tickCount == close) {
            // Dome closes: first hit and Refraction on everyone sealed inside.
            sl.playSound(null, getX(), getY() + 2.0, getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 2.5F, 0.6F);
            sl.playSound(null, getX(), getY() + 2.0, getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.6F, 1.6F);
            for (LivingEntity v : victims) {
                sealed.add(v.getUUID());
                if (owner != null) {
                    DamageSources.applyDamage(v, damage * 0.55F, ModSpells.PRISMATIC_SUPERCLUSTER.get().getDamageSource(this, owner));
                    PrismaticSynergyHandler.applyRefraction(v, 140, 1);
                } else {
                    v.hurt(ModDamageTypes.burn(level()), damage * 0.55F);
                }
            }
        } else if (tickCount < shatter) {
            // Held in: anyone sealed inside is pushed back from the dome wall.
            if (tickCount % 5 == 0) {
                float p = (tickCount - close) / (float) (shatter - close);
                sl.playSound(null, getX(), getY() + 2.0, getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.6F, 0.6F + p * 1.2F);
            }
            for (UUID id : sealed) {
                if (sl.getEntity(id) instanceof LivingEntity v && v.isAlive()) holdInside(v, r);
            }
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + r * 0.45, getZ(), 3, 0.4, 0.4, 0.4, 0.05);
        } else if (tickCount == shatter) {
            // Dome shatters outward: eruption hit, Refraction blast, Afterburn.
            sl.playSound(null, getX(), getY() + 2.0, getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.6F);
            sl.playSound(null, getX(), getY() + 2.0, getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.0F, 0.7F);
            sl.playSound(null, getX(), getY() + 2.0, getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.6F, 1.4F);
            BlockParticleOption glass = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PINK_STAINED_GLASS.defaultBlockState());
            for (int i = 0; i < 40; i++) {
                double th = random.nextDouble() * Math.PI * 2.0, ph = random.nextDouble() * Math.PI * 0.5;
                double x = getX() + Math.cos(th) * Math.cos(ph) * r, y = getY() + Math.sin(ph) * r, z = getZ() + Math.sin(th) * Math.cos(ph) * r;
                sl.sendParticles(glass, x, y, z, 3, 0.3, 0.3, 0.3, 0.3);
            }
            sl.sendParticles(ModParticles.NEON_RUNE.get(), getX(), getY() + 1.5, getZ(), 60, r * 0.5, 1.5, r * 0.5, 0.3);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + r * 0.45, getZ(), 50, 0.5, 0.5, 0.5, 0.6);
            for (LivingEntity v : victims) {
                v.addEffect(new MobEffectInstance(ModEffects.VOID_BURN, 120, 1));
                if (owner != null) {
                    DamageSources.applyDamage(v, damage * 0.95F, ModSpells.PRISMATIC_SUPERCLUSTER.get().getDamageSource(this, owner));
                    PrismaticSynergyHandler.detonateRefraction(sl, owner, v, damage * 0.85F, 9.0);
                } else {
                    v.hurt(ModDamageTypes.burn(level()), damage * 0.95F);
                }
                Vec3 out = v.position().subtract(position()).multiply(1, 0, 1);
                if (out.lengthSqr() > 0.01) out = out.normalize();
                v.setDeltaMovement(out.x * 0.6, 0.35, out.z * 0.6);
                v.hurtMarked = true;
            }
            sealed.clear();
        }
    }

    private double horizontalDistSqr(Entity e) {
        double dx = e.getX() - getX(), dz = e.getZ() - getZ();
        return dx * dx + dz * dz;
    }

    /** Keeps a sealed mob inside the dome wall, cancelling any outward motion near it. */
    private void holdInside(LivingEntity v, float r) {
        double dx = v.getX() - getX(), dz = v.getZ() - getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        double limit = Math.max(0.5, r - 0.8 - v.getBbWidth() * 0.5);
        Vec3 vel = v.getDeltaMovement();
        if (dist > 0.01) {
            double nx = dx / dist, nz = dz / dist;
            double outward = vel.x * nx + vel.z * nz;
            if (dist >= limit - 0.4 && outward > 0) {
                vel = vel.subtract(nx * outward, 0, nz * outward);
            }
            if (dist > limit) {
                v.teleportTo(getX() + nx * limit, v.getY(), getZ() + nz * limit);
                vel = vel.add(-nx * 0.15, 0, -nz * 0.15);
            }
        }
        if (v.getY() > getY() + r - 1.0 && vel.y > 0) vel = new Vec3(vel.x, 0, vel.z);
        v.setDeltaMovement(vel);
        v.hurtMarked = true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Age")) tickCount = tag.getInt("Age");
        entityData.set(CHOIR_CAST, tag.getBoolean("ChoirCast"));
        if (tag.contains("Radius")) entityData.set(RADIUS, tag.getFloat("Radius"));
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", tickCount);
        tag.putBoolean("ChoirCast", entityData.get(CHOIR_CAST));
        tag.putFloat("Radius", getRadius());
        tag.putFloat("Damage", damage);
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
    }

    /** The cluster's age rides in the spawn packet, so a client that starts seeing it late joins the same moment. */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        return new ClientboundAddEntityPacket(this, serverEntity, tickCount);
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        tickCount = Math.max(0, packet.getData());
    }
}
