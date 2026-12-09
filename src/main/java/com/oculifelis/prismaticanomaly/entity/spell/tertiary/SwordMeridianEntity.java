package com.oculifelis.prismaticanomaly.entity.spell.tertiary;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import com.oculifelis.prismaticanomaly.spell.tertiary.TertiaryTuning;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Sword Meridian: a seam runs from the first marked point to wherever the caster aims while charging. On release a
 * file of hardlight swords rises along it from the first point to the second, each blade striking what stands over it.
 */
public class SwordMeridianEntity extends TertiarySpellEntity {
    private static final EntityDataAccessor<Vector3f> POINT_A = SynchedEntityData.defineId(SwordMeridianEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> POINT_B = SynchedEntityData.defineId(SwordMeridianEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> RELEASE = SynchedEntityData.defineId(SwordMeridianEntity.class, EntityDataSerializers.INT);

    public static final String SPELL = "sword_meridian";
    /** Ticks a blade takes to burst out of the ground. */
    public static final int RISE = 4;
    /** Ticks blades stand before they shatter. */
    public static final int HOLD = 22;
    public static final int SHATTER = 10;

    private final Map<Integer, Integer> hits = new HashMap<>();
    private float bladeDamage;

    public SwordMeridianEntity(EntityType<? extends SwordMeridianEntity> type, Level level) {
        super(type, level);
    }

    public static SwordMeridianEntity mark(ServerLevel level, LivingEntity caster, Vec3 a) {
        SwordMeridianEntity e = new SwordMeridianEntity(ModEntities.SWORD_MERIDIAN.get(), level);
        e.setPos(a);
        e.begin(caster, 20 * 30, 0);
        e.entityData.set(POINT_A, a.toVector3f());
        e.entityData.set(POINT_B, a.toVector3f());
        level.addFreshEntity(e);
        level.playSound(null, a.x, a.y, a.z, ModSounds.SWORD_MERIDIAN_MARK.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POINT_A, new Vector3f()).define(POINT_B, new Vector3f()).define(RELEASE, -1);
    }

    public Vec3 a() { return new Vec3(entityData.get(POINT_A)); }
    public Vec3 b() { return new Vec3(entityData.get(POINT_B)); }
    public int release() { return entityData.get(RELEASE); }
    public boolean released() { return release() >= 0; }

    /** Seam length is capped so the blade file stays readable and bounded. */
    public void aimAt(Vec3 target) {
        if (released()) return;
        Vec3 a = a();
        double max = TertiaryTuning.number(SPELL, "max_length", 22);
        Vec3 d = target.subtract(a);
        if (d.length() > max) target = a.add(d.normalize().scale(max));
        entityData.set(POINT_B, target.toVector3f());
    }

    public static int bladeCount(Vec3 a, Vec3 b, double spacing) {
        return Mth.clamp((int) Math.floor(a.distanceTo(b) / spacing) + 1, 3, 40);
    }

    public int bladeCount() {
        return bladeCount(a(), b(), spacing());
    }

    public double spacing() {
        return TertiaryTuning.number(SPELL, "blade_spacing", 1.15);
    }

    public float interval() {
        return (float) TertiaryTuning.number(SPELL, "blade_interval_ticks", 1.4);
    }

    /** Blade {@code i}'s base point along the seam (short seams still get three blades fanned around the mark). */
    public Vec3 bladePos(int i, int count) {
        Vec3 a = a(), b = b();
        if (a.distanceToSqr(b) < 0.25) {
            double ang = i * Math.TAU / count;
            return a.add(Math.cos(ang) * 1.1, 0, Math.sin(ang) * 1.1);
        }
        return a.lerp(b, count == 1 ? 0 : i / (double) (count - 1));
    }

    public void unleash(float damage) {
        if (released()) return;
        bladeDamage = damage;
        entityData.set(RELEASE, age());
        setDuration(age() + Mth.ceil(bladeCount() * interval()) + RISE + HOLD + SHATTER + 4);
        Vec3 a = a();
        level().playSound(null, a.x, a.y, a.z, ModSounds.SWORD_MERIDIAN_RELEASE.get(), SoundSource.PLAYERS, 1.6F, 1.0F);
    }

    @Override
    protected void serverTick(ServerLevel level, LivingEntity owner, int age) {
        if (!released()) {
            if (age > 20 * 20) discard();
            return;
        }
        int since = age - release();
        int count = bladeCount();
        float step = interval();
        double reach = TertiaryTuning.number(SPELL, "blade_radius", 1.35);
        double height = TertiaryTuning.number(SPELL, "blade_height", 4.6);
        for (int i = 0; i < count; i++) {
            int strikeAt = Mth.floor(i * step) + 2;
            if (since != strikeAt) continue;
            Vec3 p = bladePos(i, count);
            if (i % 3 == 0) {
                level.playSound(null, p.x, p.y, p.z, ModSounds.SWORD_MERIDIAN_BLADE.get(), SoundSource.PLAYERS, 1.1F,
                        0.85F + 0.5F * i / Math.max(1, count - 1));
            }
            level.sendParticles(ModParticles.RAINBOW_SPARK.get(), p.x, p.y + 0.3, p.z, 16, 0.45, 0.15, 0.45, 0.32);
            AABB box = new AABB(p.x - reach, p.y - 0.6, p.z - reach, p.x + reach, p.y + height, p.z + reach);
            for (LivingEntity target : enemies(box, owner)) {
                // A big body over many blades takes one blade per body length; a small one takes a single blade.
                int allowed = Math.max(1, Mth.ceil(Math.max(target.getBbWidth(), target.getBbHeight() * 0.5) / (spacing() * 1.4)));
                int taken = hits.getOrDefault(target.getId(), 0);
                if (taken >= allowed) continue;
                hits.put(target.getId(), taken + 1);
                if (strike(target, bladeDamage, ModSpells.SWORD_MERIDIAN.get(), owner, true)) {
                    PrismaticSynergyHandler.applyRefraction(target, 100, 1);
                    Vec3 v = target.getDeltaMovement();
                    double lift = TertiaryTuning.number(SPELL, "lift", 0.55);
                    launch(target, new Vec3(v.x * 0.3, Math.max(v.y, lift), v.z * 0.3));
                }
            }
        }
        int shatterAt = Mth.ceil(count * step) + RISE + HOLD;
        if (since == shatterAt) {
            Vec3 mid = a().lerp(b(), 0.5);
            level.playSound(null, mid.x, mid.y, mid.z, ModSounds.SWORD_MERIDIAN_SHATTER.get(), SoundSource.PLAYERS, 1.4F, 1.0F);
        }
    }
}
