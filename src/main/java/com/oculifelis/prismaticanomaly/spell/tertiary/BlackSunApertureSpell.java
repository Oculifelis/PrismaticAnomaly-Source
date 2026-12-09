package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.oculifelis.prismaticanomaly.entity.spell.tertiary.BlackSunApertureEntity;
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

/** Hold to keep the eclipse open and steer its beam with your aim. */
public class BlackSunApertureSpell extends TertiarySpell {
    public BlackSunApertureSpell() {
        super(BlackSunApertureEntity.SPELL, 45, 30, 6, 10, 3);
        this.castTime = 120;
    }

    @Override public CastType getCastType() { return CastType.CONTINUOUS; }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_CONTINUOUS_OVERHEAD; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return info(spellLevel, caster, "damage", 0.32, "48.0");
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (level instanceof ServerLevel server) {
            BlackSunApertureEntity.getOrCreate(server, caster, damage(spellLevel, caster, "damage", 0.32));
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
