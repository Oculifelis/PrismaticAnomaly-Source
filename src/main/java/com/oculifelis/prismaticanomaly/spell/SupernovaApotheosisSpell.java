package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.SupernovaRiftEntity;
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
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class SupernovaApotheosisSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(90)
            .build();

    public SupernovaApotheosisSpell() {
        super("supernova_apotheosis");
        this.manaCostPerLevel = 50;
        this.baseManaCost = 250;
        this.baseSpellPower = 26;
        this.spellPowerPerLevel = 8;
        this.castTime = 50;
    }

    @Override
    public DefaultConfig getDefaultConfig() { return defaultConfig; }

    @Override
    public CastType getCastType() { return CastType.LONG; }

    @Override
    public Optional<SoundEvent> getCastStartSound() { return Optional.of(ModSounds.SUPERNOVA_CHARGE.get()); }

    @Override
    public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.SUPERNOVA_DETONATE.get()); }

    @Override
    public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_LONG_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 1.4F), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(10.0 + spellLevel * 2.0, 1))
        );
    }

    @Override
    public void onServerPreCast(Level level, int spellLevel, LivingEntity entity, @javax.annotation.Nullable MagicData playerMagicData) {
        entity.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
        super.onServerPreCast(level, spellLevel, entity, playerMagicData);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level.isClientSide) return;
        Vec3 pos = SpellTargeting.groundTarget(level, entity, 32.0, 10.0F + spellLevel * 2.0F);
        if (pos == null) {
            super.onCast(level, spellLevel, entity, castSource, playerMagicData);
            return;
        }
        SupernovaRiftEntity rift = new SupernovaRiftEntity(level, entity, getScaledDamage(spellLevel, entity, 1.4F), 10.0F + spellLevel * 2.0F);
        rift.setPos(pos.x, pos.y + 0.05, pos.z);
        level.addFreshEntity(rift);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

}
