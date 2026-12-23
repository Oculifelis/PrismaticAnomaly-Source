package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.ChromaticArcstormEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionArcEntity;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import com.oculifelis.prismaticanomaly.registry.ModSchools;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class ChromaticArcstormSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.EPIC)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(12)
            .build();

    public ChromaticArcstormSpell() {
        super("chromatic_arcstorm");
        this.manaCostPerLevel = 5;
        this.baseManaCost = 24;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 3;
        // Held, not timed: the storm runs while the cast button is held and stops when it is let go or the
        // mana runs out (Iron's spends the mana cost every half second of a continuous cast).
        this.castTime = 20 * 60 * 10;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.CONTINUOUS; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(ModSounds.SOLARIS_PRISM_BEAM.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_CONTINUOUS_CAST; }
    @Override public boolean stopSoundOnCancel() { return true; }

    private static final int UNHELD_TICKS = 100;

    private static boolean isHeldSource(CastSource source) {
        return source == CastSource.SPELLBOOK || source == CastSource.SCROLL || source == CastSource.SWORD;
    }

    /** Where the storm reaches this tick and who it touches. */
    private record Aim(float length, List<LivingEntity> shown, List<LivingEntity> targets, BlockHitResult hit) {}

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 0.78F), 1)),
                Component.translatable("ui.irons_spellbooks.distance", "26.0")
        );
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        // Keep the beam leaving a Gallery of Angles mirror lit for as long as the cast is held on the glass.
        if (level instanceof ServerLevel sl) {
            com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.holdBeam(sl, entity, entity.getEyePosition(), entity.getLookAngle(), 26.0, 10.0, 0x2BE8FF);
            // The storm follows the caster's aim every tick; damage lands on Iron's half-second pulses in onCast.
            Aim aim = aim(sl, entity, false);
            ChromaticArcstormEntity.getOrCreate(sl, entity, aim.length(), aim.shown());
            // A /cast command has no button to let go of, so it gets the old five-second storm.
            if (entity instanceof net.minecraft.server.level.ServerPlayer sp && playerMagicData != null
                    && !isHeldSource(playerMagicData.getCastSource())
                    && playerMagicData.getCastDuration() - playerMagicData.getCastDurationRemaining() >= UNHELD_TICKS) {
                Utils.serverSideCancelCast(sp, false);
                return;
            }
        }
        super.onServerCastTick(level, spellLevel, entity, playerMagicData);
    }

    @Override
    public void onServerCastComplete(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData, boolean cancelled) {
        // Let go of the button or out of mana: the storm goes out at once.
        ChromaticArcstormEntity.releaseFor(level, entity);
        super.onServerCastComplete(level, spellLevel, entity, playerMagicData, cancelled);
    }

    private Aim aim(ServerLevel sl, LivingEntity entity, boolean showExit) {
        Vec3 eye = entity.getEyePosition();
        Vec3 look = entity.getLookAngle();
        float reach = 26.0F;
        BlockHitResult hit = sl.clip(new ClipContext(eye, eye.add(look.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        float actualLen = (float) Math.max(4.0, Math.min(reach, hit.getLocation().distanceTo(eye)));

        // Wide Force-Lightning cone hit-detection.
        Vec3 coneMid = eye.add(look.scale(actualLen * 0.5));
        AABB box = new AABB(coneMid, coneMid).inflate(actualLen * 0.58);
        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != entity && e.isAlive() && !e.isAlliedTo(entity) && !CasterRules.spares(entity, e)
                        && e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.55);

        // Through a Gallery of Angles mirror: the storm stops at the glass and leaves the partner mirror.
        com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.Bend bend =
                com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.bend(sl, entity, eye, eye.add(look.scale(actualLen)));
        List<LivingEntity> shown = targets;
        if (bend != null) {
            float first = (float) Math.max(1.5, bend.entry().distanceTo(eye));
            shown = com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.cone(sl, entity, eye, look, first, 0.58, 0.55);
            targets = new java.util.ArrayList<>(shown);
            double rest = Math.max(10.0, reach - first);
            Vec3 far = com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.rayEnd(sl, entity, bend.exitStart(), bend.exitDir(), rest);
            double len2 = far.distanceTo(bend.exitStart());
            if (showExit) bend.exitMirror().showBeam(len2, 0x2BE8FF);
            for (LivingEntity b : com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.cone(sl, entity, bend.exitStart(), bend.exitDir(), len2, 0.58, 0.55)) {
                if (!targets.contains(b)) targets.add(b);
            }
            actualLen = first;
        }
        // spared targets (tamed pets by default) get no damage and no bolt drawn to them
        shown = shown.stream().filter(ArcstormTargets::mayHit).toList();
        targets = targets.stream().filter(ArcstormTargets::mayHit).toList();
        return new Aim(actualLen, shown, targets, hit);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        // Iron's calls this once per half second while the button is held, after taking that pulse's mana.
        if (level instanceof ServerLevel sl) {
            float dmg = getScaledDamage(spellLevel, entity, 0.78F);
            Vec3 look = entity.getLookAngle();
            Aim aim = aim(sl, entity, true);

            sl.playSound(null, entity.blockPosition(), ModSounds.ARCSTORM_STRIKE.get(), SoundSource.PLAYERS, 0.9F, 0.85F + sl.random.nextFloat() * 0.3F);
            if (aim.hit().getType() == HitResult.Type.BLOCK) {
                Vec3 end = aim.hit().getLocation();
                sl.playSound(null, end.x, end.y, end.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.0F, 0.9F + sl.random.nextFloat() * 0.2F);
            }

            ChromaticArcstormEntity storm = ChromaticArcstormEntity.getOrCreate(sl, entity, aim.length(), aim.shown());
            boolean detonate = storm.tickCount >= 20 && (storm.tickCount / 10) % 3 == 0;
            LivingEntity prevTarget = null;
            List<LivingEntity> killed = new java.util.ArrayList<>();
            for (LivingEntity target : aim.targets()) {
                boolean wasAlive = target.isAlive() && !target.isDeadOrDying();
                DamageSources.applyDamage(target, dmg, getDamageSource(entity));
                // Force-lightning stagger & slight lift
                target.setDeltaMovement(target.getDeltaMovement().scale(0.45).add(look.x * 0.18, 0.08, look.z * 0.18));
                target.hurtMarked = true;

                if (detonate) {
                    PrismaticSynergyHandler.detonateRefraction(sl, entity, target, dmg * 1.1F, 9.0);
                } else {
                    PrismaticSynergyHandler.applyRefraction(target, 120, 1);
                }
                if (wasAlive && target.isDeadOrDying()) killed.add(target);

                // Chain lightning arc between adjacent electrocuted mobs!
                if (prevTarget != null) {
                    sl.addFreshEntity(new RefractionArcEntity(sl,
                            prevTarget.getX(), prevTarget.getY() + prevTarget.getBbHeight() * 0.6, prevTarget.getZ(),
                            target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ()));
                }
                prevTarget = target;
            }
            // Kill burst after the whole pulse, so the fork only looks at mobs that are still standing.
            for (LivingEntity dead : killed) {
                ArcstormKillBurst.play(sl, entity, dead, getDamageSource(entity), killed);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
