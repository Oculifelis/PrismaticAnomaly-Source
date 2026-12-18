package com.oculifelis.prismaticanomaly.entity.mob;

import com.oculifelis.prismaticanomaly.entity.spell.BlinkAfterimageEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticMoteProjectile;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class PrismweaverAcolyteEntity extends Monster {
    private int castCooldown = 40;
    private int blinkCooldown = 100;
    /** Bolts left in the current burst, and ticks until the next one. */
    private int burstLeft = 0;
    private int burstTimer = 0;

    public static final int ORB_COOLDOWN = 50;
    public static final int BURST_SIZE = 6, BURST_GAP = 3, BURST_COOLDOWN = 95;

    public PrismweaverAcolyteEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 44.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 28.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;

        double distSqr = distanceToSqr(target);
        if (distSqr > 28.0 * 28.0) return;

        // Keep mid-range distance & blink away if rushed
        if (distSqr < 25.0 && --blinkCooldown <= 0) {
            Vec3 away = position().subtract(target.position()).normalize().scale(7.0);
            BlinkAfterimageEntity after = new BlinkAfterimageEntity(sl, this, 5.0F);
            after.setPos(getX(), getY(), getZ());
            sl.addFreshEntity(after);
            setPos(getX() + away.x, getY() + 0.5, getZ() + away.z);
            sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.4F, 1.25F);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 1.0, getZ(), 18, 0.5, 0.8, 0.5, 0.1);
            blinkCooldown = 110;
        }

        if (burstLeft > 0) {
            if (--burstTimer <= 0) {
                PrismaticMoteProjectile.fire(sl, this, handPoint(), target, PrismaticMoteProjectile.BOLT, 3.0F);
                burstLeft--;
                burstTimer = BURST_GAP;
            }
            return;
        }

        if (--castCooldown <= 0 && hasLineOfSight(target)) {
            if (sl.random.nextBoolean()) {
                // slow energy ball
                PrismaticMoteProjectile.fire(sl, this, handPoint(), target, PrismaticMoteProjectile.ORB, 0.0F);
                castCooldown = ORB_COOLDOWN;
            } else {
                // short rapid burst of bolts
                sl.playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 1.6F);
                burstLeft = BURST_SIZE;
                burstTimer = 8;
                castCooldown = BURST_COOLDOWN;
            }
        }
    }

    /** Chance that an acolyte spawned in the world brings a Lens Cantor along. */
    public static final float CANTOR_ESCORT_CHANCE = 0.12F;

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType spawnType,
            @javax.annotation.Nullable net.minecraft.world.entity.SpawnGroupData data) {
        net.minecraft.world.entity.SpawnGroupData out = super.finalizeSpawn(level, difficulty, spawnType, data);
        if ((spawnType == net.minecraft.world.entity.MobSpawnType.NATURAL || spawnType == net.minecraft.world.entity.MobSpawnType.STRUCTURE)
                && com.oculifelis.prismaticanomaly.registry.ModEntities.LENS_CANTOR.isBound()
                && level.getRandom().nextFloat() < CANTOR_ESCORT_CHANCE) {
            LensCantorEntity cantor = com.oculifelis.prismaticanomaly.registry.ModEntities.LENS_CANTOR.get().create(level.getLevel());
            if (cantor != null) {
                double a = level.getRandom().nextDouble() * Math.PI * 2;
                cantor.moveTo(getX() + Math.cos(a) * 2.5, getY(), getZ() + Math.sin(a) * 2.5, getYRot(), 0);
                if (level.noCollision(cantor)) {
                    cantor.finalizeSpawn(level, difficulty, net.minecraft.world.entity.MobSpawnType.REINFORCEMENT, null);
                    level.addFreshEntityWithPassengers(cantor);
                }
            }
        }
        return out;
    }

    private Vec3 handPoint() {
        Vec3 look = getViewVector(1.0F);
        return new Vec3(getX() + look.x * 0.6, getEyeY() - 0.2, getZ() + look.z * 0.6);
    }
}
