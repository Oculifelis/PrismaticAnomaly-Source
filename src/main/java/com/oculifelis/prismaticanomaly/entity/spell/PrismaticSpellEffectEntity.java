package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.CompassSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class PrismaticSpellEffectEntity extends Entity {
    public enum Kind { ROSE, WARD, SHATTER, REEL_MOB, REEL_BLOCK, REEL_MISS, MOTHS }

    public static final int REEL_HIT = 7;
    public static final int REEL_RELEASE = 21;
    /** Moths leave the caster in small groups; the last group sets off at this age. */
    public static final int MOTH_LAST_LAUNCH = 20;
    /** Gap between moth groups setting off. */
    public static final int MOTH_GROUP_GAP = 4;
    /** Moth cruising speed in blocks per tick, so the flight takes time to watch. */
    public static final double MOTH_SPEED = 0.3;
    public static final String HUE_CHIPS = "prismatic_anomaly:last_hue_chips";

    private static final Kind[] KINDS = Kind.values();
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(PrismaticSpellEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(PrismaticSpellEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(PrismaticSpellEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(PrismaticSpellEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DETAIL = SynchedEntityData.defineId(PrismaticSpellEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(PrismaticSpellEffectEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> ARRIVAL = SynchedEntityData.defineId(PrismaticSpellEffectEntity.class, EntityDataSerializers.INT);

    private float power;

    public PrismaticSpellEffectEntity(EntityType<? extends PrismaticSpellEffectEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public static PrismaticSpellEffectEntity place(ServerLevel level, Kind kind, LivingEntity owner, LivingEntity target,
                                            Vec3 position, int duration, int detail) {
        PrismaticSpellEffectEntity effect = new PrismaticSpellEffectEntity(ModEntities.PRISMATIC_SPELL_EFFECT.get(), level);
        effect.entityData.set(KIND, kind.ordinal());
        effect.entityData.set(OWNER, owner.getId());
        effect.entityData.set(TARGET, target == null ? 0 : target.getId());
        effect.entityData.set(DURATION, duration);
        effect.entityData.set(DETAIL, detail);
        effect.entityData.set(START, level.getGameTime());
        effect.setPos(position);
        level.addFreshEntity(effect);
        return effect;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(OWNER, 0).define(TARGET, 0).define(DURATION, 1)
                .define(DETAIL, 0).define(START, 0L).define(ARRIVAL, 22);
    }

    public Kind kind() { return KINDS[entityData.get(KIND)]; }
    public LivingEntity owner() { return living(entityData.get(OWNER)); }
    public LivingEntity target() { return living(entityData.get(TARGET)); }
    public int duration() { return entityData.get(DURATION); }
    public int detail() { return entityData.get(DETAIL); }
    public int age() { return (int) Math.max(0, level().getGameTime() - entityData.get(START)); }
    public void setPower(float power) { this.power = power; }
    /** Age at which the last moths reach their target and the cocoon closes. */
    public int arrival() { return entityData.get(ARRIVAL); }
    public void setArrival(int ticks) { entityData.set(ARRIVAL, ticks); }

    /** Ticks a moth spends flying from the caster to a target this far away. */
    public static int mothFlightTicks(double distance) {
        return (int) Math.max(14, Math.min(50, Math.round(distance / MOTH_SPEED)));
    }

    private LivingEntity living(int id) {
        return level().getEntity(id) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        int age = age();
        LivingEntity caster = owner();
        LivingEntity target = target();

        switch (kind()) {
            case WARD -> {
                if (target == null || !target.hasEffect(ModEffects.LAST_HUE)) {
                    discard();
                    return;
                }
                setPos(target.position());
                entityData.set(DETAIL, target.getPersistentData().getInt(HUE_CHIPS));
                if (age >= duration()) target.getPersistentData().remove(HUE_CHIPS);
            }
            case REEL_MOB, REEL_BLOCK, REEL_MISS -> {
                if (caster == null) {
                    discard();
                    return;
                }
                if (age == REEL_HIT && kind() != Kind.REEL_MISS) {
                    Vec3 anchor = target == null ? position() : target.position().add(0, target.getBbHeight() * 0.5, 0);
                    level.playSound(null, anchor.x, anchor.y, anchor.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25F, 1.55F);
                    if (target != null) PrismaticSynergyHandler.applyRefraction(target, 100, 1);
                }
                if (age >= REEL_HIT && age < REEL_RELEASE) pull(level, caster, target, age);
                if (age == REEL_RELEASE && kind() == Kind.REEL_BLOCK) {
                    place(level, Kind.SHATTER, caster, null, caster.position(), 14, 1);
                }
            }
            case MOTHS -> {
                if (caster != null && target != null && age >= arrival()) cocoon(level, caster, target, age);
            }
            default -> {}
        }

        if (age >= duration()) discard();
    }

    private void pull(ServerLevel level, LivingEntity caster, LivingEntity target, int age) {
        LivingEntity pulled;
        Vec3 toward;
        if (kind() == Kind.REEL_MOB && target != null && CompassSpells.canReel(target)) {
            pulled = target;
            toward = caster.position().subtract(target.position()).add(0, 0.24, 0);
        } else if (kind() == Kind.REEL_BLOCK && !caster.isPassenger()) {
            pulled = caster;
            toward = position().subtract(caster.getEyePosition()).add(0, 0.28, 0);
            caster.getPersistentData().putLong(CompassSpells.REEL_FALL, level.getGameTime() + 100);
        } else {
            return;
        }

        double distance = toward.length();
        double speed = Math.min(pulled == caster ? 1.45 : 1.15, Math.max(0, (distance - 0.85) * 0.6));
        if (speed > 0) {
            Vec3 step = toward.normalize().scale(speed);
            if (pulled == caster) {
                pulled.setDeltaMovement(step);
                if (pulled instanceof ServerPlayer player) {
                    // Send the desired pull before player movement packets replace the server's velocity.
                    player.connection.send(new ClientboundSetEntityMotionPacket(player.getId(), step));
                } else {
                    pulled.hurtMarked = true;
                }
            } else if (pulled instanceof net.minecraft.world.entity.Mob mob && mob.isNoAi()) {
                // Mobs without behaviour ignore velocity, so they are still moved directly.
                pulled.move(net.minecraft.world.entity.MoverType.SELF, step);
            } else {
                // Pull through the mob's own velocity and sync it, so clients glide it in instead of snapping
                // it to each position update.
                pulled.setDeltaMovement(step);
                pulled.hurtMarked = true;
            }
            if ((age - REEL_HIT) % 4 == 0) {
                BlinkAfterimageEntity trace = new BlinkAfterimageEntity(level);
                trace.setPos(pulled.position());
                trace.setYRot(pulled.getYRot());
                trace.setTrailOnly();
                level.addFreshEntity(trace);
                level.sendParticles(ModParticles.STAR_SPARK.get(), pulled.getX(), pulled.getEyeY() - 0.3, pulled.getZ(),
                        7, 0.2, 0.3, 0.2, 0.05);
            }
        }
        if (pulled == caster) pulled.resetFallDistance();
    }

    private void cocoon(ServerLevel level, LivingEntity caster, LivingEntity target, int age) {
        int elapsed = age - arrival();
        if (age < duration()) {
            if (target.distanceToSqr(caster) > 24 * 24) return;
            if (CompassSpells.canReel(target)) {
                target.addEffect(new MobEffectInstance(ModEffects.SILK_COCOON, 4, 0, false, false, true), caster);
            }
            if (elapsed % 20 == 0) {
                DamageSources.applyDamage(target, power * 0.22F, ModSpells.SILK_MOTHS.get().getDamageSource(this, caster));
            }
        } else {
            DamageSources.applyDamage(target, power * 0.65F, ModSpells.SILK_MOTHS.get().getDamageSource(this, caster));
            if (target.isAlive()) PrismaticSynergyHandler.applyRefraction(target, 100, 1);
            level.sendParticles(ModParticles.STAR_SPARK.get(), target.getX(), target.getEyeY() - 0.35, target.getZ(),
                    32, 0.45, 0.50, 0.45, 0.15);
            level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 1.6F);
        }
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
