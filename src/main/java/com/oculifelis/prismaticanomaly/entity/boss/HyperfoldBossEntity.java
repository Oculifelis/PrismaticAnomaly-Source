package com.oculifelis.prismaticanomaly.entity.boss;

import com.oculifelis.prismaticanomaly.registry.ModTags;
import com.oculifelis.prismaticanomaly.datamap.BossStatsData;
import com.oculifelis.prismaticanomaly.datamap.PrismaticDataMaps;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.Optional;
import com.oculifelis.prismaticanomaly.entity.HyperfoldGeometry;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticAfterburnEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionArcEntity;
import com.oculifelis.prismaticanomaly.entity.spell.KaleidoscopeDomainEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionPrismEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RiftJavelinProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.StarshardProjectile;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class HyperfoldBossEntity extends PrismaticBossEntity {
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.prismatic_anomaly.the_hyperfold"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private static final EntityDataAccessor<Byte> MOVE_KIND = SynchedEntityData.defineId(HyperfoldBossEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> MOVE_AT = SynchedEntityData.defineId(HyperfoldBossEntity.class, EntityDataSerializers.LONG);

    /** Moves: the shape folds in and gathers light for its wind-up, then unfolds as the attack leaves. */
    public static final byte LASH = 1, VOLLEY = 2, PRISMS = 3, JAVELIN = 4, COLLAPSE = 5, BLINK = 6;
    private static final int[] WINDUP = {0, 12, 10, 10, 14, 24, 10};
    /** Ticks the unfolding after a release lasts. */
    public static final int UNFOLD = 12;
    /** Reach of the collapse pulse, shown on the ground while it gathers. */
    public static final double COLLAPSE_RADIUS = 10.0;

    private int attackCooldown = 35;
    private int phaseShiftCooldown = 110;
    private byte pending = 0;
    private int pendingTicks = 0;

    public HyperfoldBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noCulling = true;
        this.xpReward = 180;
    }

    /** Used when a pack leaves the Hyperfold out of the boss stats data map. */
    private static final BossStatsData DEFAULT_STATS = new BossStatsData(450.0, 10.0, 0.0, 14.0, 1.0, 0.5F, 0.35F, 44, 1.0, 0, Optional.empty());

    /** Its entry in the boss stats data map. It has no third phase and no heart, so those numbers do nothing here. */
    private BossStatsData stats() {
        BossStatsData data = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(getType()).getData(PrismaticDataMaps.BOSS_STATS);
        return data != null ? data : DEFAULT_STATS;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, DEFAULT_STATS.maxHealth())
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, DEFAULT_STATS.attackDamage())
                .add(Attributes.ARMOR, DEFAULT_STATS.armor())
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE_KIND, (byte) 0);
        builder.define(MOVE_AT, -1000L);
    }

    public static int windup(int kind) {
        return kind > 0 && kind < WINDUP.length ? WINDUP[kind] : 0;
    }

    public int shownMove() {
        return this.entityData.get(MOVE_KIND);
    }

    /** Ticks since the shown move began; past its wind-up plus the unfold it is over. */
    public float shownAge(float partialTick) {
        return level().getGameTime() - this.entityData.get(MOVE_AT) + partialTick;
    }

    private void startMove(byte kind) {
        pending = kind;
        pendingTicks = WINDUP[kind];
        this.entityData.set(MOVE_KIND, kind);
        this.entityData.set(MOVE_AT, level().getGameTime());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 32.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossBar.removePlayer(player);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override protected ServerBossEvent deathBar() { return bossBar; }
    @Override public BossDeathStyle deathStyle() { return BossDeathStyle.HYPERFOLD; }
    @Override public Vec3 deathCore() { return position().add(0, HyperfoldGeometry.radius(HyperfoldGeometry.BOSS_SCALE) + HyperfoldGeometry.BOB, 0); }

    @Override
    public void tick() {
        if (!level().isClientSide && isAlive()) {
            Vec3 movement = getDeltaMovement();
            double floor = HyperfoldGeometry.hoverFloor(this, getX() + movement.x, getY(), getZ() + movement.z, HyperfoldGeometry.BOSS_SCALE);
            if (floor > getY()) setPos(getX(), floor, getZ());
            if (getY() + movement.y < floor) setDeltaMovement(movement.x, 0, movement.z);
        }
        super.tick();
        if (isDeadOrDying()) return;
        applyStatsOnce(stats());
        this.bossBar.setProgress(this.getHealth() / this.getMaxHealth());

        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity target = getTarget();

        if (target != null && target.isAlive()) {
            // Smooth hovering orbit around the target 4 blocks off the ground
            double ang = tickCount * 0.035;
            Vec3 desired = target.position().add(Math.cos(ang) * 9.0, 1.35 + Math.sin(tickCount * 0.08) * 0.55, Math.sin(ang) * 9.0);
            Vec3 move = desired.subtract(position()).scale(0.08);
            setDeltaMovement(move);

            if (pending != 0) {
                if (pending == COLLAPSE && pendingTicks % 4 == 0) {
                    // the pulse's reach drawn on the ground as it gathers
                    for (int i = 0; i < 20; i++) {
                        double a = i * (Math.PI / 10.0) + pendingTicks * 0.05;
                        sl.sendParticles(ModParticles.NEON_RUNE.get(), getX() + Math.cos(a) * COLLAPSE_RADIUS, target.getY() + 0.2,
                                getZ() + Math.sin(a) * COLLAPSE_RADIUS, 1, 0.05, 0.05, 0.05, 0.0);
                    }
                }
                if (--pendingTicks <= 0) {
                    byte kind = pending;
                    pending = 0;
                    if (kind == BLINK) blink(sl, target, ang);
                    else release(sl, target, kind);
                }
            } else if (--phaseShiftCooldown <= 0) {
                startMove(BLINK);
                phaseShiftCooldown = 110;
            } else if (--attackCooldown <= 0) {
                int roll = sl.random.nextInt(5);
                startMove(new byte[]{LASH, VOLLEY, PRISMS, JAVELIN, COLLAPSE}[roll]);
                if (roll == 4) sl.playSound(null, blockPosition(), ModSounds.SUPERNOVA_CHARGE.get(), SoundSource.HOSTILE, 2.0F, 1.3F);
                // the wind-up is part of the old interval, so attacks come just as often as before
                int interval = stats().baseCastIntervalTicks();
                boolean hurried = getHealth() < getMaxHealth() * stats().phaseTwoThreshold();
                attackCooldown = Math.max(1, (hurried ? interval - 16 : interval) - WINDUP[pending]);
            }
        } else {
            pending = 0;
        }
    }

    private void blink(ServerLevel sl, LivingEntity target, double ang) {
        // Non-Euclidean 4D blink to opposite side of target + leave ground afterburn!
        PrismaticAfterburnEntity.spawn(sl, getX(), target.getY(), getZ(), 5.5F, 120, 0xB026FF);
        double blinkAng = ang + Math.PI;
        double x = target.getX() + Math.cos(blinkAng) * 10.0;
        double y = target.getY() + 1.6;
        double z = target.getZ() + Math.sin(blinkAng) * 10.0;
        y = Math.max(y, HyperfoldGeometry.hoverFloor(this, x, y, z, HyperfoldGeometry.BOSS_SCALE));
        setPos(x, y, z);
        sl.playSound(null, blockPosition(), ModSounds.HYPERFOLD_SHIFT.get(), SoundSource.HOSTILE, 2.8F, 0.55F);
        sl.sendParticles(ModParticles.NEON_RUNE.get(), getX(), getY(), getZ(), 32, 1.5, 1.5, 1.5, 0.12);
    }

    private void release(ServerLevel sl, LivingEntity target, byte kind) {
        float mult = (float) stats().spellPowerMultiplier();
        Vec3 center = HyperfoldGeometry.center(this, HyperfoldGeometry.BOSS_SCALE);
        if (kind == LASH) {
            // 4D Planar Lightning Lash
            Vec3 from = center;
            Vec3 to = target.getBoundingBox().getCenter();
            sl.addFreshEntity(new RefractionArcEntity(sl, from.x, from.y, from.z, to.x, to.y, to.z));
            target.hurt(ModDamageTypes.refraction(sl, this), 12.0F * mult);
            PrismaticSynergyHandler.applyRefraction(target, 160, 1);
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.0F, 1.4F);
        } else if (kind == VOLLEY) {
            // Radial Starshard Volley
            Vec3 dir = target.getEyePosition().subtract(center).normalize();
            for (int i = -2; i <= 2; i++) {
                StarshardProjectile shard = new StarshardProjectile(sl, this, 9.0F * mult);
                shard.setPos(center);
                Vec3 spread = dir.yRot(i * 0.18F);
                shard.shoot(spread.x, spread.y, spread.z, 1.45F, 1.5F);
                sl.addFreshEntity(shard);
            }
            sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 2.2F, 0.6F);
        } else if (kind == PRISMS) {
            // Summon 2 orbiting Refraction Prism laser turrets!
            for (int side : new int[]{-1, 1}) {
                RefractionPrismEntity prism = new RefractionPrismEntity(sl, this, 9.0F * mult, side > 0 ? 0.25F : 0.75F, side > 0 ? 4 : 0);
                prism.setPos(getX() + side * 2.8, getY() + 1.5, getZ());
                sl.addFreshEntity(prism);
            }
            sl.playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 2.5F, 0.8F);
        } else if (kind == JAVELIN) {
            // Throw a dimensional Rift Javelin directly at the player!
            Vec3 dir = target.getEyePosition().subtract(center).normalize();
            RiftJavelinProjectile jav = new RiftJavelinProjectile(sl, this, 14.0F * mult);
            jav.setPos(center);
            jav.setDeltaMovement(dir.scale(2.35));
            sl.addFreshEntity(jav);
            sl.playSound(null, blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.HOSTILE, 2.2F, 0.85F);
        } else {
            // Below 50% HP: Unleash a full Kaleidoscope Cataclysm mirror domain!
            if (getHealth() < getMaxHealth() * 0.55F && sl.random.nextFloat() < 0.45F) {
                KaleidoscopeDomainEntity domain = new KaleidoscopeDomainEntity(sl, this, 16.0F * mult, 9.5F);
                domain.setPos(target.getX(), target.getY() + 0.05, target.getZ());
                sl.addFreshEntity(domain);
            }
            // Hyperfold Collapse Pulse: AoE shockwave + afterburn
            AABB aoe = getBoundingBox().inflate(10.0);
            List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, aoe,
                    e -> e != this && e.isAlive() && !ModTags.Entities.areKin(this, e));
            for (LivingEntity v : victims) {
                v.hurt(ModDamageTypes.refraction(sl, this), 15.0F * mult);
                PrismaticSynergyHandler.detonateRefraction(sl, this, v, 10.0F * mult, 8.0);
            }
            PrismaticAfterburnEntity.spawn(sl, target.getX(), target.getY(), target.getZ(), 7.0F, 150, 0x00F0FF);
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3.0F, 0.5F);
        }
    }
}
