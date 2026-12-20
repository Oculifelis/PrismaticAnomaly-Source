package com.oculifelis.prismaticanomaly.entity.mob;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The warden beasts that guard the refracted spires: Prism Stag, Lantern Ape, Lantern-Chest Ape and Crest Raptor. Each
 * walks and fights with a plain melee hit plus two moves of its own. A move runs as an action: the beast holds still or
 * follows the move's own motion, and the move's effect lands on a set tick. The move and the tick it began are synced,
 * so the client plays the matching clip of the beast's kit model from the same start.
 */
public abstract class WardenBeastEntity extends Monster {
    protected static final int NONE = 0;
    protected static final int SPECIAL = 1;
    protected static final int CAST = 2;
    /** The moves as the client sees them in {@link #shownMove()}. */
    public static final int SPECIAL_MOVE = SPECIAL, CAST_MOVE = CAST;

    /** Which move the client should show ({@link #NONE}, {@link #SPECIAL} or {@link #CAST}) and the game tick it began. */
    private static final EntityDataAccessor<Byte> SHOWN = SynchedEntityData.defineId(WardenBeastEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> SHOWN_AT = SynchedEntityData.defineId(WardenBeastEntity.class, EntityDataSerializers.LONG);
    /** The game tick the last melee strike began, so the client plays its "attack" clip from the same start. */
    private static final EntityDataAccessor<Long> MELEE_AT = SynchedEntityData.defineId(WardenBeastEntity.class, EntityDataSerializers.LONG);

    private int action = NONE;
    private int actionTicks = 0;
    private int actionLength = 0;
    /** quiet ticks after any move, so two moves never run back to back */
    private int restTicks = 40;
    /** ticks into the running melee strike, or -1 */
    private int meleeTicks = -1;
    private LivingEntity meleeTarget;

    protected WardenBeastEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHOWN, (byte) NONE);
        builder.define(SHOWN_AT, 0L);
        builder.define(MELEE_AT, -1000L);
    }

    /** The move the client shows: {@link #NONE}, {@link #SPECIAL} or {@link #CAST}. */
    public int shownMove() {
        return entityData.get(SHOWN);
    }

    /** Ticks since the shown move began, with the partial tick. */
    public float shownAge(float partialTick) {
        return level().getGameTime() - entityData.get(SHOWN_AT) + partialTick;
    }

    /** Ticks since the last melee strike began, with the partial tick; past {@link #meleeLength()} once it is over. */
    public float meleeAge(float partialTick) {
        return level().getGameTime() - entityData.get(MELEE_AT) + partialTick;
    }

    /**
     * Length of the melee strike in ticks: the wind-up, the hit and the recovery of the "attack" clip. The melee goal's
     * hit starts the strike, and the damage lands on {@link #meleeHit()}, the frame the clip strikes.
     */
    public int meleeLength() {
        return 14;
    }

    /** Centre distance the beast backs off to while it strikes, so its head meets the target's front; 0 for none. */
    protected double meleeStandoff() {
        return 0;
    }

    /** The tick of the melee strike the damage lands on. */
    public int meleeHit() {
        return 6;
    }

    /** the registry path, which is also the name of its kit model and skin */
    public abstract String beastId();

    /** pick a move for this tick, or do nothing; only called when no move is running and the rest is over */
    protected abstract void chooseMove(ServerLevel level, LivingEntity target, double distSqr);

    /** one tick of a running move; {@code elapsed} counts from 0 */
    protected abstract void moveTick(ServerLevel level, int action, int elapsed, LivingEntity target);

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, meleeSpeed(), false) {
            @Override
            public boolean canUse() {
                return !isActing() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !isActing() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 14.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    protected double meleeSpeed() {
        return 1.15D;
    }

    public boolean isActing() {
        return action != NONE;
    }

    /** start a move, shown as its "special" or "cast" clip, for {@code length} ticks */
    protected void startMove(int which, int length) {
        action = which;
        actionTicks = 0;
        actionLength = length;
        getNavigation().stop();
        entityData.set(SHOWN, (byte) which);
        entityData.set(SHOWN_AT, level().getGameTime());
    }

    protected void endMove() {
        action = NONE;
        restTicks = 30 + random.nextInt(20);
        entityData.set(SHOWN, (byte) NONE);
    }

    /** Ticks into the running move, or -1. */
    public int moveTicks() {
        return action == NONE ? -1 : actionTicks;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity target = getTarget();
        if (meleeTicks >= 0) {
            int t = meleeTicks++;
            LivingEntity m = meleeTarget;
            if (m != null && m.isAlive()) {
                getLookControl().setLookAt(m, 30.0F, 30.0F);
                getNavigation().stop();
                // a long head or crown reaches past the hit box: step back to where it bites the target, not into it
                Vec3 away = position().subtract(m.position()).multiply(1, 0, 1);
                double d = away.length();
                if (meleeStandoff() > 0 && d > 1.0E-3 && d < meleeStandoff()) {
                    Vec3 v = away.scale(Math.min(0.12, (meleeStandoff() - d) * 0.5) / d);
                    setDeltaMovement(getDeltaMovement().add(v.x, 0, v.z));
                }
            }
            if (t == meleeHit() && m != null && m.isAlive() && !isActing()
                    && getAttackBoundingBox().inflate(0.5).intersects(m.getHitbox())) {
                super.doHurtTarget(m);
            }
            if (meleeTicks >= meleeLength()) {
                meleeTicks = -1;
                meleeTarget = null;
            }
        }
        if (action != NONE) {
            moveTick(sl, action, actionTicks, target);
            if (action != NONE && ++actionTicks >= actionLength) endMove();
            return;
        }
        if (restTicks > 0) {
            restTicks--;
            return;
        }
        if (target == null || !target.isAlive() || meleeTicks >= 0) return;
        chooseMove(sl, target, distanceToSqr(target));
    }

    /** The melee goal's hit starts the strike; its damage lands later, on {@link #meleeHit()}. */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (isActing() || meleeTicks >= 0 || !(target instanceof LivingEntity living)) return false;
        meleeTicks = 0;
        meleeTarget = living;
        entityData.set(MELEE_AT, level().getGameTime());
        swing(InteractionHand.MAIN_HAND);
        return true;
    }

    /** a flat direction toward the target, or the way it faces */
    protected Vec3 flatToward(LivingEntity target) {
        Vec3 d = target == null ? Vec3.ZERO : target.position().subtract(position()).multiply(1, 0, 1);
        if (d.lengthSqr() < 1.0E-4) {
            float yaw = getYRot() * ((float) Math.PI / 180F);
            return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        }
        return d.normalize();
    }

    protected void faceToward(Vec3 dir) {
        float yaw = (float) (Math.atan2(dir.z, dir.x) * (180F / Math.PI)) - 90.0F;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }
}
