package com.oculifelis.prismaticanomaly.entity.spell.tertiary;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.CompassSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import com.oculifelis.prismaticanomaly.spell.tertiary.TertiarySpell;
import com.oculifelis.prismaticanomaly.spell.tertiary.TertiaryTuning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Spectral Gyre: a towering rainbow tornado that walks toward where the caster aims, draws enemies into its wall,
 * carries them up around it and hurls them out of the top.
 */
public class SpectralGyreEntity extends TertiarySpellEntity {
    public static final String SPELL = "spectral_gyre";
    public static final float HEIGHT = 15F;
    public static final int GROW = 14;
    public static final int FADE = 16;

    /** Entity id to the tick it was caught. */
    private final Map<Integer, Integer> caught = new HashMap<>();

    public SpectralGyreEntity(EntityType<? extends SpectralGyreEntity> type, Level level) {
        super(type, level);
    }

    public static void spawn(ServerLevel level, LivingEntity caster, float damage) {
        SpectralGyreEntity e = new SpectralGyreEntity(ModEntities.SPECTRAL_GYRE.get(), level);
        Vec3 start = caster.position().add(caster.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
        e.setPos(start.x, caster.getY(), start.z);
        e.begin(caster, TertiaryTuning.i(SPELL, "duration_ticks", 170), damage);
        level.addFreshEntity(e);
        level.playSound(null, start.x, start.y, start.z, ModSounds.SPECTRAL_GYRE_FORM.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
    }

    /** Radius of the funnel at height {@code y} above its foot. */
    public static double radiusAt(double y) {
        return 1.7 + 0.44 * y + 0.017 * y * y;
    }

    @Override
    protected boolean needsOwner() { return false; }

    @Override
    protected void serverTick(ServerLevel level, LivingEntity owner, int age) {
        boolean ending = age >= duration() - FADE;
        // Walk toward the caster's aim, hugging the ground.
        if (owner != null && !ending) {
            Vec3 aim = TertiarySpell.aimGround(owner, TertiaryTuning.number(SPELL, "range", 32));
            Vec3 to = new Vec3(aim.x - getX(), 0, aim.z - getZ());
            double speed = TertiaryTuning.number(SPELL, "walk_speed", 0.32);
            if (to.lengthSqr() > 0.04) {
                Vec3 step = to.length() > speed ? to.normalize().scale(speed) : to;
                double nx = getX() + step.x, nz = getZ() + step.z;
                double ny = groundBelow(level, nx, getY(), nz);
                setPos(nx, ny, nz);
            }
        }
        if (age < GROW / 2) return;

        double pull = TertiaryTuning.number(SPELL, "pull_radius", 8.5);
        int liftTicks = TertiaryTuning.i(SPELL, "carry_ticks", 34);
        AABB box = new AABB(getX() - pull - 6, getY() - 2, getZ() - pull - 6, getX() + pull + 6, getY() + HEIGHT + 2, getZ() + pull + 6);
        float tick = power * TertiaryTuning.f(SPELL, "tick_share", 0.12);
        for (LivingEntity target : enemies(box, owner)) {
            if (!CompassSpells.canReel(target)) {
                if (age % 10 == 0) strike(target, tick, ModSpells.SPECTRAL_GYRE.get(), owner, false);
                continue;
            }
            double rel = target.getY() - getY();
            Vec3 flat = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
            double dist = flat.length();
            double wall = radiusAt(Math.max(0, rel));
            Integer since = caught.get(target.getId());
            if (since == null) {
                if (dist > pull + wall * 0.3 || rel < -2 || rel > HEIGHT) continue;
                caught.put(target.getId(), age);
                since = age;
                strike(target, tick, ModSpells.SPECTRAL_GYRE.get(), owner, true);
            }
            int held = age - since;
            if (held < 0) continue;
            if (held >= liftTicks || rel > HEIGHT - 2 || ending) {
                if (held < 1000) throwOut(level, target, owner, flat);
                continue;
            }
            // Spiral: around the funnel wall, rising faster the longer it is held.
            Vec3 out = dist > 0.01 ? flat.scale(1 / dist) : new Vec3(1, 0, 0);
            Vec3 around = new Vec3(-out.z, 0, out.x);
            double toWall = (wall * 0.8 - dist) * 0.25;
            double up = 0.18 + 0.32 * held / (double) liftTicks;
            launch(target, around.scale(0.85).add(out.scale(toWall)).add(0, up, 0));
            target.resetFallDistance();
            if (age % 10 == 0) strike(target, tick, ModSpells.SPECTRAL_GYRE.get(), owner, false);
        }
        if (age % 6 == 0) {
            level.sendParticles(ModParticles.RAINBOW_SPARK.get(), getX(), getY() + 0.5, getZ(), 6, 2.5, 0.2, 2.5, 0.25);
        }
        if (age % 30 == 0) {
            level.playSound(null, getX(), getY(), getZ(), ModSounds.SPECTRAL_GYRE_HOWL.get(), SoundSource.PLAYERS, 1.8F, 0.9F + random.nextFloat() * 0.2F);
        }
    }

    private void throwOut(ServerLevel level, LivingEntity target, LivingEntity owner, Vec3 flat) {
        caught.put(target.getId(), Integer.MIN_VALUE / 2);
        Vec3 out = flat.lengthSqr() > 0.01 ? flat.normalize() : new Vec3(random.nextGaussian(), 0, random.nextGaussian()).normalize();
        double fling = TertiaryTuning.number(SPELL, "fling_speed", 1.7);
        launch(target, out.scale(fling).add(0, 0.55, 0));
        strike(target, power, ModSpells.SPECTRAL_GYRE.get(), owner, true);
        PrismaticSynergyHandler.applyRefraction(target, 120, 1);
        level.sendParticles(ModParticles.STAR_SPARK.get(), target.getX(), target.getY() + 1, target.getZ(), 14, 0.4, 0.4, 0.4, 0.3);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.SPECTRAL_GYRE_FLING.get(), SoundSource.PLAYERS, 1.3F, 1.0F);
    }

    private static double groundBelow(Level level, double x, double y, double z) {
        var hit = level.clip(new net.minecraft.world.level.ClipContext(new Vec3(x, y + 3, z), new Vec3(x, y - 8, z),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.ANY,
                net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? hit.getLocation().y : y;
    }
}
