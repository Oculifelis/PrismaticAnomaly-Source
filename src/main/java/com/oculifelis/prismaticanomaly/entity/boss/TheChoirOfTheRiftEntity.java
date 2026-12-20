package com.oculifelis.prismaticanomaly.entity.boss;

import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.datamap.BossStatsData;
import com.oculifelis.prismaticanomaly.datamap.PrismaticDataMaps;
import com.oculifelis.prismaticanomaly.entity.spell.GravityCarouselEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticSuperclusterEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionPrismEntity;
import com.oculifelis.prismaticanomaly.entity.spell.StarshardProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.SupernovaRiftEntity;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class TheChoirOfTheRiftEntity extends PrismaticBossEntity implements GeoEntity {
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(TheChoirOfTheRiftEntity.class, EntityDataSerializers.INT);
    /** Ticks left of the summoning, while the Choir climbs out of its rift; 0 once it is through. */
    private static final EntityDataAccessor<Integer> SUMMON = SynchedEntityData.defineId(TheChoirOfTheRiftEntity.class, EntityDataSerializers.INT);
    public static final int SUMMON_TICKS = 90;
    private static final byte CAST_EVENT = 60;
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.the_choir_of_the_rift.idle");
    private static final RawAnimation CAST_ANIM = RawAnimation.begin().thenPlay("animation.the_choir_of_the_rift.cast");
    private static final RawAnimation DEATH_ANIM = RawAnimation.begin().thenPlayAndHold("animation.the_choir_of_the_rift.death");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.prismatic_anomaly.the_choir_of_the_rift"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_12
    );

    private int castCooldown = 40;
    private int castAnimTicks = 0;
    /** Cast length and the tick the spell leaves, matched to the strike frame of the cast animation (0.65 s). */
    public static final int CAST_TICKS = 32;
    public static final int CAST_RELEASE = 13;
    private int pendingSpell = -1;
    private int pendingTicks = 0;
    private Vec3 lashAt = Vec3.ZERO;
    private boolean statsApplied = false;
    private boolean supernovaUsedInPhaseThree = false;

    public TheChoirOfTheRiftEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.xpReward = 180;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BossStatsData.DEFAULT.maxHealth())
                .add(Attributes.ARMOR, BossStatsData.DEFAULT.armor())
                .add(Attributes.ARMOR_TOUGHNESS, BossStatsData.DEFAULT.armorToughness())
                .add(Attributes.ATTACK_DAMAGE, BossStatsData.DEFAULT.attackDamage())
                .add(Attributes.FLYING_SPEED, 0.55D)
                .add(Attributes.MOVEMENT_SPEED, 0.35D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D);
    }

    private BossStatsData getBossStats() {
        BossStatsData data = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(this.getType()).getData(PrismaticDataMaps.BOSS_STATS);
        return data != null ? data : BossStatsData.DEFAULT;
    }

    private void applyDataMapStatsIfNeeded() {
        if (statsApplied || level().isClientSide) return;
        statsApplied = true;
        BossStatsData stats = getBossStats();
        if (getAttribute(Attributes.MAX_HEALTH) != null) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(stats.maxHealth());
            setHealth((float) stats.maxHealth());
        }
        if (getAttribute(Attributes.ARMOR) != null) getAttribute(Attributes.ARMOR).setBaseValue(stats.armor());
        if (getAttribute(Attributes.ARMOR_TOUGHNESS) != null) getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(stats.armorToughness());
        if (getAttribute(Attributes.ATTACK_DAMAGE) != null) getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(stats.attackDamage());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, 1);
        builder.define(SUMMON, 0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 32.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override protected ServerBossEvent deathBar() { return bossEvent; }
    @Override public BossDeathStyle deathStyle() { return BossDeathStyle.CHOIR; }

    /** The eye, where the black sun opens. */
    @Override
    public Vec3 deathCore() {
        return position().add(0, 1.94, 0).add(Vec3.directionFromRotation(0, yBodyRot).scale(0.25));
    }

    public int getPhase() {
        return this.entityData.get(PHASE);
    }

    /** Starts the rift opening; the altar and the Rift Resonator call this right after adding the Choir. */
    public void beginSummoning() {
        this.entityData.set(SUMMON, SUMMON_TICKS);
    }

    public boolean isSummoning() {
        return this.entityData.get(SUMMON) > 0;
    }

    /** How far through the summoning it is, 0 at the first tear to 1 when the rift has closed. */
    public float summonProgress(float partialTick) {
        int left = this.entityData.get(SUMMON);
        if (left <= 0) {
            return 1.0F;
        }
        return Math.min(1.0F, (SUMMON_TICKS - left + partialTick) / SUMMON_TICKS);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        // nothing but /kill and the void touches it while it is still coming through the rift
        return super.isInvulnerableTo(source)
                || (isSummoning() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == CAST_EVENT) {
            castAnimTicks = CAST_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isDeadOrDying()) return;
        applyDataMapStatsIfNeeded();
        this.setNoGravity(true);

        if (castAnimTicks > 0) castAnimTicks--;

        if (isSummoning()) {
            // held still in the rift until it is through: no drifting, no spells
            setDeltaMovement(Vec3.ZERO);
            if (!level().isClientSide) {
                this.entityData.set(SUMMON, this.entityData.get(SUMMON) - 1);
                bossEvent.setProgress(summonProgress(0.0F));
            }
            return;
        }

        if (level() instanceof ServerLevel sl) {
            bossEvent.setProgress(getHealth() / getMaxHealth());
            updatePhase(sl);
            if (tickCount % 5 == 0) {
                sl.sendParticles(ModParticles.NEON_RUNE.get(), getX(), getY() + 1.8, getZ(), 2, 1.1, 0.9, 1.1, 0.02);
            }
            LivingEntity target = getTarget();
            if (target != null && target.isAlive()) {
                hoverAroundTarget(target);
                if (pendingSpell >= 0) {
                    if (--pendingTicks <= 0) {
                        int spell = pendingSpell;
                        pendingSpell = -1;
                        releaseSpell(sl, target, spell);
                    }
                } else if (--castCooldown <= 0) {
                    performSpellAttack(sl, target);
                }
            } else {
                pendingSpell = -1;
            }
        }
    }

    private void updatePhase(ServerLevel sl) {
        BossStatsData stats = getBossStats();
        float ratio = getHealth() / getMaxHealth();
        int newPhase = ratio <= stats.phaseThreeThreshold() ? 3 : (ratio <= stats.phaseTwoThreshold() ? 2 : 1);
        if (newPhase != getPhase()) {
            this.entityData.set(PHASE, newPhase);
            bossEvent.setColor(newPhase == 3 ? BossEvent.BossBarColor.PINK : BossEvent.BossBarColor.BLUE);
            sl.playSound(null, blockPosition(), ModSounds.CHOIR_PHASE.get(), SoundSource.HOSTILE, 2.2F, 1.0F + newPhase * 0.1F);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 1.8, getZ(), 60, 1.5, 1.5, 1.5, 0.25);
        }
    }

    private void hoverAroundTarget(LivingEntity target) {
        double dist = distanceTo(target);
        Vec3 desired = target.position().add(0, 4.5, 0);
        Vec3 delta = desired.subtract(position());
        if (dist > 14.0) {
            setDeltaMovement(getDeltaMovement().lerp(delta.normalize().scale(0.32), 0.1));
        } else if (dist < 6.0) {
            setDeltaMovement(getDeltaMovement().lerp(delta.normalize().scale(-0.22).add(0, 0.1, 0), 0.1));
        } else {
            double orbitAngle = tickCount * 0.04;
            Vec3 strafe = new Vec3(Math.cos(orbitAngle) * 0.18, (desired.y - getY()) * 0.08, Math.sin(orbitAngle) * 0.18);
            setDeltaMovement(getDeltaMovement().lerp(strafe, 0.12));
        }
    }

    /** The client's cast clock: ticks since the cast began, or -1 when it is not casting. */
    public float castAge(float partialTick) {
        return castAnimTicks > 0 ? CAST_TICKS - castAnimTicks + partialTick : -1.0F;
    }

    private static final int SPELL_SUPERNOVA = 0, SPELL_VOLLEY = 1, SPELL_LASH = 2, SPELL_CAROUSEL = 3;

    /** Starts the cast: the wings draw back now, the spell leaves on the strike frame. */
    private void performSpellAttack(ServerLevel sl, LivingEntity target) {
        BossStatsData stats = getBossStats();
        int phase = getPhase();
        castAnimTicks = CAST_TICKS;
        // the cast animation runs on the client, so tell it
        sl.broadcastEntityEvent(this, CAST_EVENT);

        int spell;
        if (phase == 3 && !supernovaUsedInPhaseThree) {
            supernovaUsedInPhaseThree = true;
            spell = SPELL_SUPERNOVA;
            sl.playSound(null, blockPosition(), ModSounds.SUPERNOVA_CHARGE.get(), SoundSource.HOSTILE, 2.5F, 0.9F);
            castCooldown = stats.baseCastIntervalTicks() + 30 - CAST_RELEASE;
        } else {
            int roll = random.nextInt(phase == 1 ? 2 : 3);
            spell = roll == 0 ? SPELL_VOLLEY : roll == 1 ? SPELL_LASH : SPELL_CAROUSEL;
            // the wind-up is part of the old interval, so casts come just as often as before
            castCooldown = Math.max(25, stats.baseCastIntervalTicks() - (phase - 1) * 10) - CAST_RELEASE;
        }
        if (spell == SPELL_LASH) {
            // the lash lands where the target stood when the wings drew back: a ring of runes marks it
            lashAt = target.position();
            // the same ring of 24 runes, now held still on the ring until the lash lands, with a fainter rune between each
            for (int i = 0; i < 48; i++) {
                double a = i * (Math.PI * 2.0 / 48.0);
                double r = i % 2 == 0 ? 3.5 : 3.2;
                sl.sendParticles(ModParticles.LASH_RUNE.get(), lashAt.x + Math.cos(a) * r, lashAt.y + (i % 2 == 0 ? 0.25 : 0.15),
                        lashAt.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
        }
        pendingSpell = spell;
        pendingTicks = CAST_RELEASE;
    }

    private void releaseSpell(ServerLevel sl, LivingEntity target, int spell) {
        BossStatsData stats = getBossStats();
        float mult = (float) stats.spellPowerMultiplier();
        int phase = getPhase();
        if (spell == SPELL_SUPERNOVA) {
            SupernovaRiftEntity rift = new SupernovaRiftEntity(sl, this, 28.0F * mult, 13.0F);
            rift.setPos(target.getX(), target.getY() + 0.1, target.getZ());
            sl.addFreshEntity(rift);
        } else if (spell == SPELL_VOLLEY) {
            // Starshard Volley fan
            sl.playSound(null, blockPosition(), ModSounds.STARSHARD_CAST.get(), SoundSource.HOSTILE, 1.6F, 1.0F);
            Vec3 dir = target.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
            int count = 4 + phase;
            for (int i = 0; i < count; i++) {
                float yaw = (i - (count - 1) / 2.0F) * 0.16F;
                StarshardProjectile shard = new StarshardProjectile(sl, this, 7.0F * mult);
                shard.setPos(getX(), getEyeY(), getZ());
                shard.setDeltaMovement(dir.yRot(yaw).scale(1.35));
                sl.addFreshEntity(shard);
            }
            // once per volley, not once per shard
            if (this.tickCount % 160 == 0) {
                PrismaticSuperclusterEntity cluster = new PrismaticSuperclusterEntity(sl, this, 14.0F, 5.2F);
                cluster.setPos(target.getX(), target.getY() + 0.05, target.getZ());
                sl.addFreshEntity(cluster);
            } else if (this.tickCount % 120 == 0) {
                RefractionPrismEntity prism = new RefractionPrismEntity(sl, this, 8.0F, sl.random.nextFloat(), 0);
                prism.setPos(getX(), getY() + 3.2, getZ());
                sl.addFreshEntity(prism);
            }
        } else if (spell == SPELL_LASH) {
            // Lash of the Choir close-mid burst, on the marked ring
            sl.playSound(null, blockPosition(), ModSounds.LASH_WHIP.get(), SoundSource.HOSTILE, 1.8F, 0.95F);
            AABB box = new AABB(lashAt, lashAt).inflate(3.5 + target.getBbWidth() * 0.5, 0, 3.5 + target.getBbWidth() * 0.5)
                    .expandTowards(0, target.getBbHeight(), 0).inflate(0, 3.5, 0);
            // the ring lands: sparks of split light thrown up and in from every rune, and a few stars at the middle
            for (int i = 0; i < 24; i++) {
                double a = i * (Math.PI * 2.0 / 24.0);
                double cx = Math.cos(a), cz = Math.sin(a);
                for (int k = 0; k < 2; k++) {
                    double up = 0.22 + 0.12 * k + sl.random.nextDouble() * 0.05;
                    sl.sendParticles(ModParticles.LASH_RUNE.get(), lashAt.x + cx * 3.5, lashAt.y + 0.3, lashAt.z + cz * 3.5,
                            0, -cx * (0.05 + 0.04 * k), up, -cz * (0.05 + 0.04 * k), 1.0);
                }
            }
            sl.sendParticles(ModParticles.STAR_SPARK.get(), lashAt.x, lashAt.y + 1.0, lashAt.z, 10, 1.2, 0.6, 1.2, 0.02);
            for (LivingEntity hit : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && e.isAlive())) {
                hit.hurt(ModDamageTypes.refraction(level(), this), 10.0F * mult);
            }
        } else {
            // Gravity Carousel
            sl.playSound(null, blockPosition(), ModSounds.CAROUSEL_HUM.get(), SoundSource.HOSTILE, 1.8F, 1.0F);
            GravityCarouselEntity carousel = new GravityCarouselEntity(sl, this, 11.0F * mult, 6.5F);
            carousel.setPos(target.getX(), target.getY() + 0.5, target.getZ());
            sl.addFreshEntity(carousel);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.CHOIR_AMBIENT.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("SupernovaUsed", supernovaUsedInPhaseThree);
        tag.putInt("Summon", this.entityData.get(SUMMON));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        supernovaUsedInPhaseThree = tag.getBoolean("SupernovaUsed");
        this.entityData.set(SUMMON, Math.max(0, Math.min(SUMMON_TICKS, tag.getInt("Summon"))));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 4, state -> {
            if (isDeadOrDying()) return software.bernie.geckolib.animation.PlayState.STOP;
            if (castAnimTicks > 0) {
                return state.setAndContinue(CAST_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));
        controllers.add(new AnimationController<>(this, "death_controller", 0, state ->
                isDeadOrDying() ? state.setAndContinue(DEATH_ANIM) : software.bernie.geckolib.animation.PlayState.STOP)
                .setAnimationSpeedHandler(boss -> 80.0 / BossDeathStyle.CHOIR.endTick()));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
