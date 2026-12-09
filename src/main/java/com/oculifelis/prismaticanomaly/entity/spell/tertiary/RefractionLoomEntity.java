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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Refraction Loom: nine pins stake out a fan in front of the caster and string wires of light across it in a woven
 * criss-cross. The wires pull taut, slowing anything caught in them, then snap: everything in the fan is cut, and
 * each wire running through a target cuts again.
 */
public class RefractionLoomEntity extends TertiarySpellEntity {
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(RefractionLoomEntity.class, EntityDataSerializers.FLOAT);

    public static final String SPELL = "refraction_loom";
    public static final int PINS = 9;
    public static final int STRING = 14;
    public static final int SNAP = 34;
    public static final int END = 52;
    public static final double NEAR = 3.0;
    public static final double FAR = 13.0;
    public static final double SPAN = Math.toRadians(150);

    public RefractionLoomEntity(EntityType<? extends RefractionLoomEntity> type, Level level) {
        super(type, level);
    }

    public static void weave(ServerLevel level, LivingEntity caster, float damage) {
        RefractionLoomEntity e = new RefractionLoomEntity(ModEntities.REFRACTION_LOOM.get(), level);
        e.setPos(caster.position());
        e.begin(caster, END, damage);
        e.entityData.set(YAW, caster.getYRot());
        level.addFreshEntity(e);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.REFRACTION_LOOM_WEAVE.get(), SoundSource.PLAYERS, 1.6F, 1.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(YAW, 0F);
    }

    public float yaw() { return entityData.get(YAW); }

    /** Pin {@code i} on the near ({@code far = false}) or far arc, relative to the entity, at its wire height. */
    public Vec3 pin(int i, boolean far) {
        double a = Math.toRadians(yaw()) + (i / (double) (PINS - 1) - 0.5) * SPAN;
        double r = far ? FAR : NEAR;
        double y = far ? 0.5 + 0.55 * ((i * 2) % 3) : 0.9 + 0.35 * (i % 3);
        return new Vec3(-Math.sin(a) * r, y, Math.cos(a) * r);
    }

    /** The far pin each near pin's wire runs to: a fixed shuffle so the wires cross one another. */
    public static int partner(int i) {
        return (i * 5 + 2) % PINS;
    }

    @Override
    protected boolean needsOwner() { return false; }

    @Override
    protected void serverTick(ServerLevel level, LivingEntity owner, int age) {
        Vec3 o = position();
        if (age > STRING && age < SNAP && age % 2 == 0) {
            int slow = TertiaryTuning.i(SPELL, "slow_amplifier", 2);
            for (LivingEntity target : enemies(getBoundingBox().inflate(FAR + 1, 4, FAR + 1), owner)) {
                if (wiresThrough(target, o) > 0) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, slow, false, false));
                }
            }
        }
        if (age == STRING) {
            level.playSound(null, getX(), getY(), getZ(), ModSounds.REFRACTION_LOOM_TAUT.get(), SoundSource.PLAYERS, 1.4F, 1.0F);
        }
        if (age == SNAP) snap(level, owner, o);
    }

    private int wiresThrough(LivingEntity target, Vec3 o) {
        AABB box = target.getBoundingBox().inflate(0.25);
        int n = 0;
        for (int i = 0; i < PINS; i++) {
            Vec3 a = o.add(pin(i, false)), b = o.add(pin(partner(i), true));
            if (box.contains(a) || box.clip(a, b).isPresent()) n++;
        }
        return n;
    }

    private boolean inFan(LivingEntity target, Vec3 o) {
        Vec3 to = new Vec3(target.getX() - o.x, 0, target.getZ() - o.z);
        double d = to.length();
        if (d < 0.5 || d > FAR + target.getBbWidth()) return false;
        Vec3 face = Vec3.directionFromRotation(0, yaw());
        return to.normalize().dot(face) >= Math.cos(SPAN * 0.5 + 0.08) && Math.abs(target.getY() - o.y) < 5;
    }

    private void snap(ServerLevel level, LivingEntity owner, Vec3 o) {
        float perWire = power * TertiaryTuning.f(SPELL, "per_wire_share", 0.35);
        for (LivingEntity target : enemies(getBoundingBox().inflate(FAR + 2, 5, FAR + 2), owner)) {
            int wires = wiresThrough(target, o);
            if (!inFan(target, o) && wires == 0) continue;
            float total = power + perWire * wires;
            if (strike(target, total, ModSpells.REFRACTION_LOOM.get(), owner, true)) {
                PrismaticSynergyHandler.applyRefraction(target, 100, wires >= 2 ? 2 : 1);
                level.sendParticles(ModParticles.RAINBOW_SPARK.get(), target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                        6 + wires * 4, 0.3, 0.4, 0.3, 0.25);
            }
        }
        for (int i = 0; i < PINS; i++) {
            Vec3 a = o.add(pin(i, false)), b = o.add(pin(partner(i), true));
            for (int k = 1; k < 6; k++) {
                Vec3 p = a.lerp(b, k / 6.0);
                level.sendParticles(ModParticles.STAR_SPARK.get(), p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.12);
            }
        }
        level.playSound(null, getX(), getY(), getZ(), ModSounds.REFRACTION_LOOM_SNAP.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
    }
}
