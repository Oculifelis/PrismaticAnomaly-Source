package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModTags;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import io.redspace.ironsspellbooks.entity.spells.AbstractConeProjectile;
import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import io.redspace.ironsspellbooks.entity.spells.AoeEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Mirror wall: a tall flat wall of rainbow glass panes in front of the caster. Enemy projectiles that
 * cross it from the front are turned around and sent back at whoever fired them; beam spells in the
 * {@code prismatic_anomaly:aegis_beams} spell tag stop at it. Area spells pass. Every hit costs the wall
 * health, and it shatters when that runs out.
 */
public class RefractionAegisEntity extends Entity {
    private static final byte DISSIPATE = 60;
    public static final int MAX_TICKS = 140; // 7 seconds
    public static final float WALL_WIDTH = 5.6F;
    public static final float WALL_HEIGHT = 3.8F;

    private static final EntityDataAccessor<Integer> HIT_TICK =
            SynchedEntityData.defineId(RefractionAegisEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> HIT_U =
            SynchedEntityData.defineId(RefractionAegisEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HIT_V =
            SynchedEntityData.defineId(RefractionAegisEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEALTH_FRACTION =
            SynchedEntityData.defineId(RefractionAegisEntity.class, EntityDataSerializers.FLOAT);
    public static final float DEFAULT_HEALTH = 50.0F;

    private float maxHealth = DEFAULT_HEALTH;
    private float health = DEFAULT_HEALTH;

    @Nullable private UUID ownerUuid;
    /** Projectiles already turned around, so they are not caught again on the way out. */
    private final Set<UUID> reflected = new HashSet<>();

    public RefractionAegisEntity(EntityType<? extends RefractionAegisEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public RefractionAegisEntity(Level level, LivingEntity owner, float yaw) {
        this(ModEntities.REFRACTION_AEGIS.get(), level);
        this.ownerUuid = owner.getUUID();
        this.setYRot(yaw);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HIT_TICK, -100);
        builder.define(HIT_U, 0.0F);
        builder.define(HIT_V, 1.5F);
        builder.define(HEALTH_FRACTION, 1.0F);
    }

    /** Sets how much punishment the wall takes before it breaks. */
    public void setMaxHealth(float value) {
        maxHealth = Math.max(1.0F, value);
        health = maxHealth;
        entityData.set(HEALTH_FRACTION, 1.0F);
    }

    public float getHealth() { return health; }
    /** Remaining health from 0 to 1, synced so the glass can dim as it weakens. */
    public float getHealthFraction() { return entityData.get(HEALTH_FRACTION); }

    /** Tick of the last reflection, and where on the wall it struck (sideways offset, height). */
    public int getHitTick() { return entityData.get(HIT_TICK); }
    public float getHitU() { return entityData.get(HIT_U); }
    public float getHitV() { return entityData.get(HIT_V); }

    /** Unit vector the wall faces, away from the caster. */
    public Vec3 facing() {
        double yaw = Math.toRadians(getYRot());
        return new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        if (tickCount >= MAX_TICKS) {
            sl.broadcastEntityEvent(this, DISSIPATE);
            sl.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.75F, 1.1F);
            discard();
            return;
        }
        if (tickCount == 1) {
            sl.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.8F, 0.8F);
            sl.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9F, 1.6F);
        }

        LivingEntity owner = getOwner();
        Vec3 n = facing();
        AABB shieldBox = getBoundingBox().inflate(4.0, 2.2, 4.0);

        // Spells from other mods that fly but are not projectiles (Iron's wisps and fireflies) come from a tag.
        for (Entity e : sl.getEntities(this, shieldBox, e -> e.isAlive() && !(e instanceof Projectile)
                && e.getType().is(ModTags.Entities.AEGIS_BLOCKABLE))) {
            if (e instanceof net.minecraft.world.entity.OwnableEntity own && own.getOwner() == owner && owner != null) continue;
            Vec3 hit = crossing(new Vec3(e.xo, e.yo, e.zo), e.position().add(e.getDeltaMovement()), e.getBbWidth() * 0.5 + 0.2, n);
            if (hit == null) continue;
            sl.sendParticles(ModParticles.STAR_SPARK.get(), e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 12, 0.3, 0.3, 0.3, 0.12);
            sl.playSound(null, e.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.4F, 1.65F);
            markHit(hit);
            e.discard();
            if (damageWall(6.0F)) return;
        }

        List<Projectile> projectiles = sl.getEntitiesOfClass(Projectile.class, shieldBox,
                p -> p.isAlive() && p.getOwner() != owner && !reflected.contains(p.getUUID()) && blocks(p));
        for (Projectile p : projectiles) {
            Vec3 hit = crossing(new Vec3(p.xo, p.yo, p.zo), p.position().add(p.getDeltaMovement()), p.getBbWidth() * 0.5 + 0.15, n);
            if (hit == null) continue;
            Entity shooter = p.getOwner();
            sl.sendParticles(ModParticles.STAR_SPARK.get(), hit.x, hit.y, hit.z, 12, 0.3, 0.3, 0.3, 0.12);
            sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.4F, 1.65F);
            sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.6F, 1.8F);
            markHit(hit);
            if (shooter instanceof LivingEntity attacker && attacker.isAlive() && attacker != owner) {
                sl.addFreshEntity(new RefractionArcEntity(sl, hit.x, hit.y, hit.z,
                        attacker.getX(), attacker.getY() + attacker.getBbHeight() * 0.6, attacker.getZ()));
                attacker.hurt(ModDamageTypes.refraction(sl, this, owner), 5.0F);
                PrismaticSynergyHandler.applyRefraction(attacker, 140, 1);
            }
            reflected.add(p.getUUID());
            // Put it back on its own side of the glass so it does not slip through this tick.
            p.setPos(hit.add(n.scale(0.25 + p.getBbWidth() * 0.5)).subtract(0, p.getBbHeight() * 0.5, 0));
            reflect(p, shooter, n);
            float cost = p instanceof AbstractMagicProjectile magic ? magic.getDamage() : 4.0F;
            if (damageWall(Math.max(2.0F, Math.min(20.0F, cost)))) return;
        }
    }

    @Nullable
    public LivingEntity getOwner() {
        return ownerUuid != null && level() instanceof ServerLevel sl && sl.getEntity(ownerUuid) instanceof LivingEntity le ? le : null;
    }

    @Nullable
    public UUID getOwnerUuid() { return ownerUuid; }

    /** Things that actually fly into the glass: not area clouds, cones, sprays or anything sitting still. */
    private static boolean blocks(Projectile p) {
        if (p instanceof AoeEntity || p instanceof AbstractConeProjectile) return false;
        if (p.getType().is(ModTags.Entities.AEGIS_IGNORED)) return false;
        return p.getDeltaMovement().lengthSqr() >= 0.05 * 0.05;
    }

    /**
     * Where a path from {@code a} to {@code b} passes through the wall from its front face, or null when it
     * misses, runs along it or comes from the caster's side.
     */
    @Nullable
    public Vec3 crossing(Vec3 a, Vec3 b, double margin, Vec3 n) {
        Vec3 origin = position();
        double da = a.subtract(origin).dot(n);
        double db = b.subtract(origin).dot(n);
        if (da < -0.05 || db > 0.35 || da <= db) return null;
        double t = Math.max(0.0, Math.min(1.0, da / (da - db)));
        Vec3 at = a.add(b.subtract(a).scale(t));
        Vec3 rel = at.subtract(origin);
        Vec3 side = new Vec3(n.z, 0.0, -n.x);
        double u = rel.dot(side);
        if (Math.abs(u) > WALL_WIDTH * 0.5 + margin) return null;
        if (rel.y < -margin || rel.y > WALL_HEIGHT + margin) return null;
        return at;
    }

    /** Records where on the glass something struck, for the ripple. */
    public void markHit(Vec3 at) {
        Vec3 n = facing();
        Vec3 side = new Vec3(n.z, 0.0, -n.x);
        Vec3 rel = at.subtract(position());
        entityData.set(HIT_TICK, tickCount);
        entityData.set(HIT_U, (float) Math.max(-WALL_WIDTH * 0.5, Math.min(WALL_WIDTH * 0.5, rel.dot(side))));
        entityData.set(HIT_V, (float) Math.max(0.3, Math.min(WALL_HEIGHT - 0.3, rel.y)));
    }

    /** Takes damage off the wall; returns true when it shattered. */
    public boolean damageWall(float amount) {
        if (!(level() instanceof ServerLevel sl) || isRemoved()) return true;
        health -= Math.max(0.0F, amount);
        entityData.set(HEALTH_FRACTION, Math.max(0.0F, health / maxHealth));
        if (health > 0.0F) return false;
        sl.broadcastEntityEvent(this, DISSIPATE);
        sl.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.4F, 0.8F);
        sl.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.2F, 0.7F);
        discard();
        return true;
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == DISSIPATE) {
            com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.aegisDissipate(position(), facing(), WALL_WIDTH, WALL_HEIGHT);
        } else {
            super.handleEntityEvent(event);
        }
    }

    /** Sends the projectile back at its shooter, or bounces it off the mirror when there is none. */
    private void reflect(Projectile p, @Nullable Entity shooter, Vec3 n) {
        Vec3 vel = p.getDeltaMovement();
        double speed = vel.length();
        if (speed < 0.05) {
            p.discard();
            return;
        }
        Vec3 out;
        if (shooter != null && shooter.isAlive() && shooter.distanceToSqr(p) < 64.0 * 64.0) {
            out = shooter.position().add(0, shooter.getBbHeight() * 0.6, 0).subtract(p.position()).normalize();
        } else {
            out = vel.subtract(n.scale(2.0 * vel.dot(n))).normalize();
        }
        LivingEntity owner = getOwner();
        if (owner != null) p.setOwner(owner);
        p.setDeltaMovement(out.scale(Math.max(speed, 0.8)));
        p.hasImpulse = true;
        p.hurtMarked = true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        if (tag.contains("MaxHealth")) maxHealth = tag.getFloat("MaxHealth");
        if (tag.contains("Health")) health = tag.getFloat("Health");
        if (tag.contains("Age")) tickCount = tag.getInt("Age");
        entityData.set(HEALTH_FRACTION, Math.max(0.0F, health / maxHealth));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putFloat("MaxHealth", maxHealth);
        tag.putFloat("Health", health);
        tag.putInt("Age", tickCount);
    }

    /** The wall's age rides in the spawn packet, so a client that starts seeing it late fades it out on time. */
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
