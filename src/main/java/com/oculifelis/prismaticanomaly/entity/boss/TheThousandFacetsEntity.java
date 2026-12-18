package com.oculifelis.prismaticanomaly.entity.boss;

import com.oculifelis.prismaticanomaly.datamap.BossStatsData;
import com.oculifelis.prismaticanomaly.datamap.FacetsFightData;
import com.oculifelis.prismaticanomaly.datamap.PrismaticDataMaps;
import com.oculifelis.prismaticanomaly.entity.spell.FacetGlassWallEntity;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShardProjectile;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShardWaveEntity;
import com.oculifelis.prismaticanomaly.entity.spell.FacetShockwaveEntity;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.core.BlockPos;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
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
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Thousand Facets: a heart gem in a storm of cut glass. Phase 1 is the small swarm. At phase 2 it calls crystals
 * down from the sky and they gather into the storm, eleven blocks across, with two shard fists. At phase 3 the storm
 * pulls together into a giant eighteen blocks tall. Each change runs for a set time (saved, so a reload or an unloaded
 * chunk resumes it) while the boss is invulnerable. Phases move on heart hits, not health lines. Every number comes from
 * the boss stats data map.
 */
public class TheThousandFacetsEntity extends PrismaticBossEntity {
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(TheThousandFacetsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SUMMON = SynchedEntityData.defineId(TheThousandFacetsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> ATTACK = SynchedEntityData.defineId(TheThousandFacetsEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> ATTACK_START = SynchedEntityData.defineId(TheThousandFacetsEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Vector3f> ATTACK_POS = SynchedEntityData.defineId(TheThousandFacetsEntity.class, EntityDataSerializers.VECTOR3);
    /** 0 closed, 1 a short heart window, 2 Heart Open (the swarm parts and the gem glows brighter). */
    private static final EntityDataAccessor<Byte> HEART = SynchedEntityData.defineId(TheThousandFacetsEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> REFORM = SynchedEntityData.defineId(TheThousandFacetsEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HEART_HITS = SynchedEntityData.defineId(TheThousandFacetsEntity.class, EntityDataSerializers.INT);

    public static final int SUMMON_TICKS = 90;

    public static final int NONE = 0, SPRAY = 1, ORBIT = 2, WALL = 3, FIST = 4, WAVE = 5, HEART_OPEN = 6,
            POUND = 7, RAIN = 8, SWEEP = 9;
    private static final int[][] POOLS = {{SPRAY, ORBIT, WALL}, {SPRAY, ORBIT, WALL, FIST, WAVE, HEART_OPEN}, {POUND, RAIN, SWEEP}};

    /** Hit boxes and heart heights of the three forms, in blocks, matched to their models. */
    public static final float SWARM_SIZE = 3.0F, SWARM_HEART_Y = 1.5F;
    public static final float STORM_WIDTH = 6.0F, STORM_HEIGHT = 9.0F, STORM_HEART_Y = 5.0F, STORM_SHELL = 9.0F;
    public static final float GIANT_WIDTH = 7.0F, GIANT_HEIGHT = 15.0F, GIANT_HEART_Y = 4.5F;
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.prismatic_anomaly.the_thousand_facets"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);

    private final FacetsHeartPart shell;
    private final FacetsHeartPart heart;
    private final FacetsHeartPart[] parts;

    private boolean statsApplied;
    private int cooldown = 40;
    private int lastAttack = NONE;
    private int attacksSinceWindow;
    /** An attack queued to come next (NONE for a free pick); kept in saves, and settable with /data for tests. */
    private int nextAttack = NONE;
    private int heartTicks;
    private long lastHeartHit = Long.MIN_VALUE;
    private final List<Entity> struck = new ArrayList<>();

    public TheThousandFacetsEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.shell = new FacetsHeartPart(this, false, SWARM_SIZE, SWARM_SIZE);
        this.heart = new FacetsHeartPart(this, true, heartSize(1), heartSize(1));
        this.parts = new FacetsHeartPart[]{shell, heart};
        // the parts take the ids right after the boss, so both sides agree on them
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.xpReward = 240;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, BossStatsData.DEFAULT.maxHealth())
                .add(Attributes.ARMOR, BossStatsData.DEFAULT.armor())
                .add(Attributes.ARMOR_TOUGHNESS, BossStatsData.DEFAULT.armorToughness())
                .add(Attributes.ATTACK_DAMAGE, BossStatsData.DEFAULT.attackDamage())
                .add(Attributes.FLYING_SPEED, 0.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    // ---------------------------------------------------------------- data

    private BossStatsData stats() {
        BossStatsData data = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(getType()).getData(PrismaticDataMaps.BOSS_STATS);
        return data != null ? data : BossStatsData.DEFAULT;
    }

    /** The fight numbers from the boss stats data map (synced, so the renderer reads the same values). */
    public FacetsFightData fight() {
        return stats().facetsOrDefault();
    }

    private void applyDataMapStatsIfNeeded() {
        if (statsApplied || level().isClientSide) return;
        statsApplied = true;
        BossStatsData stats = stats();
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
        builder.define(ATTACK, (byte) NONE);
        builder.define(ATTACK_START, 0L);
        builder.define(ATTACK_POS, new Vector3f());
        builder.define(HEART, (byte) 0);
        builder.define(REFORM, 0);
        builder.define(HEART_HITS, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key)) refreshDimensions();
    }

    // ---------------------------------------------------------------- client-readable state

    public int getPhase() { return entityData.get(PHASE); }
    public int attack() { return entityData.get(ATTACK); }
    public long attackStart() { return entityData.get(ATTACK_START); }
    public Vec3 attackPos() { Vector3f v = entityData.get(ATTACK_POS); return new Vec3(v.x, v.y, v.z); }
    public int heartState() { return entityData.get(HEART); }
    public boolean isHeartExposed() { return heartState() > 0; }
    public int heartHits() { return entityData.get(HEART_HITS); }
    public boolean isReforming() { return entityData.get(REFORM) > 0; }
    public boolean isSummoning() { return entityData.get(SUMMON) > 0; }

    /** Ticks since the current attack started, with the partial tick for smooth drawing. */
    public float attackAge(float partialTick) {
        return level().getGameTime() - attackStart() + partialTick;
    }

    /** 0 when a reform starts, 1 when it is done (or none is running). */
    public float reformProgress(float partialTick) {
        int left = entityData.get(REFORM);
        int length = reformLength(getPhase());
        return left <= 0 ? 1.0F : Mth.clamp((length - left + partialTick) / length, 0.0F, 1.0F);
    }

    /** Ticks the change into this phase runs: the sky call for the storm, the gathering for the giant. */
    public int reformLength(int phase) {
        FacetsFightData.Forms forms = fight().forms();
        return phase >= 3 ? forms.formTicks() : phase == 2 ? forms.callTicks() : 40;
    }

    /** Ticks left in the current change of form (0 when none is running). */
    public int reformTicksLeft() {
        return entityData.get(REFORM);
    }

    public float summonProgress(float partialTick) {
        int left = entityData.get(SUMMON);
        return left <= 0 ? 1.0F : Math.min(1.0F, (SUMMON_TICKS - left + partialTick) / SUMMON_TICKS);
    }

    public void beginSummoning() {
        entityData.set(SUMMON, SUMMON_TICKS);
    }

    public Vec3 heartPosition() {
        return position().add(0, heartHeight(getPhase()), 0);
    }

    /** Heart height above the boss's feet in each form, blocks. */
    public static float heartHeight(int phase) {
        return phase >= 3 ? GIANT_HEART_Y : phase == 2 ? STORM_HEART_Y : SWARM_HEART_Y;
    }

    private static float heartSize(int phase) {
        return phase >= 3 ? 2.2F : phase == 2 ? 2.4F : 1.4F;
    }

    @Override
    public Vec3 deathCore() {
        return heartPosition();
    }

    /** Shard Rain strike points and their strike tick, the same on both sides (seeded from the attack start). */
    public List<RainStrike> rainStrikes() {
        FacetsFightData.Rain rain = fight().shardRain();
        RandomSource random = RandomSource.create(attackStart() * 31L + getId());
        Vec3 centre = attackPos();
        List<RainStrike> out = new ArrayList<>(rain.count());
        for (int i = 0; i < rain.count(); i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double r = Math.sqrt(random.nextDouble()) * rain.radius();
            // the first strike lands where the target stood
            if (i == 0) r = 0;
            int at = rain.warnTicks() + i * 40 / Math.max(1, rain.count());
            out.add(new RainStrike(centre.add(Math.cos(angle) * r, 0, Math.sin(angle) * r), at));
        }
        return out;
    }

    public record RainStrike(Vec3 pos, int tick) {}

    public static final float RAIN_RADIUS = 1.4F;
    public static final float WAVE_WIDTH = 6.0F;

    /** Ticks an attack runs, from its start. */
    public int attackLength(int id) {
        FacetsFightData f = fight();
        return switch (id) {
            case SPRAY -> 24;
            case ORBIT -> f.orbitGrind().durationTicks();
            case WALL -> 16;
            case FIST -> f.facetFist().windupTicks() + 14;
            case WAVE -> 22;
            case HEART_OPEN -> f.heartOpenTicks();
            case POUND -> 36;
            case RAIN -> f.shardRain().warnTicks() + 52;
            case SWEEP -> f.sweep().windupTicks() + 14;
            default -> 0;
        };
    }

    // ---------------------------------------------------------------- parts and size

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts == null) return;
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isPickable() {
        // hits land on the shell and heart parts instead
        return false;
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return !(entity instanceof FacetGlassWallEntity) && super.canCollideWith(entity);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        int phase = getPhase();
        if (phase >= 3) return EntityDimensions.scalable(GIANT_WIDTH, GIANT_HEIGHT);
        if (phase == 2) return EntityDimensions.scalable(STORM_WIDTH, STORM_HEIGHT);
        return super.getDefaultDimensions(pose);
    }

    private void moveParts() {
        int phase = getPhase();
        Vec3 h = heartPosition();
        float hs = heartSize(phase);
        heart.resize(hs, hs);
        if (phase >= 3) {
            shell.resize(GIANT_WIDTH, GIANT_HEIGHT);
            placePart(shell, getX(), getY(), getZ());
        } else if (phase == 2) {
            // the storm's hit box sits round the heart, wider than the box it moves with
            shell.resize(STORM_SHELL, STORM_SHELL);
            placePart(shell, h.x, h.y - STORM_SHELL * 0.5, h.z);
        } else {
            shell.resize(SWARM_SIZE, SWARM_SIZE);
            placePart(shell, getX(), getY(), getZ());
        }
        placePart(heart, h.x, h.y - hs * 0.5, h.z);
    }

    private static void placePart(FacetsHeartPart part, double x, double y, double z) {
        part.xo = part.getX();
        part.yo = part.getY();
        part.zo = part.getZ();
        part.xOld = part.getX();
        part.yOld = part.getY();
        part.zOld = part.getZ();
        part.setPos(x, y, z);
    }

    // ---------------------------------------------------------------- damage

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source)
                || ((isSummoning() || isReforming()) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        // a hit on the boss itself is a hit on the swarm
        return super.hurt(source, amount * (float) stats().bodyDamageMultiplier() * (1.0F - resistance()));
    }

    /** Called by the parts. A hit on the bared heart deals full damage and counts toward the phase. */
    boolean hurtFromPart(FacetsHeartPart part, DamageSource source, float amount) {
        if (!part.heart || !isHeartExposed() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return hurt(source, amount);
        }
        if (isInvulnerableTo(source)) return false;
        FacetsFightData f = fight();
        float mult = f.heartDamageMultiplier() * (heartState() == 2 ? f.heartOpenDamageMultiplier() : 1.0F);
        boolean hurt = super.hurt(source, amount * mult);
        if (hurt && !level().isClientSide && isAlive()) {
            long now = level().getGameTime();
            if (lastHeartHit == Long.MIN_VALUE || now - lastHeartHit >= f.heartHitCooldownTicks()) {
                lastHeartHit = now;
                countHeartHit();
            }
        }
        return hurt;
    }

    private void countHeartHit() {
        if (!(level() instanceof ServerLevel sl)) return;
        int hits = heartHits() + 1;
        entityData.set(HEART_HITS, hits);
        Vec3 h = heartPosition();
        cue(sl, h, SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.8F + hits * 0.15F);
        sl.sendParticles(ModParticles.STAR_SPARK.get(), h.x, h.y, h.z, 18, 0.5, 0.5, 0.5, 0.2);
        int needed = stats().heartHitsPerPhase();
        if (needed > 0 && getPhase() < 3 && hits >= needed) setPhase(sl, getPhase() + 1);
    }

    /**
     * Damage resistance that climbs as health falls toward the phase line, so burning the swarm down gets harder until
     * the heart hits are done. None in phase 3 or when phases follow health lines.
     */
    public float resistance() {
        BossStatsData stats = stats();
        int phase = getPhase();
        if (stats.heartHitsPerPhase() <= 0 || phase >= 3) return 0.0F;
        FacetsFightData.Resistance res = fight().phaseResistance();
        float line = phase == 1 ? stats.phaseTwoThreshold() : stats.phaseThreeThreshold();
        float start = res.start(phase, Math.min(1.0F, line + 0.13F));
        if (start <= line) return getHealth() / getMaxHealth() <= line ? res.maxResistance() : 0.0F;
        float t = Mth.clamp((start - getHealth() / getMaxHealth()) / (start - line), 0.0F, 1.0F);
        return res.maxResistance() * (float) Math.pow(t, res.curve());
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // ---------------------------------------------------------------- ticking

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 32.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override protected ServerBossEvent deathBar() { return bossEvent; }
    @Override public BossDeathStyle deathStyle() { return BossDeathStyle.FACETS; }

    @Override
    public void tick() {
        super.tick();
        moveParts();
        if (isDeadOrDying()) return;
        applyDataMapStatsIfNeeded();
        setNoGravity(true);

        if (level().isClientSide) clientFx();
        if (isSummoning()) {
            setDeltaMovement(Vec3.ZERO);
            if (!level().isClientSide) {
                entityData.set(SUMMON, entityData.get(SUMMON) - 1);
                bossEvent.setProgress(summonProgress(0.0F));
            }
            return;
        }
        if (!(level() instanceof ServerLevel sl)) return;

        bossEvent.setProgress(getHealth() / getMaxHealth());
        if (stats().heartHitsPerPhase() <= 0) phaseByHealth(sl);

        if (isReforming()) {
            setDeltaMovement(getDeltaMovement().scale(0.6));
            int left = entityData.get(REFORM) - 1;
            entityData.set(REFORM, left);
            tickReform(sl, getPhase(), reformLength(getPhase()) - left, left);
            return;
        }

        if (heartTicks > 0 && --heartTicks == 0) closeHeart();

        LivingEntity target = getTarget();
        int attack = attack();
        if (attack != NONE) {
            int age = (int) (level().getGameTime() - attackStart());
            tickAttack(sl, attack, age, target);
            if (age >= attackLength(attack)) finishAttack(sl, attack);
        } else if (target != null && target.isAlive()) {
            moveAround(target);
            // the heart window is the player's turn: no new attack while it is open
            if (!isHeartExposed() && --cooldown <= 0) startAttack(sl, target);
        } else {
            setDeltaMovement(getDeltaMovement().scale(0.8));
        }
        if (tickCount % 6 == 0) {
            Vec3 h = heartPosition();
            sl.sendParticles(ModParticles.NEON_RUNE.get(), h.x, h.y, h.z, 1, 1.0, 1.0, 1.0, 0.02);
        }
    }

    private void phaseByHealth(ServerLevel sl) {
        BossStatsData stats = stats();
        float ratio = getHealth() / getMaxHealth();
        int phase = ratio <= stats.phaseThreeThreshold() ? 3 : (ratio <= stats.phaseTwoThreshold() ? 2 : 1);
        if (phase > getPhase()) setPhase(sl, phase);
    }

    /** Moves the fight on to a later form at once, with its change of form; for commands and tests. */
    public void forcePhase(int phase) {
        if (level() instanceof ServerLevel sl && phase > getPhase() && phase <= 3) setPhase(sl, phase);
    }

    private void setPhase(ServerLevel sl, int phase) {
        entityData.set(PHASE, phase);
        entityData.set(HEART_HITS, 0);
        entityData.set(REFORM, reformLength(phase));
        entityData.set(ATTACK, (byte) NONE);
        closeHeart();
        struck.clear();
        attacksSinceWindow = 0;
        lastAttack = NONE;
        cooldown = 30;
        bossEvent.setColor(barColor(phase));
        Vec3 c = position().add(0, getBbHeight() * 0.5, 0);
        cue(sl, c, ModSounds.CHOIR_PHASE.get(), 2.3F, 0.75F + phase * 0.08F);
        cue(sl, c, SoundEvents.GLASS_BREAK, 2.0F, 0.6F);
        cue(sl, c, SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0F, 0.7F);
        sl.sendParticles(ModParticles.STAR_SPARK.get(), c.x, c.y, c.z, 70, 2.0, 2.0, 2.0, 0.3);
        if (phase >= 3) {
            // the giant stands on the floor
            double floor = groundY(sl, getX(), getY() + 1, getZ());
            setPos(getX(), floor, getZ());
        } else if (phase == 2) {
            // the storm's heart rises to its own height, so the small form's heart stays where it was
            setPos(getX(), getY() + SWARM_HEART_Y - STORM_HEART_Y + 1.5, getZ());
        }
        moveParts();
    }

    /**
     * One tick of a change of form. Phase 2: the sky is called down; shards streak in from above and land in the
     * storm, thickest at the middle of the call. Phase 3: the storm folds in on the heart and the giant stands up,
     * shaking the ground when its feet land.
     */
    private void tickReform(ServerLevel sl, int phase, int age, int left) {
        Vec3 h = heartPosition();
        int length = reformLength(phase);
        if (phase == 2) {
            float t = age / (float) length;
            int count = (int) (2 + 10 * Math.sin(Math.PI * Mth.clamp(t, 0, 1)));
            for (int i = 0; i < count; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double r = 2 + random.nextDouble() * 6;
                double x = h.x + Math.cos(a) * r, z = h.z + Math.sin(a) * r;
                sl.sendParticles(ModParticles.STAR_SPARK.get(), x, h.y + 6 + random.nextDouble() * 18, z, 0, 0, -1.6, 0, 1.0);
            }
            if (age % 6 == 0) sl.sendParticles(ModParticles.NEON_RUNE.get(), h.x, h.y, h.z, 6, 3.5, 3.5, 3.5, 0.05);
            if (age == length / 3 || age == length * 2 / 3) cue(sl, h, SoundEvents.AMETHYST_CLUSTER_BREAK, 2.4F, 0.6F + age / (float) length);
            if (left == 0) {
                cue(sl, h, SoundEvents.GLASS_BREAK, 2.4F, 0.5F);
                sl.sendParticles(ModParticles.STAR_SPARK.get(), h.x, h.y, h.z, 90, 4.0, 4.0, 4.0, 0.35);
            }
        } else if (phase >= 3) {
            if (age % 3 == 0) sl.sendParticles(ModParticles.STAR_SPARK.get(), h.x, h.y + 3, h.z, 14, 5.0, 5.0, 5.0, 0.12);
            if (age == length * 2 / 3) {
                cue(sl, position(), SoundEvents.GENERIC_EXPLODE.value(), 1.6F, 0.6F);
                cue(sl, position(), SoundEvents.AMETHYST_BLOCK_BREAK, 2.4F, 0.5F);
                sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 0.2, getZ(), 80, 4.0, 0.2, 4.0, 0.3);
            }
        } else if (left % 4 == 0) {
            sl.sendParticles(ModParticles.STAR_SPARK.get(), h.x, h.y, h.z, 10, 2.0, 2.0, 2.0, 0.05);
        }
    }

    /** Glints and grit round the glass, on the client only (no packets): the storm and giant shed light as they move. */
    private void clientFx() {
        if (isDeadOrDying() || isSummoning()) return;
        int phase = getPhase();
        Vec3 h = heartPosition();
        float spread = phase >= 3 ? 5.0F : phase == 2 ? 5.5F : 1.8F;
        int n = phase == 1 ? 1 : 3;
        for (int i = 0; i < n; i++) {
            double x = h.x + (random.nextDouble() - 0.5) * 2 * spread;
            double y = (phase >= 3 ? getY() + random.nextDouble() * GIANT_HEIGHT : h.y + (random.nextDouble() - 0.5) * 2 * spread * 0.8);
            double z = h.z + (random.nextDouble() - 0.5) * 2 * spread;
            level().addParticle(ModParticles.STAR_SPARK.get(), x, y, z, 0, -0.02, 0);
        }
        if (phase >= 2 && tickCount % 2 == 0) {
            // grit drifting down off the glass
            double x = h.x + (random.nextDouble() - 0.5) * 2 * spread;
            double z = h.z + (random.nextDouble() - 0.5) * 2 * spread;
            level().addParticle(ModParticles.NEON_RUNE.get(), x, h.y + (random.nextDouble() - 0.3) * spread, z, 0, -0.06, 0);
        }
    }

    private static BossEvent.BossBarColor barColor(int phase) {
        return phase >= 3 ? BossEvent.BossBarColor.PINK : phase == 2 ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.PURPLE;
    }

    private void moveAround(LivingEntity target) {
        if (getPhase() >= 3) {
            // the giant walks the floor toward the target and keeps arm's length
            Vec3 flat = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
            double dist = flat.length();
            double floor = groundY(level(), getX(), getY() + 1.5, getZ());
            Vec3 move = dist > 6.0 ? flat.normalize().scale(0.16) : dist < 3.5 ? flat.normalize().scale(-0.1) : Vec3.ZERO;
            setDeltaMovement(getDeltaMovement().lerp(new Vec3(move.x, (floor - getY()) * 0.3, move.z), 0.2));
            faceTowards(target.position());
            return;
        }
        boolean storm = getPhase() == 2;
        double dist = storm ? horizontal(target.position(), position()) : distanceTo(target);
        // the small swarm hangs over the target; the storm hangs low so its heart sits six blocks up
        Vec3 desired = target.position().add(0, storm ? 1.0 : 3.5, 0);
        Vec3 delta = desired.subtract(position());
        if (dist > (storm ? 18.0 : 13.0)) {
            setDeltaMovement(getDeltaMovement().lerp(delta.normalize().scale(0.3), 0.1));
        } else if (dist < (storm ? 8.0 : 5.0)) {
            setDeltaMovement(getDeltaMovement().lerp(delta.normalize().scale(-0.2).add(0, 0.08, 0), 0.1));
        } else {
            double orbit = tickCount * 0.035;
            Vec3 strafe = new Vec3(Math.cos(orbit) * 0.16, (desired.y - getY()) * 0.08, Math.sin(orbit) * 0.16);
            setDeltaMovement(getDeltaMovement().lerp(strafe, 0.12));
        }
    }

    private void faceTowards(Vec3 point) {
        double dx = point.x - getX();
        double dz = point.z - getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(Mth.rotLerp(0.25F, getYRot(), yaw));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    private void startAttack(ServerLevel sl, LivingEntity target) {
        int phase = getPhase();
        int[] pool = POOLS[phase - 1];
        int pick;
        boolean queued = false;
        for (int a : pool) queued |= a == nextAttack;
        if (queued) {
            pick = nextAttack;
        } else if (phase == 2 && attacksSinceWindow >= 4 && lastAttack != HEART_OPEN) {
            // Heart Open is the only way in during phase 2, so it never stays away long
            pick = HEART_OPEN;
        } else {
            do pick = pool[random.nextInt(pool.length)]; while (pick == lastAttack && pool.length > 1);
        }
        lastAttack = pick;
        nextAttack = NONE;
        struck.clear();
        Vec3 aim = target.position();
        if (pick == RAIN || pick == FIST || pick == WALL) aim = new Vec3(aim.x, groundY(sl, aim.x, aim.y + 0.5, aim.z), aim.z);
        entityData.set(ATTACK_POS, new Vector3f((float) aim.x, (float) aim.y, (float) aim.z));
        entityData.set(ATTACK_START, sl.getGameTime());
        entityData.set(ATTACK, (byte) pick);
        Vec3 c = position().add(0, getBbHeight() * 0.5, 0);
        switch (pick) {
            case HEART_OPEN -> {
                openHeart(2, fight().heartOpenTicks());
                cue(sl, heartPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, 2.4F, 0.6F);
                attacksSinceWindow = 0;
            }
            case FIST, SWEEP, POUND -> cue(sl, c, SoundEvents.AMETHYST_BLOCK_RESONATE, 2.2F, 0.5F);
            case RAIN -> cue(sl, c, ModSounds.CHOIR_PHASE.get(), 1.6F, 1.5F);
            default -> cue(sl, c, SoundEvents.AMETHYST_CLUSTER_STEP, 2.0F, 0.8F);
        }
    }

    private void finishAttack(ServerLevel sl, int attack) {
        entityData.set(ATTACK, (byte) NONE);
        struck.clear();
        int phase = getPhase();
        cooldown = Math.max(25, stats().baseCastIntervalTicks() - (phase - 1) * 10);
        if (attack == HEART_OPEN) {
            closeHeart();
            return;
        }
        attacksSinceWindow++;
        FacetsFightData f = fight();
        if (phase == 1 && attacksSinceWindow >= f.heartWindowEveryAttacks()) {
            attacksSinceWindow = 0;
            openHeart(1, f.phaseOneHeartWindowTicks());
        } else if (phase >= 3 && (attack == POUND || attack == SWEEP)) {
            openHeart(1, f.phaseOneHeartWindowTicks());
        }
        if (isHeartExposed()) cue(sl, heartPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.9F);
    }

    private void openHeart(int state, int ticks) {
        entityData.set(HEART, (byte) state);
        heartTicks = ticks;
    }

    private void closeHeart() {
        entityData.set(HEART, (byte) 0);
        heartTicks = 0;
    }

    // ---------------------------------------------------------------- attacks

    private void tickAttack(ServerLevel sl, int attack, int age, LivingEntity target) {
        FacetsFightData f = fight();
        Vec3 pos = attackPos();
        boolean holdStill = attack == HEART_OPEN || attack == POUND || attack == SWEEP || attack == RAIN || attack == FIST;
        if (attack == HEART_OPEN && getPhase() == 2) {
            // the storm sinks so its bared heart comes down to reach
            double floor = groundY(sl, getX(), getY() + STORM_HEART_Y, getZ());
            double want = floor + f.forms().stormHeartOpenHeight() - STORM_HEART_Y;
            setDeltaMovement(getDeltaMovement().scale(0.5).add(0, (want - getY()) * 0.08, 0));
        } else if (holdStill || target == null) setDeltaMovement(getDeltaMovement().scale(0.7));
        else moveAround(target);
        if (getPhase() >= 3) faceTowards(pos);

        switch (attack) {
            case SPRAY -> {
                if (age == 8 && target != null) spray(sl, target, f.shardSpray());
            }
            case ORBIT -> {
                FacetsFightData.Orbit orbit = f.orbitGrind();
                boolean storm = getPhase() == 2;
                float radius = storm ? f.forms().stormOrbitRadius() : orbit.radius();
                // the swarm tightens around the target as it grinds; the storm drifts over it
                if (target != null) {
                    Vec3 to = target.position().add(0, storm ? 1.0 : 0.5, 0).subtract(position());
                    if (to.length() > 1.0) setDeltaMovement(getDeltaMovement().lerp(to.normalize().scale(storm ? 0.14 : 0.22), 0.15));
                }
                if (age > 0 && age % orbit.intervalTicks() == 0) {
                    Vec3 c = heartPosition();
                    for (LivingEntity e : victims(new AABB(c, c).inflate(radius))) {
                        if (e.getBoundingBox().getCenter().distanceToSqr(c) <= radius * radius) strike(e, orbit.damage());
                    }
                    cue(sl, c, SoundEvents.AMETHYST_CLUSTER_HIT, 1.6F, 0.9F + random.nextFloat() * 0.3F);
                }
            }
            case WALL -> {
                if (age == 8) wall(sl, pos, f.glassWall());
            }
            case FIST -> {
                FacetsFightData.Fist fist = f.facetFist();
                float radius = fistRadius();
                if (age < fist.windupTicks() && age % 5 == 0) {
                    sl.sendParticles(ModParticles.STAR_SPARK.get(), pos.x, pos.y + 0.2, pos.z, 6, radius * 0.5, 0.05, radius * 0.5, 0.0);
                }
                if (age == fist.windupTicks()) {
                    cue(sl, pos, SoundEvents.GLASS_BREAK, 2.2F, 0.55F);
                    cue(sl, pos, SoundEvents.AMETHYST_BLOCK_BREAK, 2.2F, 0.6F);
                    sl.sendParticles(ModParticles.STAR_SPARK.get(), pos.x, pos.y + 0.4, pos.z, 40, radius * 0.5, 0.3, radius * 0.5, 0.2);
                    for (LivingEntity e : victims(new AABB(pos, pos).inflate(radius, 2.5, radius))) {
                        if (horizontal(e.position(), pos) <= radius && e.getY() - pos.y < 2.5) strike(e, fist.damage());
                    }
                }
            }
            case WAVE -> {
                if (age == 10 && target != null) {
                    FacetsFightData.Wave wave = f.shardWave();
                    double floor = groundY(sl, getX(), getY(), getZ());
                    Vec3 from = new Vec3(getX(), floor, getZ());
                    Vec3 dir = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
                    if (dir.lengthSqr() < 1.0E-4) dir = Vec3.directionFromRotation(0, getYRot());
                    FacetShardWaveEntity entity = new FacetShardWaveEntity(sl, this, from, dir.normalize(), wave.damage(), wave.length(), wave.speed(), WAVE_WIDTH);
                    sl.addFreshEntity(entity);
                    cue(sl, from, SoundEvents.GLASS_BREAK, 1.8F, 0.8F);
                }
            }
            case HEART_OPEN -> {
                if (age % 10 == 0) {
                    Vec3 h = heartPosition();
                    sl.sendParticles(ModParticles.STAR_SPARK.get(), h.x, h.y, h.z, 6, 0.6, 0.6, 0.6, 0.05);
                }
            }
            case POUND -> {
                FacetsFightData.Pound pound = f.groundPound();
                if (age == 20) {
                    Vec3 slam = poundPoint();
                    float radius = f.forms().giantPoundRadius();
                    cue(sl, slam, SoundEvents.GLASS_BREAK, 2.6F, 0.45F);
                    cue(sl, slam, ModSounds.SUPERNOVA_DETONATE.get(), 1.4F, 1.4F);
                    sl.sendParticles(ModParticles.STAR_SPARK.get(), slam.x, slam.y + 0.3, slam.z, 60, radius * 0.5, 0.2, radius * 0.5, 0.3);
                    for (LivingEntity e : victims(new AABB(slam, slam).inflate(radius, 2.5, radius))) {
                        if (horizontal(e.position(), slam) <= radius) strike(e, pound.damage());
                    }
                    sl.addFreshEntity(new FacetShockwaveEntity(sl, this, slam, pound.ringDamage(), pound.ringRadius(), pound.ringSpeed()));
                }
            }
            case RAIN -> {
                FacetsFightData.Rain rain = f.shardRain();
                for (RainStrike strike : rainStrikes()) {
                    if (strike.tick() != age) continue;
                    Vec3 p = strike.pos();
                    sl.sendParticles(ModParticles.STAR_SPARK.get(), p.x, p.y + 0.2, p.z, 8, 0.4, 0.1, 0.4, 0.1);
                    if (random.nextInt(3) == 0) cue(sl, p, SoundEvents.GLASS_BREAK, 1.0F, 1.1F + random.nextFloat() * 0.4F);
                    for (LivingEntity e : victims(new AABB(p, p).inflate(RAIN_RADIUS, 2.5, RAIN_RADIUS))) {
                        if (horizontal(e.position(), p) <= RAIN_RADIUS) strike(e, rain.damage());
                    }
                }
            }
            case SWEEP -> {
                FacetsFightData.Sweep sweep = f.sweep();
                if (age == sweep.windupTicks()) {
                    Vec3 c = position();
                    cue(sl, c, SoundEvents.PLAYER_ATTACK_SWEEP, 2.4F, 0.5F);
                    cue(sl, c, SoundEvents.GLASS_BREAK, 2.0F, 0.7F);
                    Vec3 facing = new Vec3(pos.x - c.x, 0, pos.z - c.z);
                    if (facing.lengthSqr() < 1.0E-4) facing = Vec3.directionFromRotation(0, getYRot());
                    facing = facing.normalize();
                    double halfArc = Math.toRadians(sweep.arcDegrees() * 0.5);
                    for (LivingEntity e : victims(getBoundingBox().inflate(sweep.reach(), 1.0, sweep.reach()))) {
                        Vec3 to = new Vec3(e.getX() - c.x, 0, e.getZ() - c.z);
                        double dist = to.length();
                        if (dist > sweep.reach() + getBbWidth() * 0.5 || e.getY() > c.y + GIANT_HEIGHT) continue;
                        double angle = dist < 1.0E-3 ? 0 : Math.acos(Mth.clamp(to.normalize().dot(facing), -1, 1));
                        if (angle <= halfArc) strike(e, sweep.damage());
                    }
                }
            }
            default -> {}
        }
    }

    /** The fist slam's reach: wider for the storm's big fists. */
    public float fistRadius() {
        return getPhase() == 2 ? fight().forms().stormFistRadius() : fight().facetFist().radius();
    }

    /** Where the giant's fists land in a ground pound, on the floor in front of it. */
    public Vec3 poundPoint() {
        Vec3 forward = Vec3.directionFromRotation(0, getYRot());
        Vec3 slam = position().add(forward.scale(fight().forms().giantPoundReach()));
        return new Vec3(slam.x, groundY(level(), slam.x, getY() + 1, slam.z), slam.z);
    }

    private void spray(ServerLevel sl, LivingEntity target, FacetsFightData.Spray spray) {
        Vec3 from = heartPosition();
        Vec3 dir = target.getBoundingBox().getCenter().subtract(from).normalize();
        double spread = Math.toRadians(spray.spreadDegrees());
        cue(sl, from, SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0F, 1.2F);
        for (int i = 0; i < spray.count(); i++) {
            double t = spray.count() == 1 ? 0 : (i / (double) (spray.count() - 1) - 0.5);
            Vec3 aim = dir.yRot((float) (t * spread)).add(0, (random.nextDouble() - 0.5) * 0.08, 0).normalize();
            FacetShardProjectile shard = new FacetShardProjectile(sl, this, spray.damage(), false, 60);
            shard.setPos(from.x, from.y, from.z);
            shard.setDeltaMovement(aim.scale(1.2));
            sl.addFreshEntity(shard);
        }
    }

    private void wall(ServerLevel sl, Vec3 targetPos, FacetsFightData.Wall wall) {
        Vec3 dir = new Vec3(targetPos.x - getX(), 0, targetPos.z - getZ());
        if (dir.lengthSqr() < 1.0E-4) dir = Vec3.directionFromRotation(0, getYRot());
        dir = dir.normalize();
        Vec3 across = new Vec3(-dir.z, 0, dir.x);
        // the wall rises behind the target, cutting off the retreat
        Vec3 centre = targetPos.add(dir.scale(3.0));
        for (int i = 0; i < wall.length(); i++) {
            double offset = i - (wall.length() - 1) * 0.5;
            Vec3 at = centre.add(across.scale(offset));
            double floor = groundY(sl, at.x, at.y + 2, at.z);
            FacetGlassWallEntity segment = new FacetGlassWallEntity(sl, wall.height(), wall.durationTicks());
            segment.setPos(at.x, floor, at.z);
            segment.setYRot((float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F);
            sl.addFreshEntity(segment);
        }
        cue(sl, centre, SoundEvents.AMETHYST_BLOCK_PLACE, 2.2F, 0.6F);
        cue(sl, centre, SoundEvents.GLASS_PLACE, 2.0F, 0.8F);
    }

    private List<LivingEntity> victims(AABB box) {
        return level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive() && !e.isSpectator() && !(e instanceof Player p && p.isCreative())
                        && !struck.contains(e) && !e.isAlliedTo(this));
    }

    private void strike(LivingEntity e, float damage) {
        if (e.hurt(ModDamageTypes.refraction(level(), this), damage)) {
            PrismaticSynergyHandler.applyRefraction(e, 130, 1);
        }
        // once per attack beat; ORBIT and RAIN clear it each pulse
        if (attack() != ORBIT && attack() != RAIN) struck.add(e);
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Top of the first solid floor at or below y, within 24 blocks. */
    public static double groundY(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, y, z).mutable();
        for (int i = 0; i < 24 && pos.getY() > level.getMinBuildHeight(); i++) {
            var state = level.getBlockState(pos);
            if (!state.getCollisionShape(level, pos).isEmpty()) {
                return pos.getY() + state.getCollisionShape(level, pos).max(net.minecraft.core.Direction.Axis.Y);
            }
            pos.move(0, -1, 0);
        }
        return Math.floor(y) - 24;
    }

    // ---------------------------------------------------------------- bar, save, sounds

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_CLUSTER_HIT;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("StatsApplied", statsApplied);
        tag.putInt("Phase", getPhase());
        tag.putInt("Summon", entityData.get(SUMMON));
        tag.putInt("HeartHits", heartHits());
        tag.putInt("AttacksSinceWindow", attacksSinceWindow);
        tag.putInt("Reform", entityData.get(REFORM));
        if (nextAttack != NONE) tag.putInt("NextAttack", nextAttack);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        statsApplied = tag.getBoolean("StatsApplied");
        int phase = Mth.clamp(tag.getInt("Phase"), 1, 3);
        entityData.set(PHASE, phase);
        bossEvent.setColor(barColor(phase));
        entityData.set(SUMMON, Mth.clamp(tag.getInt("Summon"), 0, SUMMON_TICKS));
        entityData.set(HEART_HITS, Math.max(0, tag.getInt("HeartHits")));
        attacksSinceWindow = Math.max(0, tag.getInt("AttacksSinceWindow"));
        // a change of form cut off by a save or an unloaded chunk picks up where it stopped
        entityData.set(REFORM, Mth.clamp(tag.getInt("Reform"), 0, reformLength(phase)));
        nextAttack = Mth.clamp(tag.getInt("NextAttack"), NONE, SWEEP);
        refreshDimensions();
        moveParts();
        if (hasCustomName()) bossEvent.setName(getDisplayName());
    }
}
