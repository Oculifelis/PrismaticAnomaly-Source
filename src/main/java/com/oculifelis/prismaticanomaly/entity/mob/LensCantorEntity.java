package com.oculifelis.prismaticanomaly.entity.mob;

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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * The Lens Cantor, of the Prismweaver order: a tall thin cantor whose head is a gold tube of lenses. It keeps its distance
 * and raises the prism between its hands into line with the lens; the beam locks on for two seconds, then burns. Breaking
 * line of sight stops it. Found in Refracted Observatories, and now and then with acolytes.
 */
public class LensCantorEntity extends Monster {
    /** The locked target's entity id, or -1, and the game tick the lock began; synced so the client draws the beam. */
    private static final EntityDataAccessor<Integer> BEAM_TARGET = SynchedEntityData.defineId(LensCantorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> BEAM_AT = SynchedEntityData.defineId(LensCantorEntity.class, EntityDataSerializers.LONG);

    /** Ticks of the lock before the burn, of the burn, between burn hits, and of rest after a beam. */
    public static final int LOCK_TICKS = 40, BURN_TICKS = 24, BURN_EVERY = 6, COOLDOWN = 70;
    public static final float BURN_DAMAGE = 3.0F;
    public static final double RANGE = 20.0, KEEP_AWAY = 8.0;

    private int cooldown = 40;
    private int beamTicks = -1;

    public LensCantorEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 36.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.26D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.ARMOR, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BEAM_TARGET, -1);
        builder.define(BEAM_AT, 0L);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new KeepDistanceGoal());
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 20.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** The entity the beam is locked on, client or server, or null. */
    public Entity beamTarget() {
        int id = entityData.get(BEAM_TARGET);
        return id < 0 ? null : level().getEntity(id);
    }

    /** Ticks since the lock began, with the partial tick. */
    public float beamAge(float partialTick) {
        return level().getGameTime() - entityData.get(BEAM_AT) + partialTick;
    }

    public boolean isBeaming() {
        return beamTicks >= 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity target = getTarget();
        if (beamTicks >= 0) {
            beamTick(sl, target);
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (target != null && target.isAlive() && distanceToSqr(target) < RANGE * RANGE && hasLineOfSight(target)) {
            beamTicks = 0;
            getNavigation().stop();
            entityData.set(BEAM_TARGET, target.getId());
            entityData.set(BEAM_AT, sl.getGameTime());
            sl.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 0.8F, 1.8F);
        }
    }

    private void beamTick(ServerLevel level, LivingEntity target) {
        if (target == null || !target.isAlive() || target.getId() != entityData.get(BEAM_TARGET)
                || !hasLineOfSight(target) || distanceToSqr(target) > (RANGE + 4) * (RANGE + 4)) {
            stopBeam(level, true);
            return;
        }
        getNavigation().stop();
        getLookControl().setLookAt(target, 60.0F, 60.0F);
        faceToward(target);
        int t = beamTicks++;
        if (t == LOCK_TICKS) {
            level.playSound(null, blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0F, 1.4F);
        }
        if (t >= LOCK_TICKS && (t - LOCK_TICKS) % BURN_EVERY == 0) {
            if (target.hurt(damageSources().indirectMagic(this, this), BURN_DAMAGE)) {
                target.igniteForSeconds(3);
            }
            Vec3 p = target.getBoundingBox().getCenter();
            level.sendParticles(ModParticles.STAR_SPARK.get(), p.x, p.y, p.z, 8, 0.25, 0.35, 0.25, 0.05);
        }
        if (t >= LOCK_TICKS + BURN_TICKS) stopBeam(level, false);
    }

    private void stopBeam(ServerLevel level, boolean broken) {
        beamTicks = -1;
        cooldown = broken ? COOLDOWN / 2 : COOLDOWN;
        entityData.set(BEAM_TARGET, -1);
        if (broken) level.playSound(null, blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.7F, 1.6F);
    }

    private void faceToward(LivingEntity target) {
        Vec3 d = target.position().subtract(position());
        float yaw = (float) (Math.atan2(d.z, d.x) * (180F / Math.PI)) - 90.0F;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BeamCooldown", cooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cooldown = tag.getInt("BeamCooldown");
    }

    /** Backs off when the target comes too close, closes in when it is out of range; holds still while beaming. */
    private final class KeepDistanceGoal extends Goal {
        private int repath;

        KeepDistanceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 30.0F, 30.0F);
            if (isBeaming()) return;
            if (--repath > 0) return;
            repath = 10;
            double d = distanceTo(t);
            if (d < KEEP_AWAY) {
                Vec3 away = position().subtract(t.position()).multiply(1, 0, 1);
                if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
                Vec3 to = position().add(away.normalize().scale(6.0));
                getNavigation().moveTo(to.x, to.y, to.z, 1.1D);
            } else if (d > RANGE - 4 || !hasLineOfSight(t)) {
                getNavigation().moveTo(t, 1.0D);
            } else {
                getNavigation().stop();
            }
        }
    }
}
