package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.registry.ModEffects;
import com.oculifelis.prismaticanomaly.registry.ModSchools;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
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
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

public class LightweaveSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(14)
            .build();

    public LightweaveSpell() {
        super("lightweave");
        this.manaCostPerLevel = 6;
        this.baseManaCost = 35;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.PRISMATIC_BLINK_CHIME.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.stringTruncation(6.0 + spellLevel * 2.0, 1) + "s"),
                Component.translatable("ui.prismatic_anomaly.grants_skin", Component.translatable("enchantment.level.1")),
                Component.translatable("ui.prismatic_anomaly.breaks_free"));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            int ticks = (6 + spellLevel * 2) * 20;
            entity.addEffect(new MobEffectInstance(ModEffects.LIGHTWEAVE, ticks, 0));
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, Math.min(2, 1 + spellLevel / 3)));
            entity.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 1));
            entity.addEffect(new MobEffectInstance(ModEffects.HARDLIGHT_SKIN, ticks, 0));
            // breaks free of whatever holds the caster back
            entity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            entity.removeEffect(MobEffects.DIG_SLOWDOWN);
            entity.removeEffect(MobEffects.LEVITATION);
            entity.removeEffect(MobEffectRegistry.SLOWED);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
