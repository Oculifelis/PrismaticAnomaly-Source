package com.oculifelis.prismaticanomaly.registry;

import com.mojang.serialization.MapCodec;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.loot.AddTableLootModifier;
import com.oculifelis.prismaticanomaly.loot.SetScrollSpellFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModLootModifiers {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, PrismaticAnomalyMod.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<AddTableLootModifier>> ADD_TABLE =
            LOOT_MODIFIERS.register("add_table", () -> AddTableLootModifier.CODEC);

    public static final DeferredRegister<LootItemFunctionType<?>> LOOT_FUNCTIONS =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, PrismaticAnomalyMod.MOD_ID);

    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<SetScrollSpellFunction>> SET_SCROLL_SPELL =
            LOOT_FUNCTIONS.register("set_scroll_spell", () -> new LootItemFunctionType<>(SetScrollSpellFunction.CODEC));

    public static void register(IEventBus bus) {
        LOOT_MODIFIERS.register(bus);
        LOOT_FUNCTIONS.register(bus);
    }

    private ModLootModifiers() {}
}
