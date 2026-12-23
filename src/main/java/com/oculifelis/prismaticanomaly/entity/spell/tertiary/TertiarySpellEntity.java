package com.oculifelis.prismaticanomaly.entity.spell.tertiary;

import com.oculifelis.prismaticanomaly.spell.CasterRules;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import java.util.UUID;
import javax.annotation.Nullable;

/**
 * Shared base for the fourth-ring spell effects: an unsaved, untouchable marker entity that knows its caster, when it
 * started and how long it lasts. The server runs the spell in {@link #serverTick}; the client only draws it.
 */
public abstract class TertiarySpellEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(TertiarySpellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(TertiarySpellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(TertiarySpellEntity.class, EntityDataSerializers.LONG);

    protected float power;
    /** Who cast it and their team, kept so allies stay safe after the caster dies, logs out or leaves the dimension. */
    @Nullable private UUID ownerUuid;
    @Nullable private String ownerTeam;

    protected TertiarySpellEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    protected void begin(LivingEntity owner, int duration, float power) {
        entityData.set(OWNER, owner.getId());
        this.ownerUuid = owner.getUUID();
        this.ownerTeam = owner.getTeam() == null ? null : owner.getTeam().getName();
        entityData.set(DURATION, duration);
        entityData.set(START, level().getGameTime());
        this.power = power;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, 0).define(DURATION, 1).define(START, 0L);
    }

    public LivingEntity owner() {
        return level().getEntity(entityData.get(OWNER)) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    public int ownerId() { return entityData.get(OWNER); }
    public int duration() { return entityData.get(DURATION); }
    public void setDuration(int duration) { entityData.set(DURATION, duration); }
    public int age() { return (int) Math.max(0, level().getGameTime() - entityData.get(START)); }
    public float power() { return power; }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            LivingEntity owner = owner();
            if (owner == null && needsOwner()) {
                discard();
                return;
            }
            serverTick(server, owner, age());
            if (!isRemoved() && age() >= duration()) discard();
        }
    }

    protected boolean needsOwner() { return true; }

    protected abstract void serverTick(ServerLevel level, LivingEntity owner, int age);

    /** Living things in {@code box} that the caster may hurt: not the caster, its allies, its pets or spectators. */
    public List<LivingEntity> enemies(AABB box, LivingEntity caster) {
        return level().getEntitiesOfClass(LivingEntity.class, box, e -> canHit(e, caster));
    }

    /**
     * {@link #isEnemy} for this spell. With the caster gone it still spares the caster's team, its pets and creative
     * players instead of hitting everything.
     */
    public boolean canHit(LivingEntity e, @Nullable LivingEntity caster) {
        if (CasterRules.spares(level(), ownerUuid, e)) return false;
        if (caster != null || ownerUuid == null) return isEnemy(e, caster);
        if (!e.isAlive() || e.isSpectator() || e instanceof ArmorStand) return false;
        if (ownerUuid.equals(e.getUUID())) return false;
        if (ownerTeam != null && e.getTeam() != null && ownerTeam.equals(e.getTeam().getName())) return false;
        if (e instanceof OwnableEntity pet && ownerUuid.equals(pet.getOwnerUUID())) return false;
        return !(e instanceof Player p && p.isCreative());
    }

    public static boolean isEnemy(LivingEntity e, LivingEntity caster) {
        if (e == caster || !e.isAlive() || e.isSpectator() || e instanceof ArmorStand) return false;
        if (caster == null) return true;
        if (e.isAlliedTo(caster) || caster.isAlliedTo(e)) return false;
        if (e instanceof OwnableEntity pet && pet.getOwner() == caster) return false;
        return !(e instanceof Player p && p.isCreative());
    }

    /** Spell damage that ignores the target's short hurt immunity, so successive strikes in one cast all land. */
    protected boolean strike(LivingEntity target, float amount, AbstractSpell spell, LivingEntity caster, boolean freshHit) {
        if (freshHit) target.invulnerableTime = 0;
        return DamageSources.applyDamage(target, amount, spell.getDamageSource(this, caster));
    }

    /** Sets an entity's motion and makes sure the client hears about it (players move themselves). */
    public static void launch(Entity target, Vec3 motion) {
        target.setDeltaMovement(motion);
        target.hurtMarked = true;
        target.hasImpulse = true;
        if (target instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), motion));
        }
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
