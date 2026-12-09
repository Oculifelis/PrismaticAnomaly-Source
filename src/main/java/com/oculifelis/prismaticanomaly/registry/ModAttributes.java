package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import io.redspace.ironsspellbooks.api.attribute.MagicRangedAttribute;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, PrismaticAnomalyMod.MOD_ID);

    public static final DeferredHolder<Attribute, Attribute> PRISMATIC_SPELL_POWER = ATTRIBUTES.register(
            "prismatic_spell_power",
            () -> new MagicRangedAttribute("attribute.prismatic_anomaly.prismatic_spell_power", 1.0D, -100.0D, 100.0D).setSyncable(true)
    );

    public static final DeferredHolder<Attribute, Attribute> PRISMATIC_MAGIC_RESISTANCE = ATTRIBUTES.register(
            "prismatic_magic_resistance",
            () -> new MagicRangedAttribute("attribute.prismatic_anomaly.prismatic_magic_resistance", 1.0D, -100.0D, 100.0D).setSyncable(true)
    );

    public static void register(IEventBus bus) {
        ATTRIBUTES.register(bus);
    }

    private ModAttributes() {}
}
