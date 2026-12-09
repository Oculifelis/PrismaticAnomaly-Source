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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/**
 * Comet Dive: the caster is thrown straight up in a column of light, hangs at the top while a reticle tracks where they
 * look, then comes down as a comet onto that spot (sneaking dives at once). The landing blasts everything around it.
 * The caster takes no fall damage and no block is broken.
 */
public class CometDiveEntity extends TertiarySpellEntity {
    private static final EntityDataAccessor<Vector3f> TARGET = SynchedEntityData.defineId(CometDiveEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DIVE = SynchedEntityData.defineId(CometDiveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> IMPACT = SynchedEntityData.defineId(CometDiveEntity.class, EntityDataSerializers.INT);

    public static final String SPELL = "comet_dive";
    public static final int LAUNCH = 14;
    public static final int HOVER_END = 34;
    public static final int MIN_HOVER = 4;
    public static final int MAX_DIVE = 40;
    public static final int AFTER = 24;
    public static final double SPEED = 2.6;

    private final Set<Integer> passed = new HashSet<>();

    public CometDiveEntity(EntityType<? extends CometDiveEntity> type, Level level) {
        super(type, level);
    }

    public static void cast(ServerLevel level, LivingEntity caster, float damage) {
        for (CometDiveEntity old : level.getEntitiesOfClass(CometDiveEntity.class, caster.getBoundingBox().inflate(64),
                c -> c.ownerId() == caster.getId())) {
            old.discard();
        }
        CometDiveEntity e = new CometDiveEntity(ModEntities.COMET_DIVE.get(), level);
        e.setPos(caster.position());
        e.begin(caster, LAUNCH + (HOVER_END - LAUNCH) + MAX_DIVE + AFTER, damage);
        e.entityData.set(TARGET, caster.position().toVector3f());
        level.addFreshEntity(e);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.COMET_DIVE_LAUNCH.get(), SoundSource.PLAYERS, 1.8F, 1.0F);
        level.sendParticles(ModParticles.RAINBOW_SPARK.get(), caster.getX(), caster.getY() + 0.2, caster.getZ(), 40, 1.2, 0.1, 1.2, 0.25);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TARGET, new Vector3f()).define(DIVE, -1).define(IMPACT, -1);
    }

    public Vec3 target() { return new Vec3(entityData.get(TARGET)); }
    public int diveTick() { return entityData.get(DIVE); }
    public int impactTick() { return entityData.get(IMPACT); }

    @Override
    protected void serverTick(ServerLevel level, LivingEntity owner, int age) {
        int impact = impactTick();
        if (impact >= 0) {
            if (age - impact >= AFTER) discard();
            return;
        }
        // Keep the caster safe from the fall for the whole spell and a little after.
        owner.resetFallDistance();
        owner.getPersistentData().putLong(CompassSpells.REEL_FALL, level.getGameTime() + 60);
        setPos(owner.position());

        int dive = diveTick();
        if (dive < 0) {
            if (age < LAUNCH) {
                double height = TertiaryTuning.number(SPELL, "launch_height", 12);
                // Speed that tapers to zero over the launch so the caster coasts into the hover.
                double v = height * 2.0 / LAUNCH * (1 - (age + 0.5) / LAUNCH);
                launch(owner, new Vec3(0, v, 0));
                if (age % 2 == 0) {
                    level.sendParticles(ModParticles.STAR_SPARK.get(), owner.getX(), owner.getY(), owner.getZ(), 3, 0.25, 0.2, 0.25, 0.05);
                }
            } else {
                launch(owner, Vec3.ZERO);
                Vec3 aim = TertiarySpell.aimGround(owner, TertiaryTuning.number(SPELL, "range", 40));
                entityData.set(TARGET, aim.toVector3f());
                if (age == LAUNCH) {
                    level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.COMET_DIVE_CHARGE.get(), SoundSource.PLAYERS, 1.5F, 1.0F);
                }
                boolean early = owner.isShiftKeyDown() && age >= LAUNCH + MIN_HOVER;
                if (early || age >= HOVER_END) {
                    entityData.set(DIVE, age);
                    level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.COMET_DIVE_FALL.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
                }
            }
            return;
        }

