package com.oculifelis.prismaticanomaly.entity.spell;

import net.minecraft.world.entity.player.Player;
import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.registry.ModTags;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Gyroscope: three tilted rings spin around a dark core three blocks up. Caught mobs ride the
 * rings and are flung outward when the spin peaks. The ring maths here is shared with the renderer.
 */
public class GravityCarouselEntity extends Entity {
    public static final int DURATION = 70;
    public static final int END_TICK = 82;
    public static final float CORE_HEIGHT = 3.0F;
    public static final int[] RING_COLORS = {0xFFD86B, 0x2BE8FF, 0xFF3CA6};
    private static final float[] RING_SCALE = {0.42F, 0.53F, 0.64F};
    private static final float[] BASE_YAW = {0.0F, 2.094F, 4.189F};
    private static final float[] PRECESS = {0.22F, -0.35F, 0.5F};
    private static final float[] BASE_TILT = {0.35F, 1.2F, 0.8F};
    private static final float[] TUMBLE = {0.9F, -0.7F, 0.5F};

    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(GravityCarouselEntity.class, EntityDataSerializers.FLOAT);

    private float damage = 12.0F;
    private int age = 0;
    @Nullable
    private UUID ownerUuid;
    /** Server only: caught mobs and the slot they ride. */
    private final Map<UUID, Integer> riders = new LinkedHashMap<>();

