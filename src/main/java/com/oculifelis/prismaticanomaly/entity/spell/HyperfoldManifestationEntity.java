package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.entity.HyperfoldGeometry;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class HyperfoldManifestationEntity extends Entity {
    public static final int MAX_TICKS = 196;
    public static final int FIRST_PULSE = 14;
    public static final int FADE_TICKS = 24;

    private float damage = 14.0F;
    @Nullable private UUID ownerUuid;

    public HyperfoldManifestationEntity(EntityType<? extends HyperfoldManifestationEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public HyperfoldManifestationEntity(Level level, LivingEntity owner, float damage) {
        this(ModEntities.HYPERFOLD_MANIFESTATION.get(), level);
        this.ownerUuid = owner.getUUID();
        this.damage = damage;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        double floor = HyperfoldGeometry.hoverFloor(this, getX(), getY(), getZ(), HyperfoldGeometry.AVATAR_SCALE);
        if (floor > getY()) setPos(getX(), floor, getZ());
        LivingEntity owner = ownerUuid != null && sl.getEntity(ownerUuid) instanceof LivingEntity le ? le : null;

        if (tickCount > MAX_TICKS) {
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 0.65F);
            discard();
            return;
        }

        // Seek nearest hostile within 24 blocks and drift menacingly toward it
        AABB search = getBoundingBox().inflate(24.0);
        List<LivingEntity> hostiles = sl.getEntitiesOfClass(LivingEntity.class, search,
                e -> e != owner && e.isAlive() && !e.isSpectator() && (owner == null || !e.isAlliedTo(owner)) && !CasterRules.spares(sl, ownerUuid, e));
        LivingEntity nearest = hostiles.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);

        if (nearest != null) {
            Vec3 desired = nearest.position().add(0, 0.70, 0);
            Vec3 delta = desired.subtract(position());
            if (delta.length() > 3.5) {
                Vec3 step = delta.scale(0.07);
                floor = HyperfoldGeometry.hoverFloor(this, getX() + step.x, getY(), getZ() + step.z, HyperfoldGeometry.AVATAR_SCALE);
                move(MoverType.SELF, new Vec3(step.x, Math.max(step.y, floor - getY()), step.z));
            }

            // Every 14 ticks: lash up to 3 enemies with 4D planar lightning + Refraction!
            if (tickCount % FIRST_PULSE == 0) {
                Vec3 center = HyperfoldGeometry.center(this, HyperfoldGeometry.AVATAR_SCALE);
                int hitCount = 0;
                for (LivingEntity target : hostiles) {
                    if (target.distanceToSqr(this) > 16.0 * 16.0) continue;
                    sl.addFreshEntity(new RefractionArcEntity(sl, center.x, center.y, center.z,
                            target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ()));
                    if (owner != null) {
                        DamageSources.applyDamage(target, damage, ModSpells.HYPERFOLD_MANIFESTATION.get().getDamageSource(this, owner));
                        if (tickCount % (2 * FIRST_PULSE) == 0) {
                            PrismaticSynergyHandler.detonateRefraction(sl, owner, target, damage * 0.9F, 9.0);
                        } else {
                            PrismaticSynergyHandler.applyRefraction(target, 140, 1);
                        }
                    } else {
                        target.hurt(ModDamageTypes.burn(sl), damage);
                    }
                    if (++hitCount >= 3) break;
                }
                sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.8F, 0.75F);
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Age")) tickCount = tag.getInt("Age");
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", tickCount);
        tag.putFloat("Damage", damage);
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
    }

    /** The manifestation's age rides in the spawn packet, so a client that starts seeing it late joins the same moment. */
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
