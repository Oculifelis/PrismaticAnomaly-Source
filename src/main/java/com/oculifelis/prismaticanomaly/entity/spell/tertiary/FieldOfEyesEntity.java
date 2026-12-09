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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

/**
 * Field of Eyes: dozens of eyes open across the ground around the caster. Each one watches the sky above it, and when
 * an enemy stands on it, it fires a beam straight up through them, then blinks while it recharges.
 */
public class FieldOfEyesEntity extends TertiarySpellEntity {
    private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(FieldOfEyesEntity.class, EntityDataSerializers.INT);

    public static final String SPELL = "field_of_eyes";
    public static final int EYES = 40;
    public static final double RADIUS = 12;
    public static final int OPEN = 24;
    public static final int CLOSE = 20;
    public static final int BEAM = 16;
    /** Entity event ids {@code FIRE_BASE + eye} tell the client which eye just fired. */
    public static final byte FIRE_BASE = 64;

    private final int[] ready = new int[EYES];
    private int lastSound = -100;
    /** Client: tick each eye last fired, for the beam and the blink. */
    public final int[] firedAt = new int[EYES];

    public FieldOfEyesEntity(EntityType<? extends FieldOfEyesEntity> type, Level level) {
        super(type, level);
        Arrays.fill(firedAt, -1000);
    }

    public static void open(ServerLevel level, LivingEntity caster, float damage) {
        FieldOfEyesEntity e = new FieldOfEyesEntity(ModEntities.FIELD_OF_EYES.get(), level);
        e.setPos(caster.getX(), caster.getY(), caster.getZ());
        e.begin(caster, TertiaryTuning.i(SPELL, "duration_ticks", 200), damage);
        e.entityData.set(SEED, level.random.nextInt());
        level.addFreshEntity(e);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.FIELD_OF_EYES_OPEN.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SEED, 0);
    }

    public int seed() { return entityData.get(SEED); }

    /** Eye {@code i}: x, z offset, size, the tick it opens and its turn angle. Spread evenly with a golden-angle spiral. */
    public static double[] eye(int seed, int i) {
        long h = mix(seed * 53L + i * 6151L);
        double f = (i + 0.5) / EYES;
        double r = RADIUS * Math.sqrt(f) * (0.92 + (h & 0xFF) / 255.0 * 0.16);
        double a = i * 2.39996323 + (seed & 0xFFFF) * 0.001;
        double size = 0.55 + ((h >> 8) & 0xFF) / 255.0 * 0.45;
        double open = 2 + f * (OPEN - 6) + ((h >> 16) & 0x7) * 0.5;
        double turn = ((h >> 24) & 0xFF) / 255.0 * Math.PI;
        return new double[]{-Math.sin(a) * r, Math.cos(a) * r, size, open, turn};
    }

    private static long mix(long x) {
        x ^= x >>> 33;
        x *= 0xff51afd7ed558ccdL;
        x ^= x >>> 33;
        x *= 0xc4ceb9fe1a85ec53L;
        x ^= x >>> 33;
        return x;
    }

    @Override
    protected boolean needsOwner() { return false; }

    @Override
    protected void serverTick(ServerLevel level, LivingEntity owner, int age) {
        if (age < 4 || age > duration() - CLOSE) return;
        int cooldown = TertiaryTuning.i(SPELL, "eye_cooldown_ticks", 12);
        double reach = TertiaryTuning.number(SPELL, "eye_reach", 1.4);
        float dmg = power;
        Vec3 c = position();
        var nearby = enemies(getBoundingBox().inflate(RADIUS + 2, 6, RADIUS + 2), owner);
        if (nearby.isEmpty()) return;
        boolean fired = false;
        for (int i = 0; i < EYES; i++) {
            double[] s = eye(seed(), i);
            if (age < s[3] || age < ready[i]) continue;
            double ex = c.x + s[0], ez = c.z + s[1];
            LivingEntity victim = null;
            for (LivingEntity target : nearby) {
                double dx = target.getX() - ex, dz = target.getZ() - ez;
                double dy = target.getY() - c.y;
                if (dx * dx + dz * dz <= reach * reach && dy > -2.5 && dy < 5) {
                    victim = target;
                    break;
                }
            }
            if (victim == null) continue;
            ready[i] = age + cooldown;
            level.broadcastEntityEvent(this, (byte) (FIRE_BASE + i));
            if (strike(victim, dmg, ModSpells.FIELD_OF_EYES.get(), owner, true)) {
                PrismaticSynergyHandler.applyRefraction(victim, 60, 1);
                level.sendParticles(ModParticles.PRISMATIC_EYE.get(), victim.getX(), victim.getY() + victim.getBbHeight() * 0.5, victim.getZ(),
                        3, 0.25, 0.4, 0.25, 0.05);
            }
            fired = true;
        }
        if (fired && age - lastSound >= 3) {
            lastSound = age;
            level.playSound(null, c.x, c.y, c.z, ModSounds.FIELD_OF_EYES_BEAM.get(), SoundSource.PLAYERS, 1.2F, 0.9F + random.nextFloat() * 0.3F);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        int eye = id - FIRE_BASE;
        if (eye >= 0 && eye < EYES) {
            firedAt[eye] = age();
            return;
        }
        super.handleEntityEvent(id);
    }
}
