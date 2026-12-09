package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.ChromaticCrucibleEntity;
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

public class ChromaticCrucibleSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(12)
            .build();

    public ChromaticCrucibleSpell() {
        super("chromatic_crucible");
        this.manaCostPerLevel = 6;
        this.baseManaCost = 60;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 3;
        this.castTime = 0;
    }

    @Override
    public DefaultConfig getDefaultConfig() { return defaultConfig; }

    @Override
    public CastType getCastType() { return CastType.INSTANT; }

    @Override
    public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.CHROMATIC_CRUCIBLE_ERUPT.get()); }

    @Override
    public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 1.0F), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(3.0 + spellLevel * 0.4, 1))
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level.isClientSide) return;
        Vec3 pos = SpellTargeting.groundTarget(level, entity, 18.0, 3.0F + spellLevel * 0.4F);
        if (pos == null) {
            super.onCast(level, spellLevel, entity, castSource, playerMagicData);
            return;
        }
        ChromaticCrucibleEntity sigil = new ChromaticCrucibleEntity(level, entity, getScaledDamage(spellLevel, entity, 1.0F), 3.0F + spellLevel * 0.4F, spellLevel / 2);
        sigil.setPos(pos.x, pos.y + 0.05, pos.z);
        level.addFreshEntity(sigil);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
