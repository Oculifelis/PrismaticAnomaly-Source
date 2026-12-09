package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.oculifelis.prismaticanomaly.entity.spell.tertiary.GalleryMirrorEntity;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Set a mirror where you look, facing the way you look. Two mirrors link: your shots go in one and out the other. */
public class GalleryOfAnglesSpell extends TertiarySpell {
    public GalleryOfAnglesSpell() {
        super(GalleryMirrorEntity.SPELL, 2, 35, 5, 1, 0);
        this.castTime = 0;
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> lines = new ArrayList<>();
        lines.add(Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(tune("range", 12), 0)));
        lines.add(Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(tuneInt("duration_ticks", 1200), 1)));
        return lines;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (level instanceof ServerLevel server) GalleryMirrorEntity.cast(server, caster);
        super.onCast(level, spellLevel, caster, source, data);
    }
}
