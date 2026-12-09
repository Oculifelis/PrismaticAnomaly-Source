package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PrismaticAnomalyMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PRISMATIC_TAB = TABS.register("prismatic_anomaly", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.prismatic_anomaly"))
                    .icon(() -> new ItemStack(ModItems.THE_PRISMATIC_GRIMOIRE.get()))
                    .displayItems((params, output) ->
                            ModItems.ITEMS.getEntries().stream().filter(item -> item != ModItems.PRISMATIC_BOSS_BAG).forEach(item -> output.accept(item.get())))
                    .build());

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }

    private ModCreativeTabs() {}
}
