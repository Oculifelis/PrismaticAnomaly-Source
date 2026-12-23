package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.ChoirSlashEntity;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class LashOfTheChoirSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(6)
            .build();

    public LashOfTheChoirSpell() {
        super("lash_of_the_choir");
        this.manaCostPerLevel = 6;
        this.baseManaCost = 40;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
    }

    @Override
    public DefaultConfig getDefaultConfig() { return defaultConfig; }

    @Override
    public CastType getCastType() { return CastType.INSTANT; }

    @Override
    public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.LASH_WHIP.get()); }

    @Override
    public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 1.0F), 1)),
                Component.translatable("ui.irons_spellbooks.radius", "5.5")
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        float dmg = getScaledDamage(spellLevel, entity, 1.0F);
        double range = 5.5;
        Vec3 look = entity.getLookAngle().normalize();
        ChoirSlashEntity slash = new ChoirSlashEntity(level, (float) range, entity.getYRot());
        slash.setPos(entity.getX(), entity.getY() + 1.1, entity.getZ());
        level.addFreshEntity(slash);
        AABB box = entity.getBoundingBox().inflate(range);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != entity && e.isAlive() && !e.isAlliedTo(entity) && !CasterRules.spares(entity, e))) {
            Vec3 toTarget = target.position().subtract(entity.position());
            if (toTarget.length() <= range && toTarget.normalize().dot(look) > 0.35) {
                DamageSources.applyDamage(target, dmg, getDamageSource(entity));
                if (level instanceof ServerLevel sl) {
                    PrismaticSynergyHandler.detonateRefraction(sl, entity, target, dmg, 8.5);
                }
                Vec3 pull = entity.position().subtract(target.position()).normalize().scale(0.65).add(0, 0.2, 0);
                target.setDeltaMovement(target.getDeltaMovement().add(pull));
                target.hurtMarked = true;
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
