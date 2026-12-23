package com.oculifelis.prismaticanomaly.entity.spell.tertiary;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.spell.tertiary.TertiaryTuning;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;

/**
 * Gallery of Angles: a pair of hardlight mirrors. A projectile the caster fires into one leaves the other, heading
 * the way that mirror faces. Beams the mod draws by raycast bend through the pair the same way (see {@link #bend}).
 */
public class GalleryMirrorEntity extends TertiarySpellEntity {
    private static final EntityDataAccessor<Vector3f> FACING = SynchedEntityData.defineId(GalleryMirrorEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> PARTNER = SynchedEntityData.defineId(GalleryMirrorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLASH = SynchedEntityData.defineId(GalleryMirrorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BEAM_TICK = SynchedEntityData.defineId(GalleryMirrorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BEAM_LENGTH = SynchedEntityData.defineId(GalleryMirrorEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> BEAM_COLOR = SynchedEntityData.defineId(GalleryMirrorEntity.class, EntityDataSerializers.INT);
    /** Last tick something went in through this mirror, where on the glass, and its colour (drawn as light pouring in). */
    private static final EntityDataAccessor<Integer> IN_TICK = SynchedEntityData.defineId(GalleryMirrorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> IN_POINT = SynchedEntityData.defineId(GalleryMirrorEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> IN_COLOR = SynchedEntityData.defineId(GalleryMirrorEntity.class, EntityDataSerializers.INT);
    /** Last tick a projectile was thrown out of this mirror (drawn as a burst and a streak along the facing). */
    private static final EntityDataAccessor<Integer> OUT_TICK = SynchedEntityData.defineId(GalleryMirrorEntity.class, EntityDataSerializers.INT);

    public static final String SPELL = "gallery_of_angles";
    public static final int OPEN = 12;
    public static final int FADE = 14;
    public static final int BEAM_TICKS = 16;
    private static final String COOLDOWN = "prismatic_anomaly_mirror_until";
    private static final TagKey<EntityType<?>> NO_PORTAL = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "cant_use_portal"));

    public GalleryMirrorEntity(EntityType<? extends GalleryMirrorEntity> type, Level level) {
        super(type, level);
    }

    public static double radius() {
        return TertiaryTuning.number(SPELL, "mirror_radius", 2.6);
    }

    /** Places a new mirror where the caster looks, facing along the caster's look. A third mirror replaces the oldest. */
    public static void place(ServerLevel level, LivingEntity caster) {
        double reach = TertiaryTuning.number(SPELL, "range", 12);
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 at = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().subtract(look.scale(radius() + 0.3)) : hit.getLocation();
        if (at.distanceTo(eye) < 2.5) at = eye.add(look.scale(2.5));

        List<GalleryMirrorEntity> mine = owned(level, caster);
        mine.sort(Comparator.comparingInt(GalleryMirrorEntity::age).reversed());
        while (mine.size() >= 2) {
            GalleryMirrorEntity old = mine.remove(0);
            old.vanish(level);
        }
        GalleryMirrorEntity e = new GalleryMirrorEntity(ModEntities.GALLERY_MIRROR.get(), level);
        e.setPos(at);
        e.begin(caster, TertiaryTuning.i(SPELL, "duration_ticks", 1200), 0);
        e.entityData.set(FACING, look.toVector3f());
        level.addFreshEntity(e);
        if (!mine.isEmpty()) {
            GalleryMirrorEntity other = mine.get(0);
            e.entityData.set(PARTNER, other.getId());
            other.entityData.set(PARTNER, e.getId());
            level.playSound(null, at.x, at.y, at.z, ModSounds.GALLERY_LINK.get(), SoundSource.PLAYERS, 1.4F, 1.0F);
        }
        level.playSound(null, at.x, at.y, at.z, ModSounds.GALLERY_PLACE.get(), SoundSource.PLAYERS, 1.5F, 0.9F + level.random.nextFloat() * 0.2F);
    }

    private static List<GalleryMirrorEntity> owned(ServerLevel level, LivingEntity caster) {
        return new java.util.ArrayList<>(level.getEntitiesOfClass(GalleryMirrorEntity.class, caster.getBoundingBox().inflate(160),
                m -> m.ownerId() == caster.getId() && !m.isRemoved() && m.age() < m.duration() - FADE));
    }

    private void vanish(ServerLevel level) {
        int age = age();
        if (age < duration() - FADE) setDuration(age + FADE);
        if (partner() instanceof GalleryMirrorEntity other) other.entityData.set(PARTNER, -1);
        entityData.set(PARTNER, -1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FACING, new Vector3f(0, 0, 1)).define(PARTNER, -1).define(FLASH, -100)
                .define(BEAM_TICK, -100).define(BEAM_LENGTH, 0F).define(BEAM_COLOR, 0xFFFFFF)
                .define(IN_TICK, -100).define(IN_POINT, new Vector3f()).define(IN_COLOR, 0xFFFFFF).define(OUT_TICK, -100);
    }

    public Vec3 facing() { return new Vec3(entityData.get(FACING)); }
    public int partnerId() { return entityData.get(PARTNER); }
    public int flashTick() { return entityData.get(FLASH); }
    public int beamTick() { return entityData.get(BEAM_TICK); }
    public float beamLength() { return entityData.get(BEAM_LENGTH); }
    public int beamColor() { return entityData.get(BEAM_COLOR); }
    public int inTick() { return entityData.get(IN_TICK); }
    /** Where the last thing went in, relative to the mirror's centre. */
    public Vec3 inPoint() { return new Vec3(entityData.get(IN_POINT)); }
    public int inColor() { return entityData.get(IN_COLOR); }
    public int outTick() { return entityData.get(OUT_TICK); }

    private void takeIn(Vec3 where, int color) {
        entityData.set(IN_TICK, age());
        entityData.set(IN_POINT, where.subtract(position()).toVector3f());
        entityData.set(IN_COLOR, color);
    }

    public GalleryMirrorEntity partner() {
        int id = partnerId();
        return id >= 0 && level().getEntity(id) instanceof GalleryMirrorEntity m && !m.isRemoved() ? m : null;
    }

    private boolean live() {
        int age = age();
        return age >= OPEN / 2 && age < duration() - FADE;
    }

    @Override
    protected void serverTick(ServerLevel level, LivingEntity owner, int age) {
        GalleryMirrorEntity out = partner();
        if (out == null || !live() || !out.live()) return;
        double r = radius();
        Vec3 n = facing();
        AABB box = getBoundingBox().inflate(r + 3);
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box, p -> p.isAlive() && belongsTo(this, p.getOwner()))) {
            if (p.getType().is(NO_PORTAL)) continue;
            if (p.getPersistentData().getLong(COOLDOWN) > level.getGameTime()) continue;
            Vec3 now = p.position().add(0, p.getBbHeight() * 0.5, 0);
            Vec3 before = new Vec3(p.xo, p.yo + p.getBbHeight() * 0.5, p.zo);
            Vec3 next = now.add(p.getDeltaMovement());
            // Crossing the disc this tick, or about to next tick (fast projectiles skip over thin planes).
            boolean nowCross = crosses(before, now, r);
            if (!nowCross && !crosses(now, next, r)) continue;
            Vec3 entry = nowCross ? meet(before, now) : meet(now, next);
            double speed = Math.max(0.3, p.getDeltaMovement().length());
            Vec3 dir = out.facing();
            Vec3 exit = out.position().add(dir.scale(1.2)).subtract(0, p.getBbHeight() * 0.5, 0);
            p.getPersistentData().putLong(COOLDOWN, level.getGameTime() + TertiaryTuning.i(SPELL, "projectile_cooldown_ticks", 10));
            p.teleportTo(exit.x, exit.y, exit.z);
            Vec3 motion = dir.scale(speed * TertiaryTuning.number(SPELL, "speed_multiplier", 1.15));
            p.setDeltaMovement(motion);
            double h = motion.horizontalDistance();
            p.setYRot((float) (Math.atan2(motion.x, motion.z) * (180F / Math.PI)));
            p.setXRot((float) (Math.atan2(motion.y, h) * (180F / Math.PI)));
            p.yRotO = p.getYRot();
            p.xRotO = p.getXRot();
            p.setOldPosAndRot();
            p.hurtMarked = true;
            p.hasImpulse = true;
            // Tell watching clients at once, so the shot is seen leaving the far mirror rather than turning at this one.
            level.getChunkSource().broadcast(p, new net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket(p));
            level.getChunkSource().broadcast(p, new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
            flash(level);
            takeIn(entry, 0xFFFFFF);
            out.flash(level);
            out.entityData.set(OUT_TICK, out.age());
            level.sendParticles(ModParticles.RAINBOW_SPARK.get(), entry.x, entry.y, entry.z, 12, 0.25, 0.25, 0.25, 0.08);
            level.sendParticles(ModParticles.RAINBOW_SPARK.get(), exit.x, exit.y, exit.z, 16, 0.3, 0.3, 0.3, 0.2);
            level.playSound(null, exit.x, exit.y, exit.z, ModSounds.GALLERY_PASS.get(), SoundSource.PLAYERS, 1.0F, 0.9F + level.random.nextFloat() * 0.3F);
        }
    }

    private void flash(ServerLevel level) {
        entityData.set(FLASH, age());
    }

    /** Does the segment a-b pass through this mirror's disc? */
    public boolean crosses(Vec3 a, Vec3 b, double r) {
        Vec3 n = facing();
        Vec3 c = position();
        double da = a.subtract(c).dot(n), db = b.subtract(c).dot(n);
        if (da * db > 0 || da == db) return false;
        double f = da / (da - db);
        Vec3 hit = a.add(b.subtract(a).scale(f));
        return hit.distanceToSqr(c) <= r * r;
    }

    /** Where a segment meets this mirror's plane; only meaningful when {@link #crosses} is true. */
    public Vec3 meet(Vec3 a, Vec3 b) {
        Vec3 n = facing();
        double da = a.subtract(position()).dot(n), db = b.subtract(position()).dot(n);
        return a.add(b.subtract(a).scale(da / (da - db)));
    }

    /** A beam leaving this mirror: drawn for a moment by the mirror itself. */
    public void showBeam(double length, int color) {
        entityData.set(BEAM_TICK, age());
        entityData.set(BEAM_LENGTH, (float) length);
        entityData.set(BEAM_COLOR, color);
        entityData.set(FLASH, age());
        if (partner() instanceof GalleryMirrorEntity in) in.entityData.set(IN_COLOR, color);
    }

    /** One beam bent through the caster's mirrors: where it went in, which mirror it left by, and the way out. */
    public record Bend(Vec3 entry, GalleryMirrorEntity exitMirror, Vec3 exitStart, Vec3 exitDir) {}

    /**
     * For raycast spells: if the caster's beam from {@code from} to {@code to} passes through one of the caster's linked
     * mirrors, returns the bend (the beam should stop at {@code entry} and continue from {@code exitStart}), else null.
     */
    public static Bend bend(ServerLevel level, LivingEntity caster, Vec3 from, Vec3 to) {
        return bend(level, caster, from, to, true);
    }

    /**
     * For held beams: while the caster keeps a beam on a mirror, keep the partner mirror's outgoing beam lit
     * between the spell's own hits.
     */
    public static void holdBeam(ServerLevel level, LivingEntity caster, Vec3 from, Vec3 look, double reach, double minRest, int color) {
        Bend b = bend(level, caster, from, from.add(look.scale(reach)), false);
        if (b == null) return;
        double rest = Math.max(minRest, reach - b.entry().distanceTo(from));
        Vec3 far = rayEnd(level, caster, b.exitStart(), b.exitDir(), rest);
        GalleryMirrorEntity out = b.exitMirror();
        if (out.partner() instanceof GalleryMirrorEntity in) in.takeIn(b.entry(), color);
        out.entityData.set(BEAM_TICK, out.age());
        out.entityData.set(BEAM_LENGTH, (float) far.distanceTo(b.exitStart()));
        out.entityData.set(BEAM_COLOR, color);
    }

    private static Bend bend(ServerLevel level, LivingEntity caster, Vec3 from, Vec3 to, boolean flash) {
        Bend best = null;
        double bestDist = Double.MAX_VALUE;
        for (GalleryMirrorEntity m : level.getEntitiesOfClass(GalleryMirrorEntity.class, new AABB(from, to).inflate(radius() + 1),
                m -> belongsTo(m, caster))) {
            GalleryMirrorEntity out = m.partner();
            if (out == null || !m.live() || !out.live() || !m.crosses(from, to, radius())) continue;
            Vec3 entry = m.meet(from, to);
            double d = entry.distanceToSqr(from);
            if (d < bestDist) {
                bestDist = d;
                best = new Bend(entry, out, out.position().add(out.facing().scale(0.3)), out.facing());
                if (flash) {
                    m.flash(level);
                    m.takeIn(entry, 0xFFFFFF);
                }
            }
        }
        return best;
    }

    /** The caster's own mirrors also catch what the caster's Chromatic Echo copies fire. */
    public static boolean belongsTo(GalleryMirrorEntity m, Entity e) {
        if (e == null) return false;
        if (m.ownerId() == e.getId()) return true;
        return e instanceof com.oculifelis.prismaticanomaly.spell.echo.EchoFakePlayer fake
                && m.level().getEntity(m.ownerId()) instanceof net.minecraft.world.entity.player.Player p
                && p.getUUID().equals(fake.getOwnerUuid());
    }

    /** Living things inside a cone from {@code start} along {@code dir}, {@code length} long (for sweeping ray spells). */
    public static List<LivingEntity> cone(Level level, LivingEntity caster, Vec3 start, Vec3 dir, double length, double widthFactor, double minDot) {
        Vec3 mid = start.add(dir.scale(length * 0.5));
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(mid, mid).inflate(length * widthFactor),
                e -> e != caster && e.isAlive() && !e.isAlliedTo(caster) && !com.oculifelis.prismaticanomaly.spell.CasterRules.spares(caster, e)
                        && e.getBoundingBox().getCenter().distanceTo(start) <= length + 1.0
                        && e.getBoundingBox().getCenter().subtract(start).normalize().dot(dir) > minDot);
    }

    /** Helper for a beam: the far end of a straight ray from {@code start} along {@code dir}, stopped by blocks. */
    public static Vec3 rayEnd(Level level, Entity source, Vec3 start, Vec3 dir, double length) {
        BlockHitResult hit = level.clip(new ClipContext(start, start.add(dir.scale(length)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source));
        return hit.getLocation();
    }

    /** Spell entry: place a mirror. Exposed for the spell so it need not know about pairing. */
    public static void cast(ServerLevel level, LivingEntity caster) {
        place(level, caster);
    }
}
