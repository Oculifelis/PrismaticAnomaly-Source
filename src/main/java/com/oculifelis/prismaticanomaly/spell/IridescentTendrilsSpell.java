package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.IridescentTendrilsEntity;
import com.oculifelis.prismaticanomaly.entity.spell.PrismaticAfterburnEntity;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class IridescentTendrilsSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.EPIC)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(10)
            .build();

    public IridescentTendrilsSpell() {
        super("iridescent_tendrils");
        this.manaCostPerLevel = 4;
        this.baseManaCost = 20;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 85;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.CONTINUOUS; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(ModSounds.TENDRIL_DRAIN.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_CONTINUOUS_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 0.72F), 1)),
                Component.translatable("ui.irons_spellbooks.distance", "14.0")
        );
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        // Keep the beam leaving a Gallery of Angles mirror lit for as long as the cast is held on the glass.
        if (level instanceof ServerLevel sl) {
            com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.holdBeam(sl, entity, entity.getEyePosition(), entity.getLookAngle(), 14.0, 8.0, 0x00F0FF);
        }
        super.onServerCastTick(level, spellLevel, entity, playerMagicData);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        float dmg = getScaledDamage(spellLevel, entity, 0.72F);
        Vec3 eye = entity.getEyePosition();
        Vec3 look = entity.getLookAngle();
        float reach = 14.0F;

        // ALWAYS spawn the 5-bundle writhing 3D iridescent tendrils visually—even when cast in open air!
        if (level instanceof ServerLevel sl) {
            Vec3 mid = eye.add(look.scale(6.5));
            sl.sendParticles(ModParticles.STAR_SPARK.get(), mid.x, mid.y, mid.z, 10, 2.2, 1.4, 2.2, 0.12);
            sl.sendParticles(ModParticles.VOID_WISP.get(), mid.x, mid.y, mid.z, 6, 2.0, 1.2, 2.0, 0.06);
        }


        // Leave a glowing iridescent afterburn scorch where the tendrils lash the ground
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        if (!level.isClientSide && hit.getType() == HitResult.Type.BLOCK && entity.tickCount % 10 == 0) {
            Vec3 loc = SpellTargeting.groundAtImpact(level, entity, hit, 3.6F);
            if (loc != null) {
                PrismaticAfterburnEntity.spawn(level, loc.x, loc.y, loc.z, 3.6F, 110, 0x00F0FF);
            }
        }

        // Cone hit-detection along the aim vector: slash, pull, apply Refraction & heal!
        Vec3 coneCenter = eye.add(look.scale(reach * 0.5));
        AABB box = new AABB(coneCenter, coneCenter).inflate(reach * 0.6);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != entity && e.isAlive() && !e.isAlliedTo(entity) && !CasterRules.spares(entity, e)
                        && e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.62);

        // Through a Gallery of Angles mirror: the lash stops at the glass and whips out of the partner mirror.
        com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.Bend bend = level instanceof ServerLevel sl0
                ? com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.bend(sl0, entity, eye, eye.add(look.scale(reach))) : null;
        float drawn = reach;
        List<LivingEntity> bent = List.of();
        if (bend != null) {
            drawn = (float) Math.max(1.5, bend.entry().distanceTo(eye));
            targets = com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.cone(level, entity, eye, look, drawn, 0.6, 0.62);
            double rest = Math.max(8.0, reach - drawn);
            Vec3 far = com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.rayEnd(level, entity, bend.exitStart(), bend.exitDir(), rest);
            double len2 = far.distanceTo(bend.exitStart());
            bend.exitMirror().showBeam(len2, 0x00F0FF);
            bent = com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity.cone(level, entity, bend.exitStart(), bend.exitDir(), len2, 0.6, 0.62);
        }
        if (!level.isClientSide) {
            IridescentTendrilsEntity.getOrCreate(level, entity, drawn, targets);
        }
        List<LivingEntity> all = new java.util.ArrayList<>(targets);
        for (LivingEntity b : bent) if (!all.contains(b)) all.add(b);
        for (LivingEntity target : all) {
            boolean hurt = DamageSources.applyDamage(target, dmg, getDamageSource(entity));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            PrismaticSynergyHandler.applyRefraction(target, 140, 1);
            // Whip-pull targets slightly inward
            Vec3 from = bend != null && bent.contains(target) && !targets.contains(target) ? bend.exitStart() : eye;
            Vec3 pull = from.subtract(target.position()).normalize().scale(0.16);
            target.setDeltaMovement(target.getDeltaMovement().add(pull));
            target.hurtMarked = true;
            if (hurt) entity.heal(dmg * 0.22F);

            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ModParticles.STAR_SPARK.get(), target.getX(), target.getY() + 1.0, target.getZ(), 6, 0.3, 0.4, 0.3, 0.08);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
