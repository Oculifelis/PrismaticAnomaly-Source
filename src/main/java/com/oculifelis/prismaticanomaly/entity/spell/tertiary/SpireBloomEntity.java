package com.oculifelis.prismaticanomaly.entity.spell.tertiary;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.CompassSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import com.oculifelis.prismaticanomaly.spell.tertiary.TertiarySpell;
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
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Spire Bloom: rings of crystal spires burst out of the ground one after another around the target point, each ring
 * wider and lower than the last, throwing up whatever stands on them. Then every spire shatters, slabs of the ground
 * are torn up into the air, hang, and slam back down together in one great blow.
 */
public class SpireBloomEntity extends TertiarySpellEntity {
    private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(SpireBloomEntity.class, EntityDataSerializers.INT);

    public static final String SPELL = "spire_bloom";
    public static final int RINGS = 5;
    public static final int RING_GAP = 5;
    public static final int SHATTER = 40;
    public static final int PEAK = 56;
    public static final int SLAM = 62;
    public static final int END = 82;
    public static final int SLABS = 24;
    public static final double SLAM_RADIUS = 12;

    private final Set<Integer> hit = new HashSet<>();

    public SpireBloomEntity(EntityType<? extends SpireBloomEntity> type, Level level) {
        super(type, level);
    }

