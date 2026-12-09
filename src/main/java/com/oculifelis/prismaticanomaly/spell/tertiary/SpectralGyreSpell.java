package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.oculifelis.prismaticanomaly.entity.spell.tertiary.SpectralGyreEntity;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/** Raise a rainbow tornado that walks where you look, lifting enemies and hurling them out of its crown. */
public class SpectralGyreSpell extends TertiarySpell {
    public SpectralGyreSpell() {
        super(SpectralGyreEntity.SPELL, 40, 110, 20, 12, 3);
        this.castTime = 0;
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return info(spellLevel, caster, "damage", 1.0, "32.0");
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (level instanceof ServerLevel server) {
            SpectralGyreEntity.spawn(server, caster, damage(spellLevel, caster, "damage", 1.0));
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
