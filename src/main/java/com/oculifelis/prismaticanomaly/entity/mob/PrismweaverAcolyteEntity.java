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

    /** The cast the client shows ({@link #CAST_ORB} or {@link #CAST_BURST}) and the game tick it began. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Byte> CAST_KIND =
            net.minecraft.network.syncher.SynchedEntityData.defineId(PrismweaverAcolyteEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Long> CAST_AT =
            net.minecraft.network.syncher.SynchedEntityData.defineId(PrismweaverAcolyteEntity.class, net.minecraft.network.syncher.EntityDataSerializers.LONG);
    public static final int CAST_ORB = 1, CAST_BURST = 2;
    /** The orb leaves the hand this many ticks after the arm starts to draw back; the burst's first bolt likewise. */
    public static final int ORB_RELEASE = 8, BURST_RELEASE = 8;
    /** ticks until the pending orb leaves the hand, or -1 */
    private int orbTimer = -1;

    /**
     * The acolyte's look. All three share the casts; spawns roll the weights in the {@code acolyte_variants} data map
     * (datapack: data_maps/entity_type/acolyte_variants.json). Names are working names.
     */
    public enum Variant {
        SPECTRUM("spectrum"), HOLLOW("hollow"), GEMHEAD("gemhead");

        public final String id;

        Variant(String id) {
            this.id = id;
        }

        public static Variant byId(String id) {
            for (Variant v : values()) if (v.id.equals(id)) return v;
            return null;
        }
    }

    private static final net.minecraft.network.syncher.EntityDataAccessor<Byte> VARIANT =
            net.minecraft.network.syncher.SynchedEntityData.defineId(PrismweaverAcolyteEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE);
    /** Set once a look has been rolled or loaded, so a reload never rerolls it. */
    private boolean variantSet = false;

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
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CAST_KIND, (byte) 0);
        builder.define(CAST_AT, -1000L);
        builder.define(VARIANT, (byte) 0);
    }

    public Variant variant() {
        Variant[] all = Variant.values();
        return all[Math.floorMod(entityData.get(VARIANT), all.length)];
    }

    public void setVariant(Variant v) {
        entityData.set(VARIANT, (byte) v.ordinal());
        variantSet = true;
    }

    /** Rolls a look from the data map weights (the built-in defaults when no pack gives any). */
    public static Variant rollVariant(net.minecraft.util.RandomSource random) {
        com.oculifelis.prismaticanomaly.datamap.AcolyteVariantsData data = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .wrapAsHolder(com.oculifelis.prismaticanomaly.registry.ModEntities.PRISMWEAVER_ACOLYTE.get())
                .getData(com.oculifelis.prismaticanomaly.datamap.PrismaticDataMaps.ACOLYTE_VARIANTS);
        java.util.Map<String, Integer> w = (data != null ? data : com.oculifelis.prismaticanomaly.datamap.AcolyteVariantsData.DEFAULT).weights();
        int total = 0;
        for (Variant v : Variant.values()) total += Math.max(0, w.getOrDefault(v.id, 0));
        if (total <= 0) return Variant.SPECTRUM;
        int r = random.nextInt(total);
        for (Variant v : Variant.values()) {
            r -= Math.max(0, w.getOrDefault(v.id, 0));
            if (r < 0) return v;
        }
        return Variant.SPECTRUM;
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", variant().id);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Variant v = tag.contains("Variant") ? Variant.byId(tag.getString("Variant")) : null;
        // acolytes saved before the looks existed take one from their id, so each keeps the same look from then on
        setVariant(v != null ? v : Variant.values()[Math.floorMod(getUUID().hashCode(), Variant.values().length)]);
    }

    /** Each look shows its own name, from entity.prismatic_anomaly.prismweaver_acolyte.<look id>. */
    @Override
    protected net.minecraft.network.chat.Component getTypeName() {
        return net.minecraft.network.chat.Component.translatable(getType().getDescriptionId() + "." + variant().id);
    }

    /** The cast shown: 0 none, {@link #CAST_ORB} or {@link #CAST_BURST}. */
    public int castKind() {
        return entityData.get(CAST_KIND);
    }

    /** Ticks since the shown cast began, with the partial tick. */
    public float castAge(float partialTick) {
        return level().getGameTime() - entityData.get(CAST_AT) + partialTick;
    }

    private void showCast(int kind) {
        entityData.set(CAST_KIND, (byte) kind);
        entityData.set(CAST_AT, level().getGameTime());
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
        if (target == null || !target.isAlive()) {
            orbTimer = -1;
            return;
        }

        double distSqr = distanceToSqr(target);
        if (distSqr > 28.0 * 28.0) return;

        // Keep mid-range distance & blink away if rushed
        if (distSqr < 25.0 && --blinkCooldown <= 0) {
            Vec3 spot = blinkSpot(position().subtract(target.position()).normalize());
            if (spot == null) {
                blinkCooldown = 20;   // cornered: look again in a second
            } else {
                BlinkAfterimageEntity after = new BlinkAfterimageEntity(sl, this, 5.0F);
                after.setPos(getX(), getY(), getZ());
                sl.addFreshEntity(after);
                setPos(spot.x, spot.y, spot.z);
                sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.4F, 1.25F);
                sl.sendParticles(ModParticles.STAR_SPARK.get(), getX(), getY() + 1.0, getZ(), 18, 0.5, 0.8, 0.5, 0.1);
                blinkCooldown = 110;
            }
        }

        if (orbTimer >= 0) {
            if (orbTimer-- == 0 && hasLineOfSight(target)) {
                PrismaticMoteProjectile.fire(sl, this, handPoint(), target, PrismaticMoteProjectile.ORB, 0.0F);
            }
            return;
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
                // slow energy ball, gathered in the raised hand and thrown on ORB_RELEASE
                orbTimer = ORB_RELEASE;
                showCast(CAST_ORB);
                castCooldown = ORB_COOLDOWN;
            } else {
                // short rapid burst of bolts
                sl.playSound(null, blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.0F, 1.6F);
                burstLeft = BURST_SIZE;
                burstTimer = BURST_RELEASE;
                showCast(CAST_BURST);
                castCooldown = BURST_COOLDOWN;
            }
        }
    }

    /**
     * Where a blink along {@code away} ends: up to seven blocks off, never through a wall and never where the ground is
     * more than four blocks down. Steps of one block are climbed. Null when there is no such spot two blocks off or more.
     */
    @javax.annotation.Nullable
    public Vec3 blinkSpot(Vec3 away) {
        Vec3 best = null;
        double up = 0.0;   // level with the floor, so a ceiling two blocks up is no obstacle
        for (double d = 0.5; d <= 7.0; d += 0.5) {
            net.minecraft.world.phys.AABB box = getBoundingBox().move(away.x * d, up, away.z * d);
            if (!level().noCollision(this, box)) {
                double step = level().noCollision(this, box.move(0, 0.5, 0)) ? 0.5 : 1.0;
                box = box.move(0, step, 0);
                if (!level().noCollision(this, box)) break;
                up += step;
            }
            if (d >= 2.0 && !level().noCollision(this, box.expandTowards(0, -4, 0))) {
                best = position().add(away.x * d, up, away.z * d);
            }
        }
        return best;
    }

    /** Chance that an acolyte spawned in the world brings a Lens Cantor along. */
    public static final float CANTOR_ESCORT_CHANCE = 0.12F;

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty, net.minecraft.world.entity.MobSpawnType spawnType,
            @javax.annotation.Nullable net.minecraft.world.entity.SpawnGroupData data) {
        net.minecraft.world.entity.SpawnGroupData out = super.finalizeSpawn(level, difficulty, spawnType, data);
        if (!variantSet) setVariant(rollVariant(level.getRandom()));
        if ((spawnType == net.minecraft.world.entity.MobSpawnType.NATURAL || spawnType == net.minecraft.world.entity.MobSpawnType.STRUCTURE)
                && com.oculifelis.prismaticanomaly.registry.ModEntities.LENS_CANTOR.isBound()
                && level.getRandom().nextFloat() < CANTOR_ESCORT_CHANCE) {
            LensCantorEntity cantor = com.oculifelis.prismaticanomaly.registry.ModEntities.LENS_CANTOR.get().create(level.getLevel());
            if (cantor != null) {
                double a = level.getRandom().nextDouble() * Math.PI * 2;
                cantor.moveTo(getX() + Math.cos(a) * 2.5, getY(), getZ() + Math.sin(a) * 2.5, getYRot(), 0);
                // only onto solid ground with room for it, never into the air off a ledge
                if (level.noCollision(cantor) && net.minecraft.world.entity.SpawnPlacements.isSpawnPositionOk(
                        cantor.getType(), level, cantor.blockPosition())) {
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
