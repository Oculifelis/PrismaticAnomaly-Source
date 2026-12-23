package com.oculifelis.prismaticanomaly.entity.mob;

import com.oculifelis.prismaticanomaly.entity.spell.ChoirSlashEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionAegisEntity;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RefractedSentinelEntity extends Monster {
    private int aegisCooldown = 40;
    /** Set when an arrow or bolt hits it: the next aegis goes up as soon as it is ready, whatever the range. */
    private boolean shotAt;
    private int cleaveCooldown = 50;
    /** The move the client shows ({@link #MOVE_CLEAVE} or {@link #MOVE_AEGIS}) and the game tick it began. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Byte> MOVE_KIND =
            net.minecraft.network.syncher.SynchedEntityData.defineId(RefractedSentinelEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Long> MOVE_AT =
            net.minecraft.network.syncher.SynchedEntityData.defineId(RefractedSentinelEntity.class, net.minecraft.network.syncher.EntityDataSerializers.LONG);
    public static final int MOVE_CLEAVE = 1, MOVE_AEGIS = 2;
    /** The cleave lands this many ticks after the sword goes up; the barrier stands this many ticks after the arms go out. */
    public static final int CLEAVE_HIT = 10, AEGIS_RAISE = 6;
    /** ticks into the running cleave or aegis, or -1 */
    private int moveTicks = -1;
    private int move = 0;

    public RefractedSentinelEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 28;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 75.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65D)
                .add(Attributes.FOLLOW_RANGE, 26.0D);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE_KIND, (byte) 0);
        builder.define(MOVE_AT, -1000L);
    }

    /** The move shown: 0 none, {@link #MOVE_CLEAVE} or {@link #MOVE_AEGIS}. */
    public int shownMove() {
        return entityData.get(MOVE_KIND);
    }

    /** Ticks since the shown move began, with the partial tick. */
    public float shownAge(float partialTick) {
        return level().getGameTime() - entityData.get(MOVE_AT) + partialTick;
    }

    private void startMove(int which) {
        move = which;
        moveTicks = 0;
        entityData.set(MOVE_KIND, (byte) which);
        entityData.set(MOVE_AT, level().getGameTime());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.75D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            if (moveTicks >= 0) {
                moveTicks = -1;
                entityData.set(MOVE_KIND, (byte) 0);
            }
            return;
        }

        double distSqr = distanceToSqr(target);

        if (moveTicks >= 0) {
            int t = moveTicks++;
            getNavigation().stop();
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (move == MOVE_AEGIS && t == AEGIS_RAISE) raiseAegis(sl, target);
            if (move == MOVE_CLEAVE && t == CLEAVE_HIT) cleave(sl);
            if (moveTicks >= (move == MOVE_CLEAVE ? CLEAVE_HIT + 10 : AEGIS_RAISE + 8)) moveTicks = -1;
            return;
        }

        // Deploy a frontal Refraction Aegis barrier against a target 4-18 blocks away, or as soon as something shoots it.
        // The cooldown runs at any range, so a fight that stays close still sees the wall when the target steps back.
        if (aegisCooldown > 0) aegisCooldown--;
        if (aegisCooldown <= 0 && ((distSqr > 16.0 && distSqr < 324.0) || shotAt)) {
            startMove(MOVE_AEGIS);
            aegisCooldown = 160;
            shotAt = false;
            return;
        }

        // Prismatic Greatsword Cleave at close range: the sword goes up over the head and comes down on CLEAVE_HIT
        if (distSqr <= 25.0 && --cleaveCooldown <= 0) {
            startMove(MOVE_CLEAVE);
            cleaveCooldown = 70;
        }
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!level().isClientSide && source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile) {
            shotAt = true;
            aegisCooldown = Math.min(aegisCooldown, 10);
        }
        return super.hurt(source, amount);
    }

    private void raiseAegis(ServerLevel sl, LivingEntity target) {
        Vec3 toTarget = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        float wallYaw = (float) Math.toDegrees(Math.atan2(-toTarget.x, toTarget.z));
        RefractionAegisEntity aegis = new RefractionAegisEntity(sl, this, wallYaw);
        aegis.setPos(getX() + toTarget.x * 2.2, getY(), getZ() + toTarget.z * 2.2);
        sl.addFreshEntity(aegis);
        sl.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.8F, 0.9F);
    }

    private void cleave(ServerLevel sl) {
        ChoirSlashEntity slash = new ChoirSlashEntity(sl, 4.5F, this.getYRot());
        slash.setPos(getX(), getY() + 1.2, getZ());
        sl.addFreshEntity(slash);
        sl.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6F, 0.75F);
        AABB aoe = getBoundingBox().inflate(4.2);
        for (LivingEntity victim : sl.getEntitiesOfClass(LivingEntity.class, aoe, e -> e != this && e.isAlive() && !e.isAlliedTo(this) && !com.oculifelis.prismaticanomaly.registry.ModTags.Entities.areKin(this, e))) {
            victim.hurt(sl.damageSources().mobAttack(this), 8.5F);
            PrismaticSynergyHandler.applyRefraction(victim, 140, 1);
        }
        sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 1.2, getZ(), 20, 1.4, 0.5, 1.4, 0.12);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }
}
