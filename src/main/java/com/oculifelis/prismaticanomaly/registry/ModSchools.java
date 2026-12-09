package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.util.PrismaticPalette;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSchools {
    public static final DeferredRegister<SchoolType> SCHOOLS =
            DeferredRegister.create(SchoolRegistry.SCHOOL_REGISTRY_KEY, PrismaticAnomalyMod.MOD_ID);

    public static final ResourceLocation PRISMATIC_RESOURCE = PrismaticAnomalyMod.id("prismatic");

    public static final DeferredHolder<SchoolType, SchoolType> PRISMATIC = SCHOOLS.register("prismatic", () ->
            new SchoolType(
                    PRISMATIC_RESOURCE,
                    ModTags.Items.PRISMATIC_FOCUS,
                    Component.translatable("school.prismatic_anomaly.prismatic")
                            .withStyle(style -> style.withColor(PrismaticPalette.ELECTRIC_CYAN)),
                    ModAttributes.PRISMATIC_SPELL_POWER,
                    ModAttributes.PRISMATIC_MAGIC_RESISTANCE,
                    ModSounds.STARLIGHT_DELUGE_CHORD,
                    // Fundamentum's shared prismatic damage type (fundamentum:prismatic)
                    ModDamageTypes.PRISMATIC_MAGIC
            ));

    public static void register(IEventBus bus) {
        SCHOOLS.register(bus);
    }

    private ModSchools() {}
}
