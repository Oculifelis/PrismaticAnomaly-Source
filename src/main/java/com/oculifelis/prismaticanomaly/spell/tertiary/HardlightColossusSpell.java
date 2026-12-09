package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.oculifelis.prismaticanomaly.entity.spell.tertiary.HardlightColossusEntity;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/** Wear two hardlight arms and a back plate: every swing of your hand throws a giant punch. */
public class HardlightColossusSpell extends TertiarySpell {
    public HardlightColossusSpell() {
        super(HardlightColossusEntity.SPELL, 60, 120, 25, 10, 3);
        this.castTime = 0;
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.SELF_CAST_ANIMATION; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> lines = info(spellLevel, caster, "damage", 0.85, null);
        lines.add(Component.translatable("ui.irons_spellbooks.effect_length",
                io.redspace.ironsspellbooks.api.util.Utils.timeFromTicks(tuneInt("duration_ticks", 400), 1)));
        return lines;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (level instanceof ServerLevel server) {
            HardlightColossusEntity.summon(server, caster, damage(spellLevel, caster, "damage", 0.85));
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