    public static void bloom(ServerLevel level, LivingEntity caster, float damage) {
        Vec3 at = TertiarySpell.aimGround(caster, TertiaryTuning.number(SPELL, "range", 28));
        SpireBloomEntity e = new SpireBloomEntity(ModEntities.SPIRE_BLOOM.get(), level);
        e.setPos(at);
        e.begin(caster, END, damage);
        e.entityData.set(SEED, level.random.nextInt());
        level.addFreshEntity(e);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SEED, 0);
    }

    public int seed() { return entityData.get(SEED); }

    public static double ringRadius(int k) { return 1.5 + 2.6 * k; }
    public static int ringCount(int k) { return 5 + 5 * k; }
    public static double ringHeight(int k) { return 8.0 - k; }

    /** Spire {@code i} of ring {@code k}: x, z offset from the centre, height, lean in radians, from the shared seed. */
    public static double[] spire(int seed, int k, int i) {
        int n = ringCount(k);
        long h = mix(seed * 31L + k * 977L + i * 7919L);
        double jitterA = ((h & 0xFF) / 255.0 - 0.5) * 0.6;
        double jitterR = (((h >> 8) & 0xFF) / 255.0 - 0.5) * 1.1;
        double jitterH = 0.75 + ((h >> 16) & 0xFF) / 255.0 * 0.45;
        double a = (i + 0.5 * (k % 2)) * Math.TAU / n + jitterA * Math.TAU / n;
        double r = k == 0 ? ringRadius(0) * (0.4 + 0.6 * (((h >> 24) & 0xFF) / 255.0)) : ringRadius(k) + jitterR;
        double lean = 0.12 + 0.06 * k;
        return new double[]{-Math.sin(a) * r, Math.cos(a) * r, ringHeight(k) * jitterH, lean, a};
    }

    /** Slab {@code j}: where it is torn from (x, z), where it lands (x, z), its peak height, and its spin. */
    public static double[] slab(int seed, int j) {
        long h = mix(seed * 131L + j * 4099L);
        double a = (j + ((h & 0xFF) / 255.0) * 0.7) * Math.TAU / SLABS;
        double r = 2.5 + (((h >> 8) & 0xFF) / 255.0) * 8.5;
        double land = r * (0.45 + (((h >> 16) & 0xFF) / 255.0) * 0.3);
        double peak = 6 + (((h >> 24) & 0xFF) / 255.0) * 5;
        double spin = ((((h >> 32) & 0xFF) / 255.0) - 0.5) * 6;
        double landA = a + ((((h >> 40) & 0xFF) / 255.0) - 0.5) * 0.4;
        return new double[]{-Math.sin(a) * r, Math.cos(a) * r, -Math.sin(landA) * land, Math.cos(landA) * land, peak, spin};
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
        if (age % RING_GAP == 0 && age / RING_GAP < RINGS) erupt(level, owner, age / RING_GAP);
        if (age == SHATTER) {
            level.playSound(null, getX(), getY(), getZ(), ModSounds.SPIRE_BLOOM_SHATTER.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
            level.sendParticles(ModParticles.RAINBOW_SPARK.get(), getX(), getY() + 3, getZ(), 60, 6, 2.5, 6, 0.2);
        }
        if (age == PEAK - 6) {
            level.playSound(null, getX(), getY(), getZ(), ModSounds.SPIRE_BLOOM_RISE.get(), SoundSource.PLAYERS, 1.6F, 0.6F);
        }
        if (age == SLAM) slam(level, owner);
    }

    private void erupt(ServerLevel level, LivingEntity owner, int k) {
        double r = ringRadius(k);
        double lift = TertiaryTuning.number(SPELL, "lift", 0.9);
        float dmg = power * TertiaryTuning.f(SPELL, "spire_share", 0.6);
        Vec3 c = position();
        for (LivingEntity target : enemies(getBoundingBox().inflate(r + 2, 4, r + 2), owner)) {
            double d = Math.hypot(target.getX() - c.x, target.getZ() - c.z);
            boolean onRing = k == 0 ? d <= r + 1.2 : Math.abs(d - r) <= 1.7;
            if (!onRing || Math.abs(target.getY() - c.y) > 3.5 || !hit.add(target.getId() * 8 + k)) continue;
            if (strike(target, dmg, ModSpells.SPIRE_BLOOM.get(), owner, true)) {
                PrismaticSynergyHandler.applyRefraction(target, 80, 1);
                if (CompassSpells.canReel(target)) {
                    launch(target, target.getDeltaMovement().multiply(0.3, 0, 0.3).add(0, lift, 0));
                }
            }
        }
        int n = ringCount(k);
        for (int i = 0; i < n; i++) {
            double[] s = spire(seed(), k, i);
            level.sendParticles(ModParticles.STAR_SPARK.get(), c.x + s[0], c.y + 0.3, c.z + s[1], 3, 0.25, 0.1, 0.25, 0.18);
        }
        level.playSound(null, c.x, c.y, c.z, ModSounds.SPIRE_BLOOM_RISE.get(), SoundSource.PLAYERS, 1.4F, 0.8F + 0.12F * k);
    }

    private void slam(ServerLevel level, LivingEntity owner) {
        double radius = TertiaryTuning.number(SPELL, "slam_radius", SLAM_RADIUS);
        float dmg = power * TertiaryTuning.f(SPELL, "slam_share", 1.4);
        Vec3 c = position();
        for (LivingEntity target : enemies(getBoundingBox().inflate(radius, 5, radius), owner)) {
            Vec3 to = new Vec3(target.getX() - c.x, 0, target.getZ() - c.z);
            double d = to.length();
            if (d > radius) continue;
            float falloff = (float) Mth.clampedLerp(1.0, 0.55, d / radius);
            if (strike(target, dmg * falloff, ModSpells.SPIRE_BLOOM.get(), owner, true)) {
                PrismaticSynergyHandler.applyRefraction(target, 120, 2);
                Vec3 out = d < 0.1 ? Vec3.ZERO : to.normalize().scale(0.9 * (1 - d / radius) + 0.3);
                if (CompassSpells.canReel(target)) launch(target, new Vec3(out.x, 0.55, out.z));
            }
        }
        level.sendParticles(ModParticles.RAINBOW_SPARK.get(), c.x, c.y + 0.4, c.z, 120, radius * 0.5, 0.3, radius * 0.5, 0.35);
        level.sendParticles(ModParticles.STAR_SPARK.get(), c.x, c.y + 0.4, c.z, 60, radius * 0.4, 0.6, radius * 0.4, 0.5);
        level.playSound(null, c.x, c.y, c.z, ModSounds.SPIRE_BLOOM_SLAM.get(), SoundSource.PLAYERS, 3.0F, 0.9F);
    }
}
