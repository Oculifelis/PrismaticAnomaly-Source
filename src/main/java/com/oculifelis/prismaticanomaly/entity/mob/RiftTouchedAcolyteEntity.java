package com.oculifelis.prismaticanomaly.entity.mob;

import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.phys.Vec3;

/**
 * The Rift-Touched Acolyte, of the Prismweaver order: a stooped acolyte the rift is turning to glass. Up close it draws
 * its staff back and sweeps it across everything in front; the first time it falls to half health it cracks open and
 * bursts glass shards at everything near it. Comes with the wisps on Prismatic Rift nights.
 */
public class RiftTouchedAcolyteEntity extends Monster {
    private static final EntityDataAccessor<Byte> SHOWN = SynchedEntityData.defineId(RiftTouchedAcolyteEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> SHOWN_AT = SynchedEntityData.defineId(RiftTouchedAcolyteEntity.class, EntityDataSerializers.LONG);

    public static final int NONE = 0, SWEEP = 1, BURST = 2;
    public static final int SWEEP_TICKS = 18, SWEEP_HIT = 8, BURST_TICKS = 24, BURST_HIT = 8;
    public static final double SWEEP_REACH = 2.8, BURST_RADIUS = 4.5;
    public static final float BURST_DAMAGE = 7.0F;

    private int move = NONE;
    private int moveTicks = 0;
    private boolean burst = false;

    public RiftTouchedAcolyteEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 42.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.ARMOR, 5.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHOWN, (byte) NONE);
        builder.define(SHOWN_AT, 0L);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false) {
            @Override
            public boolean canUse() {
                return move == NONE && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return move == NONE && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 14.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** {@link #NONE}, {@link #SWEEP} or {@link #BURST}. */
    public int shownMove() {
        return entityData.get(SHOWN);
    }

    public float shownAge(float partialTick) {
        return level().getGameTime() - entityData.get(SHOWN_AT) + partialTick;
    }

    /** Whether it has already cracked open. */
    public boolean hasBurst() {
        return burst;
    }

    private void start(int which) {
        move = which;
        moveTicks = 0;
        getNavigation().stop();
        entityData.set(SHOWN, (byte) which);
        entityData.set(SHOWN_AT, level().getGameTime());
    }

    /** The melee goal's hit starts the sweep instead; the sweep's own hit lands later. */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (move == NONE) start(SWEEP);
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && !burst && isAlive() && getHealth() <= getMaxHealth() * 0.5F) {
            burst = true;
            start(BURST);
        }
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl) || move == NONE) return;
        int t = moveTicks++;
        LivingEntity target = getTarget();
        if (move == SWEEP) {
            if (target != null) getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (t == SWEEP_HIT) sweep(sl);
            if (moveTicks >= SWEEP_TICKS) end();
        } else {
            if (t == 2) sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.5F, 0.6F);
            if (t == BURST_HIT) burstOut(sl);
            if (moveTicks >= BURST_TICKS) end();
        }
    }

    private void end() {
        move = NONE;
        entityData.set(SHOWN, (byte) NONE);
    }

    private Vec3 forward() {
        float yaw = yBodyRot * ((float) Math.PI / 180F);
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    private boolean ally(Entity e) {
        // the tag holds every rift creature and prism beast; the class checks keep the order's own kind safe without it
        return com.oculifelis.prismaticanomaly.registry.ModTags.Entities.areKin(this, e) || e instanceof PrismweaverAcolyteEntity || e instanceof LensCantorEntity
                || e instanceof RiftTouchedAcolyteEntity || e instanceof LumenWispEntity || e instanceof RefractedSentinelEntity;
    }

    /** The staff sweeps an arc in front: full damage to the target, a little less to the rest. */
    private void sweep(ServerLevel level) {
        level.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 0.8F);
        Vec3 fwd = forward();
        Vec3 c = position().add(fwd.scale(1.2)).add(0, 1.0, 0);
        level.sendParticles(ModParticles.STAR_SPARK.get(), c.x, c.y, c.z, 10, 0.8, 0.2, 0.8, 0.04);
        float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        LivingEntity target = getTarget();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SWEEP_REACH, 1.0, SWEEP_REACH),
                e -> e != this && e.isAlive() && !e.isSpectator() && !ally(e) && !(e instanceof Player p && p.isCreative()))) {
            Vec3 to = e.position().subtract(position()).multiply(1, 0, 1);
            double d = to.length();
            if (d > SWEEP_REACH + e.getBbWidth() * 0.5) continue;
            if (d > 0.5 && to.normalize().dot(fwd) < 0.1) continue;
            if (e.hurt(damageSources().mobAttack(this), e == target ? dmg : dmg * 0.7F)) {
                e.knockback(0.5, -fwd.x, -fwd.z);
            }
        }
    }

    /** It cracks open: glass shards out in every direction, hurting, refracting and throwing back what is near. */
    private void burstOut(ServerLevel level) {
        Vec3 c = position().add(0, 1.3, 0);
        level.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.6F, 0.7F);
        level.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.HOSTILE, 1.6F, 0.8F);
        for (int i = 0; i < 40; i++) {
            double a = random.nextDouble() * Math.PI * 2, up = random.nextDouble() * 0.8 - 0.2;
            Vec3 d = new Vec3(Math.cos(a), up, Math.sin(a)).normalize();
            level.sendParticles(ModParticles.STAR_SPARK.get(), c.x + d.x * 0.4, c.y + d.y * 0.4, c.z + d.z * 0.4, 0, d.x, d.y, d.z, 0.45);
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BURST_RADIUS),
                e -> e != this && e.isAlive() && !e.isSpectator() && !ally(e) && !(e instanceof Player p && p.isCreative()))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(c);
            double d = to.length();
            if (d > BURST_RADIUS) continue;
            if (!e.hurt(damageSources().mobAttack(this), BURST_DAMAGE * (float) (1 - 0.4 * d / BURST_RADIUS))) continue;
            PrismaticSynergyHandler.applyRefraction(e, 100, 1);
            Vec3 out = to.multiply(1, 0, 1);
            out = out.lengthSqr() < 1.0E-4 ? Vec3.ZERO : out.normalize().scale(0.6);
            e.push(out.x, 0.3, out.z);
            e.hurtMarked = true;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Burst", burst);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        burst = tag.getBoolean("Burst");
    }
}
