package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.oculifelis.prismaticanomaly.entity.spell.tertiary.CometDiveEntity;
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

/** Leap into the sky, pick a spot, and come down on it as a comet. No fall damage, no broken blocks. */
public class CometDiveSpell extends TertiarySpell {
    public CometDiveSpell() {
        super(CometDiveEntity.SPELL, 30, 90, 20, 14, 4);
        this.castTime = 0;
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.SELF_CAST_ANIMATION; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return info(spellLevel, caster, "damage", 1.1, "40.0");
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (level instanceof ServerLevel server) {
            CometDiveEntity.cast(server, caster, damage(spellLevel, caster, "damage", 1.1));
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