    public GravityCarouselEntity(EntityType<? extends GravityCarouselEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public GravityCarouselEntity(Level level, LivingEntity owner, float damage, float radius) {
        this(ModEntities.GRAVITY_CAROUSEL.get(), level);
        this.ownerUuid = owner.getUUID();
        this.damage = damage;
        this.entityData.set(RADIUS, radius);
    }

    public float getRadius() {
        return this.entityData.get(RADIUS);
    }

    // --- Shared ring maths (server and renderer) ---

    /** Spin angle in radians; the spin rate climbs from 0.06 to about 0.37 rad per tick over the cast. */
    public static float spinPhase(float t) {
        float c = Math.min(t, DURATION);
        float phase = 0.06F * c + 0.0022F * c * c;
        if (t > DURATION) phase += 0.37F * (t - DURATION);
        return phase;
    }

    public static float ringRadius(int ring, float radius) {
        return radius * RING_SCALE[ring];
    }

    /** Orientation of a ring: its local XZ plane is the ring plane. */
    public static Quaternionf ringOrientation(int ring, float t) {
        float phase = spinPhase(t);
        return new Quaternionf()
                .rotateY(BASE_YAW[ring] + phase * PRECESS[ring])
                .rotateX(BASE_TILT[ring] + phase * TUMBLE[ring]);
    }

    /** Offset from the core of a point on a ring, at angle {@code angle} around the ring. */
    public static Vec3 ringPoint(int ring, float radius, float t, float angle) {
        float r = ringRadius(ring, radius);
        Vector3f v = new Vector3f((float) Math.cos(angle) * r, 0.0F, (float) Math.sin(angle) * r);
        ringOrientation(ring, t).transform(v);
        return new Vec3(v.x, v.y, v.z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 6.5F);
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (!(level() instanceof ServerLevel sl)) return;
        float radius = getRadius();
        Vec3 core = position().add(0, CORE_HEIGHT, 0);
        LivingEntity owner = ownerUuid != null && sl.getEntity(ownerUuid) instanceof LivingEntity le ? le : null;

        if (age > DURATION) {
            if (age >= END_TICK) discard();
            return;
        }

        // Rising hum that speeds up with the spin.
        float prog = age / (float) DURATION;
        int humEvery = Math.max(3, 9 - (int) (prog * 6.0F));
        if (age % humEvery == 0) {
            sl.playSound(null, getX(), core.y, getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.6F, 0.6F + prog * 1.3F);
        }
        if (age % 12 == 6) {
            sl.playSound(null, getX(), core.y, getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9F, 0.7F + prog);
        }

        // Catch new mobs inside the cylinder under and around the rings.
        AABB box = new AABB(getX() - radius, getY() - 2.0, getZ() - radius, getX() + radius, getY() + CORE_HEIGHT + 4.0, getZ() + radius);
        List<LivingEntity> found = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && !e.getType().is(ModTags.Entities.GRAVITY_CAROUSEL_IMMUNE) && (owner == null || !e.isAlliedTo(owner)) && !(e instanceof Player p && p.isCreative())
                        && !CasterRules.spares(sl, ownerUuid, e));
        for (LivingEntity e : found) {
            if (!riders.containsKey(e.getUUID())) riders.put(e.getUUID(), riders.size());
        }

        if (age < DURATION) {
            float lift = Math.min(1.0F, age / 14.0F);
            Iterator<Map.Entry<UUID, Integer>> it = riders.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Integer> entry = it.next();
                if (!(sl.getEntity(entry.getKey()) instanceof LivingEntity target) || !target.isAlive()
                        || target.distanceToSqr(core) > (radius * 2.5) * (radius * 2.5)) {
                    it.remove();
                    continue;
                }
                int slot = entry.getValue();
                int ring = slot % 3;
                float angle = slot * 2.39996F + spinPhase(age) * 1.4F;
                Vec3 goal = core.add(ringPoint(ring, radius, age, angle)).subtract(0, target.getBbHeight() * 0.5, 0);
                goal = new Vec3(goal.x, Math.max(goal.y, getY() + 0.4), goal.z);
                Vec3 diff = goal.subtract(target.position());
                double len = diff.length();
                Vec3 move = len > 1.4 ? diff.scale(1.4 / len) : diff;
                target.setDeltaMovement(target.getDeltaMovement().scale(1.0 - lift).add(move.scale(lift * 0.55)));
                target.fallDistance = 0.0F;
                target.hurtMarked = true;

                int rgb = RING_COLORS[(slot + age / 3) % 3];
                sl.sendParticles(new DustParticleOptions(new Vector3f(((rgb >> 16) & 0xFF) / 255F, ((rgb >> 8) & 0xFF) / 255F, (rgb & 0xFF) / 255F), 1.4F),
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 2, 0.15, 0.15, 0.15, 0);

                if (age % 15 == 0) {
                    if (owner != null) {
                        DamageSources.applyDamage(target, damage * 0.22F, ModSpells.GRAVITY_CAROUSEL.get().getDamageSource(this, owner));
                    } else {
                        target.hurt(ModDamageTypes.burn(level()), damage * 0.22F);
                    }
                }
            }
            if (age % 2 == 0) {
                for (int ring = 0; ring < 3; ring++) {
                    Vec3 p = core.add(ringPoint(ring, radius, age, spinPhase(age) * 2.0F + ring));
                    sl.sendParticles(ModParticles.STAR_SPARK.get(), p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
            }
        } else {
            // Finale: fling every rider outward and snap the rings.
            sl.playSound(null, getX(), core.y, getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.5F, 1.35F);
            sl.playSound(null, getX(), core.y, getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.5F, 0.8F);
            for (Map.Entry<UUID, Integer> entry : riders.entrySet()) {
                if (!(sl.getEntity(entry.getKey()) instanceof LivingEntity target) || !target.isAlive()) continue;
                Vec3 out = target.position().subtract(getX(), target.getY(), getZ());
                if (out.lengthSqr() < 0.01) out = new Vec3(1, 0, 0);
                Vec3 fling = out.normalize().scale(1.4).add(0, 0.45, 0);
                target.setDeltaMovement(fling);
                target.fallDistance = 0.0F;
                target.hurtMarked = true;
                if (owner != null) {
                    DamageSources.applyDamage(target, damage * 0.65F, ModSpells.GRAVITY_CAROUSEL.get().getDamageSource(this, owner));
                } else {
                    target.hurt(ModDamageTypes.burn(level()), damage * 0.65F);
                }
            }
            sl.sendParticles(ModParticles.STAR_SPARK.get(), core.x, core.y, core.z, 60, radius * 0.4, 1.2, radius * 0.4, 0.35);
            for (int ring = 0; ring < 3; ring++) {
                int rgb = RING_COLORS[ring];
                DustParticleOptions dust = new DustParticleOptions(new Vector3f(((rgb >> 16) & 0xFF) / 255F, ((rgb >> 8) & 0xFF) / 255F, (rgb & 0xFF) / 255F), 1.8F);
                for (int k = 0; k < 16; k++) {
                    Vec3 p = core.add(ringPoint(ring, radius, age, k * 0.3927F));
                    sl.sendParticles(dust, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0);
                }
            }
            riders.clear();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        damage = tag.getFloat("Damage");
        if (tag.contains("Radius")) entityData.set(RADIUS, tag.getFloat("Radius"));
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        age = tag.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Damage", damage);
        tag.putFloat("Radius", getRadius());
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putInt("Age", age);
    }
}
