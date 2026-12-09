package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.effect.HardlightSkinEffect;
import com.oculifelis.prismaticanomaly.effect.LastHueEffect;
import com.oculifelis.prismaticanomaly.effect.SilkCocoonEffect;
import com.oculifelis.prismaticanomaly.effect.OcularWardEffect;
import com.oculifelis.prismaticanomaly.effect.LightweaveEffect;
import com.oculifelis.prismaticanomaly.effect.PrismaticSurgeEffect;
import com.oculifelis.prismaticanomaly.effect.PrismaticRefractionEffect;
import com.oculifelis.prismaticanomaly.effect.VoidBurnEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, PrismaticAnomalyMod.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> VOID_BURN =
            EFFECTS.register("void_burn", VoidBurnEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> PRISMATIC_SURGE =
            EFFECTS.register("prismatic_surge", PrismaticSurgeEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> LIGHTWEAVE =
            EFFECTS.register("lightweave", LightweaveEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> PRISMATIC_REFRACTION =
            EFFECTS.register("prismatic_refraction", PrismaticRefractionEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> OCULAR_WARD =
            EFFECTS.register("ocular_ward", OcularWardEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> HARDLIGHT_SKIN =
            EFFECTS.register("hardlight_skin", HardlightSkinEffect::new);

    public static final DeferredHolder<MobEffect, MobEffect> LAST_HUE =
            EFFECTS.register("last_hue", LastHueEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> SILK_COCOON =
            EFFECTS.register("silk_cocoon", SilkCocoonEffect::new);

    public static void register(IEventBus bus) {
        EFFECTS.register(bus);
    }

    private ModEffects() {}
}
