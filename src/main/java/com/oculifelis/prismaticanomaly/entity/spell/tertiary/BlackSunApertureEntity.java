package com.oculifelis.prismaticanomaly.entity.spell.tertiary;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import com.oculifelis.prismaticanomaly.spell.tertiary.TertiarySpell;
import com.oculifelis.prismaticanomaly.spell.tertiary.TertiaryTuning;
import io.redspace.ironsspellbooks.api.magic.MagicData;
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

import java.util.List;

/**
 * Black Sun Aperture: an eclipse hangs over the caster and pours a beam onto the ground. The caster steers the spot;
 * the longer it rests in one place the more it focuses, narrowing and burning hotter.
 */
public class BlackSunApertureEntity extends TertiarySpellEntity {
    private static final EntityDataAccessor<Vector3f> SPOT = SynchedEntityData.defineId(BlackSunApertureEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> FOCUS = SynchedEntityData.defineId(BlackSunApertureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> CLOSING = SynchedEntityData.defineId(BlackSunApertureEntity.class, EntityDataSerializers.INT);

    public static final String SPELL = "black_sun_aperture";
    public static final int OPEN = 16;
    public static final int CLOSE = 14;

    public BlackSunApertureEntity(EntityType<? extends BlackSunApertureEntity> type, Level level) {
        super(type, level);
    }

    public static BlackSunApertureEntity getOrCreate(ServerLevel level, LivingEntity caster, float damage) {
        List<BlackSunApertureEntity> found = level.getEntitiesOfClass(BlackSunApertureEntity.class,
                caster.getBoundingBox().inflate(48), e -> e.ownerId() == caster.getId() && e.closing() < 0);
        if (!found.isEmpty()) {
            found.get(0).power = damage;
            return found.get(0);
        }
        BlackSunApertureEntity e = new BlackSunApertureEntity(ModEntities.BLACK_SUN_APERTURE.get(), level);
        Vec3 spot = TertiarySpell.aimGround(caster, 48);
        // The sun hangs low in the sky beyond the target, so a caster aiming at the ground still sees the eclipse
        // above the beam.
        Vec3 flat = caster.getLookAngle().multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        double toSpot = Math.sqrt(spot.subtract(caster.position()).multiply(1, 0, 1).lengthSqr());
        double out = Math.max(TertiaryTuning.number(SPELL, "sun_distance", 26), toSpot + 12);
        double rise = TertiaryTuning.number(SPELL, "sun_elevation", 0.36);
        e.setPos(caster.getEyePosition().add(flat.scale(out)).add(0, out * rise, 0));
        e.begin(caster, 20 * 60, damage);
        e.entityData.set(SPOT, spot.toVector3f());
        level.addFreshEntity(e);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.BLACK_SUN_OPEN.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SPOT, new Vector3f()).define(FOCUS, 0F).define(CLOSING, -1);
    }

    public Vec3 spot() { return new Vec3(entityData.get(SPOT)); }
    public float focus() { return entityData.get(FOCUS); }
    public int closing() { return entityData.get(CLOSING); }

    public static double width(float focus) {
        double wide = TertiaryTuning.number(SPELL, "wide_radius", 2.8);
        double narrow = TertiaryTuning.number(SPELL, "narrow_radius", 0.55);
        return Mth.lerp(focus * focus, wide, narrow);
    }

    private boolean ownerStillCasting(LivingEntity owner) {
        MagicData data = MagicData.getPlayerMagicData(owner);
        return data != null && data.isCasting() && ModSpells.BLACK_SUN_APERTURE.getId().toString().equals(data.getCastingSpellId());
    }

    @Override
    protected boolean needsOwner() { return closing() < 0; }

    @Override
    protected void serverTick(ServerLevel level, LivingEntity owner, int age) {
        if (closing() >= 0) {
            if (age - closing() >= CLOSE) discard();
            return;
        }
        int maxTicks = TertiaryTuning.i(SPELL, "max_ticks", 120);
        if (owner == null || (age > 4 && !ownerStillCasting(owner)) || age > maxTicks) {
            entityData.set(CLOSING, age);
            setDuration(age + CLOSE + 1);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.BLACK_SUN_CLOSE.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
            return;
        }
        // Steer: the spot chases the aim at a capped speed; resting lets it focus.
        Vec3 spot = spot();
        Vec3 aim = TertiarySpell.aimGround(owner, TertiaryTuning.number(SPELL, "range", 48));
        Vec3 toward = aim.subtract(spot);
        double speed = TertiaryTuning.number(SPELL, "steer_speed", 0.75);
        double moved = Math.min(speed, toward.length());
        if (moved > 1.0E-4) spot = spot.add(toward.normalize().scale(moved));
        entityData.set(SPOT, spot.toVector3f());
        float focus = focus();
        if (age < OPEN) {
            focus = 0;
        } else if (moved < 0.12) {
            focus = Math.min(1, focus + 1F / TertiaryTuning.f(SPELL, "focus_ticks", 45));
        } else {
            focus = Math.max(0, focus - (float) moved * TertiaryTuning.f(SPELL, "unfocus_per_block", 0.22F));
        }
        entityData.set(FOCUS, focus);
        if (age < OPEN) return;

        double r = width(focus);
        if (age % 4 == 0) {
            float heat = 1 + TertiaryTuning.f(SPELL, "focus_bonus", 3.0) * focus * focus;
            AABB box = new AABB(spot.x - r, spot.y - 1, spot.z - r, spot.x + r, spot.y + 5, spot.z + r);
            for (LivingEntity target : enemies(box, owner)) {
                double dx = target.getX() - spot.x, dz = target.getZ() - spot.z;
                if (dx * dx + dz * dz > (r + target.getBbWidth() * 0.5) * (r + target.getBbWidth() * 0.5)) continue;
                if (strike(target, power * heat, ModSpells.BLACK_SUN_APERTURE.get(), owner, true)) {
                    if (focus > 0.55F) target.igniteForSeconds(3 + 4 * focus);
                    PrismaticSynergyHandler.applyRefraction(target, 60, 1);
                }
            }
            level.sendParticles(focus > 0.6F ? ModParticles.RAINBOW_SPARK.get() : ModParticles.STAR_SPARK.get(),
                    spot.x, spot.y + 0.2, spot.z, 4 + (int) (8 * focus), r * 0.5, 0.1, r * 0.5, 0.06 + 0.2 * focus);
        }
        if (age % 20 == 0) {
            level.playSound(null, spot.x, spot.y, spot.z, ModSounds.BLACK_SUN_BURN.get(), SoundSource.PLAYERS, 1.2F,
                    0.7F + 0.6F * focus);
        }
    }
}
