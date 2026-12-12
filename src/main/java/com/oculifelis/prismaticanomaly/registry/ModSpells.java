package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.Feature;
import com.oculifelis.prismaticanomaly.spell.tertiary.*;
import com.oculifelis.prismaticanomaly.spell.ChromaticCrucibleSpell;
import com.oculifelis.prismaticanomaly.spell.ChromaticArcstormSpell;
import com.oculifelis.prismaticanomaly.spell.ShatteredSelfSpell;
import com.oculifelis.prismaticanomaly.spell.ChromaticMendingSpell;
import com.oculifelis.prismaticanomaly.spell.LightweaveSpell;
import com.oculifelis.prismaticanomaly.spell.RefractionAegisSpell;
import com.oculifelis.prismaticanomaly.spell.SanctumSigilSpell;
import com.oculifelis.prismaticanomaly.spell.SolarisPrismBeamSpell;
import com.oculifelis.prismaticanomaly.spell.GravityCarouselSpell;
import com.oculifelis.prismaticanomaly.spell.HyperfoldManifestationSpell;
import com.oculifelis.prismaticanomaly.spell.IridescentTendrilsSpell;
import com.oculifelis.prismaticanomaly.spell.KaleidoscopeCataclysmSpell;
import com.oculifelis.prismaticanomaly.spell.LashOfTheChoirSpell;
import com.oculifelis.prismaticanomaly.spell.LastHueSpell;
import com.oculifelis.prismaticanomaly.spell.ReelingHookSpell;
import com.oculifelis.prismaticanomaly.spell.SilkMothsSpell;
import com.oculifelis.prismaticanomaly.spell.PrismaticSuperclusterSpell;
import com.oculifelis.prismaticanomaly.spell.OcularWardSpell;
import com.oculifelis.prismaticanomaly.spell.PrismBarrageSpell;
import com.oculifelis.prismaticanomaly.spell.PrismCrushSpell;
import com.oculifelis.prismaticanomaly.spell.PrismaticBlinkSpell;
import com.oculifelis.prismaticanomaly.spell.RiftJavelinSpell;
import com.oculifelis.prismaticanomaly.spell.StarlightDelugeSpell;
import com.oculifelis.prismaticanomaly.spell.StarshardVolleySpell;
import com.oculifelis.prismaticanomaly.spell.SupernovaApotheosisSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSpells {
    public static final DeferredRegister<AbstractSpell> SPELLS =
            DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, PrismaticAnomalyMod.MOD_ID);
    /** Spells of feature groups that are off land here. This register is never attached, so they never exist. */
    private static final DeferredRegister<AbstractSpell> OFF =
            DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, PrismaticAnomalyMod.MOD_ID);

    private static DeferredRegister<AbstractSpell> reg(Feature feature) {
        return feature.on() ? SPELLS : OFF;
    }


    public static final DeferredHolder<AbstractSpell, AbstractSpell> STARSHARD_VOLLEY =
            SPELLS.register("starshard_volley", StarshardVolleySpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> LASH_OF_THE_CHOIR =
            SPELLS.register("lash_of_the_choir", LashOfTheChoirSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> PRISMATIC_BLINK =
            SPELLS.register("prismatic_blink", PrismaticBlinkSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> CHROMATIC_CRUCIBLE =
            SPELLS.register("chromatic_crucible", ChromaticCrucibleSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> OCULAR_WARD =
            reg(Feature.DEFENSE_SPELLS).register("ocular_ward", OcularWardSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> CHROMATIC_MENDING =
            reg(Feature.DEFENSE_SPELLS).register("chromatic_mending", ChromaticMendingSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> REFRACTION_AEGIS =
            reg(Feature.DEFENSE_SPELLS).register("refraction_aegis", RefractionAegisSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> SANCTUM_SIGIL =
            reg(Feature.DEFENSE_SPELLS).register("sanctum_sigil", SanctumSigilSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> LIGHTWEAVE =
            SPELLS.register("lightweave", LightweaveSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> PRISM_BARRAGE =
            SPELLS.register("prism_barrage", PrismBarrageSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> RIFT_JAVELIN =
            SPELLS.register("rift_javelin", RiftJavelinSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> PRISMATIC_SUPERCLUSTER =
            SPELLS.register("prismatic_supercluster", PrismaticSuperclusterSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> GRAVITY_CAROUSEL =
            SPELLS.register("gravity_carousel", GravityCarouselSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> SOLARIS_PRISM_BEAM =
            SPELLS.register("solaris_prism_beam", SolarisPrismBeamSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> STARLIGHT_DELUGE =
            SPELLS.register("starlight_deluge", StarlightDelugeSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> IRIDESCENT_TENDRILS =
            SPELLS.register("iridescent_tendrils", IridescentTendrilsSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> CHROMATIC_ARCSTORM =
            SPELLS.register("chromatic_arcstorm", ChromaticArcstormSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> KALEIDOSCOPE_CATACLYSM =
            SPELLS.register("kaleidoscope_cataclysm", KaleidoscopeCataclysmSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> HYPERFOLD_MANIFESTATION =
            SPELLS.register("hyperfold_manifestation", HyperfoldManifestationSpell::new);

    public static final DeferredHolder<AbstractSpell, AbstractSpell> SHATTERED_SELF =
            SPELLS.register("shattered_self", ShatteredSelfSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> SUPERNOVA_APOTHEOSIS =
            SPELLS.register("supernova_apotheosis", SupernovaApotheosisSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> PRISM_CRUSH =
            SPELLS.register("prism_crush", PrismCrushSpell::new);

    public static final DeferredHolder<AbstractSpell, AbstractSpell> LAST_HUE =
            SPELLS.register("last_hue", LastHueSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> REELING_HOOK =
            SPELLS.register("reeling_hook", ReelingHookSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> SILK_MOTHS =
            SPELLS.register("silk_moths", SilkMothsSpell::new);

    // Tertiary ring (Field of Eyes is scroll-only)
    public static final DeferredHolder<AbstractSpell, AbstractSpell> SWORD_MERIDIAN =
            reg(Feature.TERTIARY_SPELLS).register("sword_meridian", SwordMeridianSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> BLACK_SUN_APERTURE =
            reg(Feature.TERTIARY_SPELLS).register("black_sun_aperture", BlackSunApertureSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> SPECTRAL_GYRE =
            reg(Feature.TERTIARY_SPELLS).register("spectral_gyre", SpectralGyreSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> HARDLIGHT_COLOSSUS =
            reg(Feature.TERTIARY_SPELLS).register("hardlight_colossus", HardlightColossusSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> GALLERY_OF_ANGLES =
            reg(Feature.TERTIARY_SPELLS).register("gallery_of_angles", GalleryOfAnglesSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> REFRACTION_LOOM =
            reg(Feature.TERTIARY_SPELLS).register("refraction_loom", RefractionLoomSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> SPIRE_BLOOM =
            reg(Feature.TERTIARY_SPELLS).register("spire_bloom", SpireBloomSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> COMET_DIVE =
            reg(Feature.TERTIARY_SPELLS).register("comet_dive", CometDiveSpell::new);
    public static final DeferredHolder<AbstractSpell, AbstractSpell> FIELD_OF_EYES =
            reg(Feature.TERTIARY_SPELLS).register("field_of_eyes", FieldOfEyesSpell::new);

    public static void register(IEventBus bus) {
        SPELLS.register(bus);
    }

    private ModSpells() {}
}
