package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.HyperfoldManifestationEntity;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class HyperfoldManifestationSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(45)
            .build();

    public HyperfoldManifestationSpell() {
        super("hyperfold_manifestation");
        this.manaCostPerLevel = 35;
        this.baseManaCost = 160;
        this.baseSpellPower = 18;
        this.spellPowerPerLevel = 5;
        this.castTime = 35;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(ModSounds.SUPERNOVA_CHARGE.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_LONG_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 0.9F), 1)),
                Component.translatable("ui.irons_spellbooks.duration", "10.0s")
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level.isClientSide) return;
        Vec3 pos = SpellTargeting.groundTarget(level, entity, 16.0, 4.0);
        if (pos == null) {
            super.onCast(level, spellLevel, entity, castSource, playerMagicData);
            return;
        }
        HyperfoldManifestationEntity avatar = new HyperfoldManifestationEntity(level, entity, getScaledDamage(spellLevel, entity, 0.9F));
        avatar.setPos(pos.x, pos.y + 3.0, pos.z);
        level.addFreshEntity(avatar);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
