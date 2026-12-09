package com.oculifelis.prismaticanomaly.effect;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class SilkCocoonEffect extends MobEffect {
    public SilkCocoonEffect() {
        super(MobEffectCategory.HARMFUL, 0xDECFFF);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, PrismaticAnomalyMod.id("silk_root"), -1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.FLYING_SPEED, PrismaticAnomalyMod.id("silk_flying_root"), -1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
