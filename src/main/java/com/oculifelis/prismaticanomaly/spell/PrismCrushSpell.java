package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.PrismCrushEntity;
import com.oculifelis.prismaticanomaly.registry.ModSchools;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/** Prism Crush: rainbow glass panes crush the target, then their shards rain over the area. */
public class PrismCrushSpell extends AbstractPrismaticSpell {
    private static final double RANGE = 15.0;

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(18)
            .build();

    public PrismCrushSpell() {
        super("prism_crush");
        this.manaCostPerLevel = 8;
        this.baseManaCost = 60;
        // Level 1 deals 20 (base + one level step).
        this.baseSpellPower = 16;
        this.spellPowerPerLevel = 4;
        this.castTime = 12;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.AMETHYST_BLOCK_RESONATE); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_LONG_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        float dmg = getScaledDamage(spellLevel, caster, 1.0F);
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(dmg * 0.6F, 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(RANGE, 1))
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            Vec3 center = SpellTargeting.groundTarget(level, entity, RANGE, PrismCrushEntity.HAIL_RADIUS);
            if (center == null) {
                super.onCast(level, spellLevel, entity, castSource, playerMagicData);
                return;
            }
            PrismCrushEntity crush = new PrismCrushEntity(level, entity, getScaledDamage(spellLevel, entity, 1.0F));
            crush.setPos(center.x, center.y + 0.02, center.z);
            level.addFreshEntity(crush);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
