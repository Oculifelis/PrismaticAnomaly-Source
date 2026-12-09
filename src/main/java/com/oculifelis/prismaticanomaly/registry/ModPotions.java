package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Brewed potions. Hardlight: Awkward Potion + Prismatic Fragment gives Hardlight Skin for 3:00; redstone stretches it
 * to 8:00, glowstone makes it Skin II for 1:30. Splash, lingering and tipped arrows come from the vanilla mixes.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID)
public final class ModPotions {
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, PrismaticAnomalyMod.MOD_ID);

    public static final DeferredHolder<Potion, Potion> HARDLIGHT = POTIONS.register("hardlight",
            () -> new Potion("hardlight", new MobEffectInstance(ModEffects.HARDLIGHT_SKIN, 3600, 0)));
    public static final DeferredHolder<Potion, Potion> LONG_HARDLIGHT = POTIONS.register("long_hardlight",
            () -> new Potion("hardlight", new MobEffectInstance(ModEffects.HARDLIGHT_SKIN, 9600, 0)));
    public static final DeferredHolder<Potion, Potion> STRONG_HARDLIGHT = POTIONS.register("strong_hardlight",
            () -> new Potion("hardlight", new MobEffectInstance(ModEffects.HARDLIGHT_SKIN, 1800, 1)));

    private ModPotions() {}

    public static void register(IEventBus bus) {
        POTIONS.register(bus);
    }

    @SubscribeEvent
    public static void onBrewing(RegisterBrewingRecipesEvent event) {
        PotionBrewing.Builder b = event.getBuilder();
        b.addMix(Potions.AWKWARD, ModItems.PRISMATIC_FRAGMENT.get(), HARDLIGHT);
        b.addMix(HARDLIGHT, net.minecraft.world.item.Items.REDSTONE, LONG_HARDLIGHT);
        b.addMix(HARDLIGHT, net.minecraft.world.item.Items.GLOWSTONE_DUST, STRONG_HARDLIGHT);
    }
}
