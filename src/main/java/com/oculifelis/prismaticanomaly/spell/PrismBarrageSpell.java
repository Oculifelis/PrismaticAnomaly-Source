package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.entity.spell.RefractionPrismEntity;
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

public class PrismBarrageSpell extends AbstractPrismaticSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(ModSchools.PRISMATIC_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(14)
            .build();

    public PrismBarrageSpell() {
        super("prism_barrage");
        this.manaCostPerLevel = 12;
        this.baseManaCost = 65;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 3;
        this.castTime = 0;
    }

    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(ModSounds.STARLIGHT_DELUGE_CHORD.get()); }
    @Override public AnimationHolder getCastStartAnimation() { return SpellAnimations.ANIMATION_INSTANT_CAST; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getScaledDamage(spellLevel, caster, 0.85F), 1)),
                Component.translatable("ui.irons_spellbooks.duration", "4.5s")
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            float dmg = getScaledDamage(spellLevel, entity, 0.85F);
            int count = 3 + (spellLevel >= 4 ? 1 : 0);
            Vec3 forward = entity.getLookAngle().multiply(1, 0, 1).normalize();
            Vec3 right = new Vec3(-forward.z, 0, forward.x);

            for (int i = 0; i < count; i++) {
                float offset = (i - (count - 1) * 0.5F) * 2.1F;
                Vec3 pos = entity.getEyePosition()
                        .add(forward.scale(2.2))
                        .add(right.scale(offset))
                        .add(0, 1.4 + (i % 2) * 0.65, 0);
                RefractionPrismEntity prism = new RefractionPrismEntity(level, entity, dmg, i / (float) count, i * 5);
                prism.setPos(pos.x, pos.y, pos.z);
                level.addFreshEntity(prism);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
