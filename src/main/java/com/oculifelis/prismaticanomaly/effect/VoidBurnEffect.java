package com.oculifelis.prismaticanomaly.effect;

import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class VoidBurnEffect extends MobEffect {
    public VoidBurnEffect() {
        super(MobEffectCategory.HARMFUL, PrismaticPalette.ACID_GREEN);
        this.addAttributeModifier(
                Attributes.ARMOR_TOUGHNESS,
                PrismaticAnomalyMod.id("void_burn_toughness"),
                -2.0D,
                AttributeModifier.Operation.ADD_VALUE
        );
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        entity.hurt(ModDamageTypes.voidBurn(entity.level()), 1.5F + amplifier * 0.75F);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }
}
