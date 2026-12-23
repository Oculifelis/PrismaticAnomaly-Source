package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.BlinkAfterimageEntity;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionArcEntity;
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
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class PrismaticBlinkSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(8)
            .build();

    public PrismaticBlinkSpell() {
        super("prismatic_blink");
        this.manaCostPerLevel = 5;
        this.baseManaCost = 50;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
    }

    @Override
    public DefaultConfig getDefaultConfig() { return defaultConfig; }

    @Override
    public CastType getCastType() { return CastType.INSTANT; }

    @Override
    public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.PRISMATIC_BLINK.get()); }

    @Override
    public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(getDistance(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 0.8F), 1))
        );
    }

    private double getDistance(int spellLevel) {
        return 8.0 + spellLevel * 1.5;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 start = entity.position();
        Vec3 eye = entity.getEyePosition();
        Vec3 end = eye.add(entity.getLookAngle().scale(getDistance(spellLevel)));
        HitResult clip = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        Vec3 dest = landing(level, entity, eye, clip.getLocation().subtract(entity.getLookAngle().scale(0.6)));

        BlinkAfterimageEntity originFx = new BlinkAfterimageEntity(level);
        originFx.setPos(start.x, start.y, start.z);
        level.addFreshEntity(originFx);
        BlinkAfterimageEntity destFx = new BlinkAfterimageEntity(level);
        destFx.setPos(dest.x, dest.y, dest.z);
        level.addFreshEntity(destFx);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ModParticles.PRISMATIC_EYE.get(), start.x, start.y + 1.0, start.z, 12, 0.4, 0.6, 0.4, 0.05);
            float flashDmg = getScaledDamage(spellLevel, entity, 0.8F);
            for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, new AABB(start, start).inflate(3.5), e -> e != entity && e.isAlive() && !e.isAlliedTo(entity) && !CasterRules.spares(entity, e))) {
                DamageSources.applyDamage(target, flashDmg, getDamageSource(entity));
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
            }
            entity.teleportTo(dest.x, dest.y, dest.z);
            entity.resetFallDistance();
            sl.sendParticles(ModParticles.STAR_SPARK.get(), dest.x, dest.y + 1.0, dest.z, 20, 0.4, 0.6, 0.4, 0.12);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /**
     * Where the caster's feet go so its whole body fits. The aimed point is where its eyes should land; when that body
     * would sit in a block (a floor, a low ceiling) the feet try each block and slab top up to the aimed point, then the
     * search steps back toward the caster. Nothing fits at all: the caster stays put.
     */
    public static Vec3 landing(Level level, LivingEntity entity, Vec3 eye, Vec3 aimed) {
        double eyeHeight = entity.getEyeHeight();
        Vec3 back = eye.subtract(aimed);
        double length = back.length();
        Vec3 step = length > 1.0E-4 ? back.scale(0.5 / length) : Vec3.ZERO;
        int steps = (int) Math.ceil(length / 0.5);
        for (int i = 0; i <= steps; i++) {
            Vec3 point = i == steps ? eye : aimed.add(step.scale(i));
            double base = point.y - eyeHeight;
            if (fits(level, entity, point.x, base, point.z)) {
                return new Vec3(point.x, base, point.z);
            }
            // then standing on a block or slab top below the aimed point, lowest first
            for (double y = Math.ceil(base * 2.0) / 2.0; y <= point.y + 1.0E-4; y += 0.5) {
                if (fits(level, entity, point.x, y, point.z)) {
                    return new Vec3(point.x, y, point.z);
                }
            }
        }
        return entity.position();
    }

    private static boolean fits(Level level, LivingEntity entity, double x, double y, double z) {
        return level.noCollision(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(new Vec3(x, y, z)));
    }
}
