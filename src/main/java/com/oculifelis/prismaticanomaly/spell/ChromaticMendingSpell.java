package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.ChromaticMendingEntity;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Optional;

public class ChromaticMendingSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(16)
            .build();

    public ChromaticMendingSpell() {
        super("chromatic_mending");
        this.manaCostPerLevel = 10;
        this.baseManaCost = 55;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 3;
        this.castTime = 16;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.STARLIGHT_DELUGE_CHORD.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_LONG_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.healing", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 0.9F), 1)),
                Component.translatable("ui.irons_spellbooks.radius", "5.5"),
                Component.translatable("ui.prismatic_anomaly.grants_regeneration", Component.translatable("enchantment.level.2"), "4")
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            float healAmount = getScaledDamage(spellLevel, entity, 0.9F);
            ChromaticMendingEntity pillar = new ChromaticMendingEntity(level);
            pillar.setPos(entity.getX(), entity.getY(), entity.getZ());
            level.addFreshEntity(pillar);

            AABB box = entity.getBoundingBox().inflate(5.5);
            for (LivingEntity ally : level.getEntitiesOfClass(LivingEntity.class, box, e -> e == entity || e.isAlliedTo(entity))) {
                ally.heal(healAmount);
                // a short heal over time; clearing effects is Sanctum Sigil's job now
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1), entity);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