        Vec3 to = target().subtract(owner.position());
        double dist = to.length();
        double speed = TertiaryTuning.number(SPELL, "dive_speed", SPEED);
        boolean landed = owner.onGround() && age > dive + 1;
        if (dist <= speed || landed || age - dive >= MAX_DIVE) {
            if (!landed && dist <= speed) owner.teleportTo(target().x, target().y, target().z);
            land(level, owner, age);
            return;
        }
        Vec3 motion = to.normalize().scale(speed);
        // Stop short of a wall instead of sliding along it.
        BlockHitResult wall = level.clip(new ClipContext(owner.position().add(0, 0.5, 0), owner.position().add(0, 0.5, 0).add(motion),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        if (wall.getType() == HitResult.Type.BLOCK) {
            Vec3 stop = wall.getLocation().subtract(motion.normalize().scale(0.6)).subtract(0, 0.5, 0);
            owner.teleportTo(stop.x, stop.y, stop.z);
            land(level, owner, age);
            return;
        }
        launch(owner, motion);
        // Anything the comet passes through on the way down is clipped by it.
        float pass = power * TertiaryTuning.f(SPELL, "pass_share", 0.35);
        for (LivingEntity target : enemies(owner.getBoundingBox().expandTowards(motion).inflate(0.8), owner)) {
            if (passed.add(target.getId()) && strike(target, pass, ModSpells.COMET_DIVE.get(), owner, true)) {
                level.sendParticles(ModParticles.RAINBOW_SPARK.get(), target.getX(), target.getY() + 1, target.getZ(), 8, 0.3, 0.3, 0.3, 0.2);
            }
        }
        level.sendParticles(ModParticles.STAR_SPARK.get(), owner.getX(), owner.getY() + 0.8, owner.getZ(), 4, 0.3, 0.3, 0.3, 0.05);
    }

    private void land(ServerLevel level, LivingEntity owner, int age) {
        entityData.set(IMPACT, age);
        launch(owner, Vec3.ZERO);
        owner.resetFallDistance();
        owner.getPersistentData().putLong(CompassSpells.REEL_FALL, level.getGameTime() + 40);
        Vec3 c = owner.position();
        setPos(c);
        double radius = TertiaryTuning.number(SPELL, "impact_radius", 6);
        for (LivingEntity target : enemies(owner.getBoundingBox().inflate(radius, 3, radius), owner)) {
            Vec3 off = target.position().subtract(c);
            double d = Math.hypot(off.x, off.z);
            if (d > radius) continue;
            float falloff = (float) Mth.clampedLerp(1.0, 0.6, d / radius);
            if (strike(target, power * falloff, ModSpells.COMET_DIVE.get(), owner, true)) {
                PrismaticSynergyHandler.applyRefraction(target, 100, 2);
                if (CompassSpells.canReel(target)) {
                    Vec3 out = d < 0.1 ? new Vec3(0, 0, 0) : new Vec3(off.x / d, 0, off.z / d).scale(1.2 * (1 - d / radius) + 0.35);
                    launch(target, new Vec3(out.x, 0.5, out.z));
                }
            }
        }
        level.sendParticles(ModParticles.RAINBOW_SPARK.get(), c.x, c.y + 0.3, c.z, 90, radius * 0.45, 0.2, radius * 0.45, 0.4);
        level.sendParticles(ModParticles.STAR_SPARK.get(), c.x, c.y + 0.5, c.z, 50, 1.0, 1.5, 1.0, 0.6);
        level.playSound(null, c.x, c.y, c.z, ModSounds.COMET_DIVE_IMPACT.get(), SoundSource.PLAYERS, 3.0F, 0.95F);
    }
}
