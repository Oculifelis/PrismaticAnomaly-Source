package com.oculifelis.prismaticanomaly.entity.spell.tertiary;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionArcEntity;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.CompassSpells;
import com.oculifelis.prismaticanomaly.spell.tertiary.TertiaryTuning;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Sanctum Sigil: a ring on the ground at the caster's feet. Allies inside get Resistance and shrug off new harmful
 * effects; enemies inside are slowed. Each blocked effect, and each few points of damage Resistance soaks off an ally,
 * lights a glyph on the rim. When the sigil ends, or the caster ends it early, every lit glyph fires a bolt.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public class SanctumSigilEntity extends TertiarySpellEntity {
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(SanctumSigilEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIT = SynchedEntityData.defineId(SanctumSigilEntity.class, EntityDataSerializers.INT);

    public static final String SPELL = "sanctum_sigil";
    /** Glyphs on the rim, one per spectrum colour. */
    public static final int GLYPHS = 7;
    /** Client fade-out after the sigil releases. */
    public static final int FADE = 8;
    private static final List<SanctumSigilEntity> LIVE = new CopyOnWriteArrayList<>();

    private int spellLevel = 1;
    private boolean released;
    private float soaked;
    private final Map<Integer, Long> lastBlock = new HashMap<>();

    public SanctumSigilEntity(EntityType<? extends SanctumSigilEntity> type, Level level) {
        super(type, level);
    }

    /** Places a sigil at the caster's feet and returns it. Ends any sigil the caster already has. */
    public static SanctumSigilEntity place(ServerLevel level, LivingEntity caster, int spellLevel, float boltDamage) {
        SanctumSigilEntity old = active(caster);
        if (old != null) old.release(level, false);
        SanctumSigilEntity e = new SanctumSigilEntity(ModEntities.SANCTUM_SIGIL.get(), level);
        e.setPos(caster.getX(), caster.getY(), caster.getZ());
        e.spellLevel = spellLevel;
        e.entityData.set(RADIUS, radiusAt(spellLevel));
        e.begin(caster, durationAt(spellLevel) + FADE, boltDamage);
        level.addFreshEntity(e);
        LIVE.add(e);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.6F);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.STARSHARD_CHIME.get(), SoundSource.PLAYERS, 1.2F, 0.8F);
        return e;
    }

    public static float radiusAt(int spellLevel) {
        return TertiaryTuning.f(SPELL, "radius", 2.5) + TertiaryTuning.f(SPELL, "radius_per_level", 0.25) * spellLevel;
    }

    public static int durationAt(int spellLevel) {
        return TertiaryTuning.i(SPELL, "duration_ticks", 160) + TertiaryTuning.i(SPELL, "duration_per_level_ticks", 20) * spellLevel;
    }

    public static int maxGlyphs() {
        return Math.max(0, Math.min(GLYPHS, TertiaryTuning.i(SPELL, "glyphs", GLYPHS)));
    }

    /** The caster's live sigil, or null. */
    public static SanctumSigilEntity active(LivingEntity caster) {
        for (SanctumSigilEntity e : LIVE) {
            if (!e.isRemoved() && !e.released && e.level() == caster.level() && e.ownerId() == caster.getId()) return e;
        }
        return null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RADIUS, 2.75F).define(LIT, 0);
    }

    public float radius() { return entityData.get(RADIUS); }
    public int lit() { return entityData.get(LIT) & 0xFF; }
    /** Tick the sigil released (0 while it holds); the client fades it out from there. */
    public int releasedAt() { return entityData.get(LIT) >>> 8; }

    private void setLit(int lit, int releasedAt) {
        entityData.set(LIT, (releasedAt << 8) | (lit & 0xFF));
    }

    public boolean inside(LivingEntity e) {
        double dx = e.getX() - getX(), dz = e.getZ() - getZ(), r = radius();
        double h = TertiaryTuning.f(SPELL, "height", 3);
        return dx * dx + dz * dz <= r * r && e.getY() > getY() - h && e.getY() < getY() + h;
    }

    private void light(int glyphs) {
        if (released || glyphs <= 0) return;
        int before = lit();
        int now = Math.min(maxGlyphs(), before + glyphs);
        if (now == before) return;
        setLit(now, 0);
        if (level() instanceof ServerLevel sl) {
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 0.9F + now * 0.1F);
            Vec3 g = glyph(now - 1);
            sl.sendParticles(ParticleTypes.END_ROD, g.x, g.y + 0.2, g.z, 6, 0.1, 0.25, 0.1, 0.02);
        }
    }

    /** World position of rim glyph {@code i}. */
    public Vec3 glyph(int i) {
        double a = i * Math.TAU / GLYPHS;
        double r = radius();
        return new Vec3(getX() - Math.sin(a) * r, getY() + 0.1, getZ() + Math.cos(a) * r);
    }

    /** Next age for the ally and enemy pulse. The first tick may already be age 1, so this does not wait for a multiple of 10. */
    private int nextPulse;

    @Override
    protected void serverTick(ServerLevel level, LivingEntity owner, int age) {
        if (released) return;
        if (age >= duration() - FADE) {
            release(level, true);
            return;
        }
        if (age >= nextPulse) {
            nextPulse = age + 10;
            double r = radius() + 0.5, h = TertiaryTuning.f(SPELL, "height", 3);
            int resistance = spellLevel >= TertiaryTuning.i(SPELL, "resistance_ii_level", 5) ? 1 : 0;
            int slow = TertiaryTuning.i(SPELL, "enemy_slowness_amplifier", 0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(getX() - r, getY() - h, getZ() - r, getX() + r, getY() + h, getZ() + r),
                    l -> l.isAlive() && inside(l))) {
                if (CompassSpells.isWardAlly(owner, e)) {
                    e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 25, resistance, true, true, true), owner);
                } else if (isEnemy(e, owner)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, slow, true, true, true), owner);
                }
            }
        }
    }

    /** Ends the sigil. With {@code fire}, each lit glyph sends a bolt at the nearest enemy inside or near the rim. */
    public void release(ServerLevel level, boolean fire) {
        if (released) return;
        released = true;
        LIVE.remove(this);
        int lit = lit();
        setLit(lit, Math.max(1, age()));
        setDuration(age() + FADE);
        LivingEntity owner = owner();
        if (!fire || lit == 0 || owner == null) return;
        double reach = radius() + TertiaryTuning.f(SPELL, "bolt_reach", 3);
        double h = TertiaryTuning.f(SPELL, "height", 3) + 1;
        List<LivingEntity> targets = new ArrayList<>(enemies(new AABB(getX() - reach, getY() - h, getZ() - reach,
                getX() + reach, getY() + h, getZ() + reach), owner));
        targets.removeIf(t -> t.distanceToSqr(getX(), t.getY(), getZ()) > reach * reach);
        if (targets.isEmpty()) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
            return;
        }
        for (int i = 0; i < lit; i++) {
            Vec3 from = glyph(i);
            LivingEntity target = targets.stream().filter(LivingEntity::isAlive)
                    .min(Comparator.comparingDouble(t -> t.distanceToSqr(from))).orElse(null);
            if (target == null) break;
            Vec3 to = target.position().add(0, target.getBbHeight() * 0.55, 0);
            level.addFreshEntity(new RefractionArcEntity(level, from.x, from.y + 0.3, from.z, to.x, to.y, to.z).spectrum());
            strike(target, power, ModSpells.SANCTUM_SIGIL.get(), owner, true);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.5F, 1.2F);
    }

    @Override
    public void onRemovedFromLevel() {
        // runs for discards, kills and chunk unloads alike, so the live list never keeps an unloaded sigil
        LIVE.remove(this);
        super.onRemovedFromLevel();
    }

    private static SanctumSigilEntity guarding(LivingEntity e) {
        for (SanctumSigilEntity s : LIVE) {
            if (s.isRemoved() || s.released || s.level() != e.level()) continue;
            LivingEntity owner = s.owner();
            if (owner != null && s.inside(e) && CompassSpells.isWardAlly(owner, e)) return s;
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || LIVE.isEmpty()) return;
        MobEffectInstance effect = event.getEffectInstance();
        if (effect == null || effect.getEffect().value().getCategory() != MobEffectCategory.HARMFUL) return;
        if (event.getResult() == MobEffectEvent.Applicable.Result.DO_NOT_APPLY) return;
        SanctumSigilEntity s = guarding(e);
        if (s == null) return;
        event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        // a cloud or aura that re-applies every tick lights one glyph per second, not twenty
        long now = e.level().getGameTime();
        Long last = s.lastBlock.get(e.getId());
        if (last == null || now - last >= 20) {
            s.lastBlock.put(e.getId(), now);
            s.light(1);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || LIVE.isEmpty()) return;
        float soaked = event.getReduction(DamageContainer.Reduction.MOB_EFFECTS);
        if (soaked <= 0 || !e.hasEffect(MobEffects.DAMAGE_RESISTANCE)) return;
        SanctumSigilEntity s = guarding(e);
        if (s == null) return;
        float per = Math.max(0.5F, TertiaryTuning.f(SPELL, "soak_per_glyph", 4));
        s.soaked += soaked;
        int glyphs = (int) (s.soaked / per);
        if (glyphs > 0) {
            s.soaked -= glyphs * per;
            s.light(glyphs);
        }
    }
}
