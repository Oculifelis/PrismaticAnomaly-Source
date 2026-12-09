package com.oculifelis.prismaticanomaly.effect;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.registry.ModAttributes;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public class PrismaticSurgeEffect extends MobEffect {
    public PrismaticSurgeEffect() {
        super(MobEffectCategory.BENEFICIAL, PrismaticPalette.ASTRAL_GOLD);
        this.addAttributeModifier(
                ModAttributes.PRISMATIC_SPELL_POWER,
                PrismaticAnomalyMod.id("prismatic_surge_power"),
                0.20D,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
    }
}
