package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.PrismaticSuperclusterEntity;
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

public class PrismaticSuperclusterSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.EPIC)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(15)
            .build();

    public PrismaticSuperclusterSpell() {
        super("prismatic_supercluster");
        this.manaCostPerLevel = 12;
        this.baseManaCost = 85;
        this.baseSpellPower = 14;
        this.spellPowerPerLevel = 4;
        this.castTime = 16;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.PRISMATIC_SUPERCLUSTER.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_LONG_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 1.5F), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(4.8 + spellLevel * 0.5, 1))
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            Vec3 center = SpellTargeting.groundTarget(level, entity, 22.0, 4.8F + spellLevel * 0.5F);
            if (center == null) {
                super.onCast(level, spellLevel, entity, castSource, playerMagicData);
                return;
            }
            float radius = 4.8F + spellLevel * 0.5F;
            PrismaticSuperclusterEntity maw = new PrismaticSuperclusterEntity(level, entity, getScaledDamage(spellLevel, entity, 1.0F), radius);
            maw.setPos(center.x, center.y + 0.05, center.z);
            level.addFreshEntity(maw);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
