package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.oculifelis.prismaticanomaly.entity.spell.tertiary.SwordMeridianEntity;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Charge to draw the seam from where you first aimed to where you aim now; the swords rise when the charge completes. */
public class SwordMeridianSpell extends TertiarySpell {
    private static final double REACH = 28;

    public SwordMeridianSpell() {
        super(SwordMeridianEntity.SPELL, 30, 90, 20, 14, 4);
        this.castTime = 32;
    }

    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_CHARGED_CAST; }
    @Override public AnimationHolder getCastFinishAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return info(spellLevel, caster, "damage", 0.9, "28.0");
    }

    private static SwordMeridianEntity find(Level level, LivingEntity caster) {
        List<SwordMeridianEntity> found = level.getEntitiesOfClass(SwordMeridianEntity.class,
                new AABB(caster.blockPosition()).inflate(REACH + 24),
                e -> e.ownerId() == caster.getId() && !e.released());
        return found.isEmpty() ? null : found.get(0);
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity caster, MagicData data) {
        if (!(level instanceof ServerLevel server)) return;
        SwordMeridianEntity seam = find(level, caster);
        if (seam == null) seam = SwordMeridianEntity.mark(server, caster, aimGround(caster, REACH));
        seam.aimAt(aimGround(caster, REACH));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData data) {
        if (level instanceof ServerLevel server) {
            SwordMeridianEntity seam = find(level, caster);
            if (seam == null) {
                // Cast without a charge (scrolls on some setups, mobs): the seam runs from the caster's feet to the aim.
                seam = SwordMeridianEntity.mark(server, caster, caster.position().add(caster.getLookAngle().multiply(2, 0, 2)));
            }
            seam.aimAt(aimGround(caster, REACH));
            seam.unleash(damage(spellLevel, caster, "damage", 0.9));
        }
        super.onCast(level, spellLevel, caster, source, data);
    }

    @Override
    public void onServerCastComplete(Level level, int spellLevel, LivingEntity caster, MagicData data, boolean cancelled) {
        if (cancelled) {
            SwordMeridianEntity seam = find(level, caster);
            if (seam != null) seam.discard();
        }
        super.onServerCastComplete(level, spellLevel, caster, data, cancelled);
    }
}
