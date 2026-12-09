package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.oculifelis.prismaticanomaly.entity.spell.tertiary.FieldOfEyesEntity;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastResult;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Eyes open across the ground and fire up at anything standing on them. Found only as a rare scroll: it never appears on
 * the compass, cannot be learned or crafted, and refuses to cast from a spellbook.
 */
public class FieldOfEyesSpell extends TertiarySpell {
    public FieldOfEyesSpell() {
        super(FieldOfEyesEntity.SPELL, 60, 120, 20, 12, 4);
        this.castTime = 0;
        getDefaultConfig().allowCrafting = false;
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.SELF_CAST_ANIMATION; }

    @Override public boolean requiresLearning() { return false; }
    @Override public boolean allowLooting() { return false; }
    @Override public boolean allowCrafting() { return false; }
    @Override public boolean canBeCraftedBy(Player player) { return false; }

    @Override
    public CastResult canBeCastedBy(int spellLevel, CastSource castSource, MagicData playerMagicData, Player player) {
        if (castSource == CastSource.SPELLBOOK || castSource == CastSource.SWORD) {
            return new CastResult(CastResult.Type.FAILURE, Component.translatable("ui.prismatic_anomaly.scroll_only"));
        }
        return super.canBeCastedBy(spellLevel, castSource, playerMagicData, player);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> lines = info(spellLevel, caster, "beam_damage", 0.45, String.valueOf((int) FieldOfEyesEntity.RADIUS));
        lines.add(Component.translatable("ui.irons_spellbooks.effect_length",
                Utils.timeFromTicks(tuneInt("duration_ticks", 200), 1)));
        return lines;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (level instanceof ServerLevel server) {
            FieldOfEyesEntity.open(server, caster, damage(spellLevel, caster, "beam_damage", 0.45));
        }
        super.onCast(level, spellLevel, caster, source, data);
    }
}
