package com.oculifelis.prismaticanomaly.effect;

import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class PrismaticRefractionEffect extends MobEffect {
    public PrismaticRefractionEffect() {
        super(MobEffectCategory.HARMFUL, PrismaticPalette.ELECTRIC_CYAN);
    }
}
