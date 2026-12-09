package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.oculifelis.prismaticanomaly.entity.spell.tertiary.RefractionLoomEntity;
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

/** Stake a fan of light wires in front of you; they pull taut, then snap through everything inside. */
public class RefractionLoomSpell extends TertiarySpell {
    public RefractionLoomSpell() {
        super(RefractionLoomEntity.SPELL, 28, 95, 20, 14, 4);
        this.castTime = 0;
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return info(spellLevel, caster, "damage", 0.8, "13.0");
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (level instanceof ServerLevel server) {
            RefractionLoomEntity.weave(server, caster, damage(spellLevel, caster, "damage", 0.8));
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
