package com.oculifelis.prismaticanomaly.effect;

import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class LightweaveEffect extends MobEffect {
    public LightweaveEffect() {
        super(MobEffectCategory.BENEFICIAL, PrismaticPalette.ELECTRIC_CYAN);
    }
}
