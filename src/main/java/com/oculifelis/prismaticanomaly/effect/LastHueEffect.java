package com.oculifelis.prismaticanomaly.effect;

import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class LastHueEffect extends MobEffect {
    public LastHueEffect() {
        super(MobEffectCategory.BENEFICIAL, PrismaticPalette.ASTRAL_GOLD);
    }
}
