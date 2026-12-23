package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.damage.DamageSources;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class KaleidoscopeDomainEntity extends Entity {
    public static final int WEB_TICK = 36;
    public static final int FIRE_TICK = 52;
    public static final int SHATTER_TICK = 105;
    public static final int END_TICK = 142;
    private static final int SHARDS_AFTER_SHATTER = 60;

    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(KaleidoscopeDomainEntity.class, EntityDataSerializers.FLOAT);

    private float damage = 26.0F;
    @Nullable private UUID ownerUuid;

    public KaleidoscopeDomainEntity(EntityType<? extends KaleidoscopeDomainEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public KaleidoscopeDomainEntity(Level level, LivingEntity owner, float damage, float radius) {
        this(ModEntities.KALEIDOSCOPE_DOMAIN.get(), level);
        this.ownerUuid = owner.getUUID();
        this.damage = damage;
        this.entityData.set(RADIUS, radius);
    }

    public float getRadius() { return entityData.get(RADIUS); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 11.5F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;

        float r = getRadius();
        LivingEntity owner = ownerUuid != null && sl.getEntity(ownerUuid) instanceof LivingEntity le ? le : null;
        AABB box = new AABB(getX() - r, getY() - 3.0, getZ() - r, getX() + r, getY() + 10.0, getZ() + r);
        List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && (owner == null || !e.isAlliedTo(owner)) && !CasterRules.spares(sl, ownerUuid, e));

        // Sequential ascending crystalline chimes as each of the 6 mirrors rises!
        if (tickCount == 1 || tickCount == 7 || tickCount == 13 || tickCount == 19 || tickCount == 25 || tickCount == 31) {
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 3.2F, 0.9F + tickCount * 0.028F);
        } else if (tickCount == WEB_TICK) {
            sl.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.5F, 0.6F);
        } else if (tickCount == FIRE_TICK) {
            sl.playSound(null, blockPosition(), ModSounds.SOLARIS_PRISM_BEAM.get(), SoundSource.PLAYERS, 4.2F, 1.1F);
        }

        // Everything in range is dragged to the focus where the six beams meet, and held there.
        if (tickCount >= WEB_TICK && tickCount < SHATTER_TICK) {
            Vec3 focus = new Vec3(getX(), getY() + 3.2, getZ());
            for (LivingEntity v : victims) {
                Vec3 toFocus = focus.subtract(v.getBoundingBox().getCenter());
                double dist = toFocus.length();
                Vec3 pull = dist < 0.4 ? Vec3.ZERO : toFocus.scale(Math.min(1.6, dist * 0.35) / dist);
                v.setDeltaMovement(pull);
                v.fallDistance = 0.0F;
                v.hurtMarked = true;
            }
        }

        if (tickCount >= FIRE_TICK && tickCount < SHATTER_TICK && tickCount % 10 == 0) {
            for (LivingEntity v : victims) {
                if (owner != null) {
                    DamageSources.applyDamage(v, damage * 0.38F, ModSpells.KALEIDOSCOPE_CATACLYSM.get().getDamageSource(this, owner));
                    PrismaticSynergyHandler.applyRefraction(v, 160, 1);
                } else {
                    v.hurt(ModDamageTypes.burn(level()), damage * 0.38F);
                }
                sl.sendParticles(ModParticles.STAR_SPARK.get(), v.getX(), v.getY() + 1.0, v.getZ(), 14, 0.4, 0.5, 0.4, 0.15);
            }
        }

        if (tickCount == SHATTER_TICK) {
            sl.playSound(null, blockPosition(), ModSounds.KALEIDOSCOPE_SHATTER.get(), SoundSource.PLAYERS, 4.8F, 0.65F);
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 4.2F, 0.80F);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 2.5, getZ(), 260, r * 0.65, 3.8, r * 0.65, 0.38);
            sl.sendParticles(ModParticles.NEON_RUNE.get(), getX(), getY() + 1.5, getZ(), 140, r * 0.65, 2.2, r * 0.65, 0.26);
            PrismaticAfterburnEntity.spawn(sl, getX(), getY(), getZ(), r * 1.2F, SHARDS_AFTER_SHATTER, 0x2BE8FF, PrismaticAfterburnEntity.STYLE_MIRROR_SHATTER);

            for (LivingEntity v : victims) {
                if (owner != null) {
                    DamageSources.applyDamage(v, damage * 1.45F, ModSpells.KALEIDOSCOPE_CATACLYSM.get().getDamageSource(this, owner));
                    PrismaticSynergyHandler.detonateRefraction(sl, owner, v, damage, 12.0);
                } else {
                    v.hurt(ModDamageTypes.burn(level()), damage * 1.45F);
                }
                Vec3 out = v.position().subtract(position()).normalize().scale(1.65).add(0, 0.8, 0);
                v.setDeltaMovement(out);
                v.hurtMarked = true;
            }
        } else if (tickCount > SHATTER_TICK && tickCount < END_TICK && tickCount % 4 == 0) {
            // Lingering drifting mirror sparks
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 2.0, getZ(), 12, r * 0.7, 2.5, r * 0.7, 0.06);
        } else if (tickCount >= END_TICK) {
            discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Age")) tickCount = tag.getInt("Age");
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
        if (tag.contains("Radius")) entityData.set(RADIUS, tag.getFloat("Radius"));
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", tickCount);
        tag.putFloat("Damage", damage);
        tag.putFloat("Radius", getRadius());
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
    }

    /** The domain's age rides in the spawn packet, so a client that starts seeing it late joins the same moment. */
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
