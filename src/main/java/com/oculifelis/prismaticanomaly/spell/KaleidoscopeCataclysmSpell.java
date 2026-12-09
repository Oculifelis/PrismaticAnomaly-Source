package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.KaleidoscopeDomainEntity;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class KaleidoscopeCataclysmSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(38)
            .build();

    public KaleidoscopeCataclysmSpell() {
        super("kaleidoscope_cataclysm");
        this.manaCostPerLevel = 35;
        this.baseManaCost = 165;
        this.baseSpellPower = 20;
        this.spellPowerPerLevel = 6;
        this.castTime = 30;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(ModSounds.SUPERNOVA_CHARGE.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_LONG_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 1.25F), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(10.0 + spellLevel * 1.5, 1))
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            Vec3 pos = SpellTargeting.groundTarget(level, entity, 24.0, 10.0F + spellLevel * 1.5F);
            if (pos == null) {
                super.onCast(level, spellLevel, entity, castSource, playerMagicData);
                return;
            }
            KaleidoscopeDomainEntity domain = new KaleidoscopeDomainEntity(level, entity, getScaledDamage(spellLevel, entity, 1.25F), 10.0F + spellLevel * 1.5F);
            domain.setPos(pos.x, pos.y + 0.05, pos.z);
            level.addFreshEntity(domain);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
