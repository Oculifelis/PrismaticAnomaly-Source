package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.config.PrismaticServerConfig;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ShatteredSelfEntity extends Entity {
    public static final int SHARDS = 7;
    public static final int CRACK_TICKS = 8;
    public static final int REFORM_TICKS = 12;
    private static final byte REFORM_GLINT = 60;
    private static final int REFORM_GLINT_TICKS = 63;
    public static final int CRACK = 0;
    public static final int FLIGHT = 1;
    public static final int REFORM = 2;

    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(ShatteredSelfEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(ShatteredSelfEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> PHASE_START =
            SynchedEntityData.defineId(ShatteredSelfEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FLIGHT_START =
            SynchedEntityData.defineId(ShatteredSelfEntity.class, EntityDataSerializers.LONG);
    private static final Map<UUID, ShatteredSelfEntity> ACTIVE = new HashMap<>();

    private record FlightAbilities(boolean mayFly, boolean flying, float speed) {}
    private final Map<UUID, Integer> hitShards = new HashMap<>();
    private final Vec3[] lastShardPositions = new Vec3[SHARDS];
    @Nullable private ServerPlayer owner;
    @Nullable private FlightAbilities oldAbilities;
    @Nullable private Vec3 lastClear;
    private int duration;
    private float damage;

    public ShatteredSelfEntity(EntityType<? extends ShatteredSelfEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public static boolean start(ServerPlayer player, int duration, float damage) {
        if (active(player) != null) return false;
        ShatteredSelfEntity form = new ShatteredSelfEntity(ModEntities.SHATTERED_SELF.get(), player.serverLevel());
        form.owner = player;
        form.duration = duration;
        form.damage = damage;
        form.entityData.set(OWNER, player.getId());
        form.setPos(player.position());
        form.setPhase(CRACK);
        if (!player.serverLevel().addFreshEntity(form)) return false;
        ACTIVE.put(player.getUUID(), form);
        return true;
    }

    @Nullable
    public static ShatteredSelfEntity active(ServerPlayer player) {
        ShatteredSelfEntity form = ACTIVE.get(player.getUUID());
        return form != null && !form.isRemoved() ? form : null;
    }

    public static void stopAll() {
        for (ShatteredSelfEntity form : List.copyOf(ACTIVE.values())) form.finish();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(PHASE, CRACK);
        builder.define(PHASE_START, 0L);
        builder.define(FLIGHT_START, -1L);
    }

    public int getOwnerId() {
        return entityData.get(OWNER);
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    public float phaseAge(float partialTick) {
        return Math.max(0, level().getGameTime() - entityData.get(PHASE_START)) + partialTick;
    }

    public boolean isDispersed() {
        return phase() == FLIGHT || phase() == REFORM;
    }

    public float flightAge(float partialTick) {
        long start = entityData.get(FLIGHT_START);
        return start < 0 ? 0 : Math.max(0, level().getGameTime() - start) + partialTick;
    }

    private void setPhase(int phase) {
        if (phase == FLIGHT) entityData.set(FLIGHT_START, level().getGameTime());
        entityData.set(PHASE_START, level().getGameTime());
        entityData.set(PHASE, phase);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        ServerPlayer player = owner;
        if (player == null || !player.isAlive() || player.level() != level || player.isSpectator()) {
            finish();
            return;
        }
        setPos(player.position());
        if (fits(player, player.position())) lastClear = player.position();

        int age = (int) phaseAge(0);
        switch (phase()) {
            case CRACK -> {
                if (age >= CRACK_TICKS) {
                    Abilities abilities = player.getAbilities();
                    oldAbilities = new FlightAbilities(abilities.mayfly, abilities.flying, abilities.getFlyingSpeed());
                    player.stopUsingItem();
                    player.stopRiding();
                    setPhase(FLIGHT);
                    enableFlight(player);
                    burst(level, player, 4);
                    level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 0.86F);
                }
            }
            case FLIGHT -> {
                if (age >= duration) {
                    reform();
                } else {
                    enableFlight(player);
                    strike(level, player, age);
                }
            }
            case REFORM -> {
                if (age >= REFORM_TICKS) finish();
            }
            default -> finish();
        }
    }

    private static void enableFlight(ServerPlayer player) {
        Abilities abilities = player.getAbilities();
        float speed = PrismaticServerConfig.SHATTERED_SELF_FLY_SPEED.get().floatValue();
        if (!abilities.mayfly || !abilities.flying || abilities.getFlyingSpeed() != speed) {
            abilities.mayfly = true;
            abilities.flying = true;
            abilities.setFlyingSpeed(speed);
            player.onUpdateAbilities();
        }
        player.fallDistance = 0;
    }

    private void restoreFlight() {
        ServerPlayer player = owner;
        if (player == null || oldAbilities == null) return;
        Abilities abilities = player.getAbilities();
        if (!player.isSpectator()) {
            abilities.mayfly = oldAbilities.mayFly() || player.isCreative();
            abilities.flying = oldAbilities.flying() && abilities.mayfly;
        }
        abilities.setFlyingSpeed(oldAbilities.speed());
        player.fallDistance = 0;
        player.onUpdateAbilities();
        oldAbilities = null;
    }

    public void reform() {
        if (phase() == REFORM || owner == null || !(level() instanceof ServerLevel level)) return;
        ServerPlayer player = owner;
        Vec3 current = player.position();
        if (!fits(player, current)) {
            Vec3 safe = nearestClear(player, current);
            if (safe == null && lastClear != null && fits(player, lastClear)) safe = lastClear;
            if (safe != null) player.connection.teleport(safe.x, safe.y, safe.z, player.getYRot(), player.getXRot());
        }
        setPos(player.position());
        setPhase(REFORM);
        restoreFlight();
        com.oculifelis.prismaticanomaly.spell.ShatteredSelfEvents.protectLanding(player);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        double radius = PrismaticServerConfig.SHATTERED_SELF_REFORM_RADIUS.get();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                victim -> isEnemy(player, victim) && victim.distanceToSqr(player) <= radius * radius)) {
            target.hurt(ModSpells.SHATTERED_SELF.get().getDamageSource(this, player), damage * 0.45F);
            target.knockback(0.35, player.getX() - target.getX(), player.getZ() - target.getZ());
        }
        burst(level, player, 6);
        level.broadcastEntityEvent(this, REFORM_GLINT);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85F, 0.97F);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == REFORM_GLINT) {
            Vec3 center = level().getEntity(getOwnerId()) instanceof LivingEntity player
                    ? player.position().add(0, 0.8, 0) : position().add(0, 0.8, 0);
            com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.shatteredSelfGlint(center, REFORM_GLINT_TICKS);
        } else {
            super.handleEntityEvent(event);
        }
    }

    public void finish() {
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        restoreFlight();
        if (owner != null) ACTIVE.remove(owner.getUUID(), this);
        super.remove(reason);
    }

    private static boolean fits(ServerPlayer player, Vec3 feet) {
        AABB bounds = player.getDimensions(Pose.STANDING).makeBoundingBox(feet);
        return player.level().getWorldBorder().isWithinBounds(bounds)
                && !player.level().getBlockCollisions(player, bounds).iterator().hasNext();
    }

    @Nullable
    private static Vec3 nearestClear(ServerPlayer player, Vec3 feet) {
        BlockPos center = BlockPos.containing(feet);
        Vec3 best = null;
        double distance = Double.POSITIVE_INFINITY;
        for (BlockPos block : BlockPos.betweenClosed(center.offset(-3, -3, -3), center.offset(3, 3, 3))) {
            Vec3 probe = Vec3.atBottomCenterOf(block);
            double squared = feet.distanceToSqr(probe);
            if (squared < distance && fits(player, probe)) {
                best = probe;
                distance = squared;
            }
        }
        return best;
    }

    private static boolean isEnemy(ServerPlayer player, LivingEntity target) {
        if (target == player || !target.isAlive() || !target.isPickable() || target.isSpectator()
                || target.isAlliedTo(player) || player.isAlliedTo(target)
                || com.oculifelis.prismaticanomaly.spell.CasterRules.spares(player, target)) return false;
        return !(target instanceof OwnableEntity ownable) || !player.getUUID().equals(ownable.getOwnerUUID());
    }

    private void strike(ServerLevel level, ServerPlayer player, int age) {
        Vec3 center = player.position().add(0, player.getBbHeight() * 0.54, 0);
        for (int i = 0; i < SHARDS; i++) {
            Vec3 current = center.add(shardOffset(i, age, player.getYRot(), player.getDeltaMovement(), 1.0F));
            Vec3 previous = lastShardPositions[i];
            lastShardPositions[i] = current;
            if (previous == null || previous.distanceToSqr(current) > 36.0) continue;
            AABB reach = new AABB(previous, current).inflate(0.34);
            int bit = 1 << i;
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, reach, victim -> isEnemy(player, victim))) {
                int seen = hitShards.getOrDefault(target.getUUID(), 0);
                if ((seen & bit) != 0) continue;
                AABB contact = target.getBoundingBox().inflate(0.32);
                if (!contact.contains(current) && !contact.contains(previous) && contact.clip(previous, current).isEmpty()) continue;
                hitShards.put(target.getUUID(), seen | bit);
                int resistance = target.invulnerableTime;
                target.invulnerableTime = 0;
                boolean hit = target.hurt(ModSpells.SHATTERED_SELF.get().getDamageSource(this, player), damage * 0.25F);
                target.invulnerableTime = Math.max(resistance, target.invulnerableTime);
                if (hit) {
                    PrismaticSynergyHandler.applyRefraction(target, 100, 1);
                    level.sendParticles(dust(i), current.x, current.y, current.z, 8, 0.22, 0.26, 0.22, 0.03);
                }
            }
        }
    }

    public static Vec3 shardOffset(int shard, float age, float yaw, Vec3 movement, float size) {
        double angle = shard * Math.PI * 2.0 / SHARDS + age * (0.24 + 0.025 * (shard % 3));
        double radius = (0.76 + 0.17 * (shard % 3)) * size;
        Vec3 heading = Vec3.directionFromRotation(0, yaw);
        Vec3 right = new Vec3(-heading.z, 0, heading.x);
        double side = Math.cos(angle) * radius;
        double backward = (0.25 + 0.15 * (shard % 4) + 0.26 * Math.sin(angle)) * size;
        double rise = (0.43 * Math.sin(angle * 0.83 + shard * 1.4) + (shard % 3 - 1) * 0.15) * size;
        Vec3 lag = movement.scale(-size * (1.0 + 0.32 * shard));
        return right.scale(side).subtract(heading.scale(backward)).add(0, rise, 0).add(lag);
    }

    private static DustParticleOptions dust(int shard) {
        int color = PrismCrushEntity.rainbow(shard);
        return new DustParticleOptions(new Vector3f((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F,
                (color & 255) / 255.0F), 0.9F);
    }

    private static void burst(ServerLevel level, ServerPlayer player, int amount) {
        for (int i = 0; i < SHARDS; i++) {
            double angle = i * Math.PI * 2.0 / SHARDS;
            level.sendParticles(dust(i), player.getX() + Math.cos(angle), player.getY() + 0.85,
                    player.getZ() + Math.sin(angle), amount, 0.42, 0.30, 0.42, 0.02);
        }
        level.sendParticles(ModParticles.RAINBOW_SPARK.get(), player.getX(), player.getY() + 0.8, player.getZ(),
                amount * 3, 0.55, 0.5, 0.55, 0.04);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
