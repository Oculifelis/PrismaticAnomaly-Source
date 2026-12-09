package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.RefractionAegisEntity;
import com.oculifelis.prismaticanomaly.registry.ModSchools;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

public class RefractionAegisSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(4)
            .setCooldownSeconds(14)
            .build();

    public RefractionAegisSpell() {
        super("refraction_aegis");
        this.manaCostPerLevel = 8;
        this.baseManaCost = 50;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.STARSHARD_CHIME.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", "7.0s"));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            Vec3 forward = entity.getLookAngle().multiply(1, 0, 1).normalize();
            Vec3 pos = entity.position().add(forward.scale(2.8));
            RefractionAegisEntity aegis = new RefractionAegisEntity(level, entity, entity.getYRot());
            aegis.setPos(pos.x, entity.getY(), pos.z);
            aegis.setMaxHealth(40.0F + 10.0F * spellLevel);
            level.addFreshEntity(aegis);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
