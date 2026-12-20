package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, PrismaticAnomalyMod.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STAR_SPARK =
            PARTICLES.register("star_spark", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RAINBOW_SPARK =
            PARTICLES.register("rainbow_spark", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NEON_RUNE =
            PARTICLES.register("neon_rune", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LASH_RUNE =
            PARTICLES.register("lash_rune", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PRISMATIC_EYE =
            PARTICLES.register("prismatic_eye", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VOID_WISP =
            PARTICLES.register("void_wisp", () -> new SimpleParticleType(true));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ARC_KILL_FLASH =
            PARTICLES.register("arc_kill_flash", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ARC_KILL_SPARK =
            PARTICLES.register("arc_kill_spark", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ARC_KILL_FACET =
            PARTICLES.register("arc_kill_facet", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ARC_FORK_HIT =
            PARTICLES.register("arc_fork_hit", () -> new SimpleParticleType(true));

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }

    private ModParticles() {}
}
