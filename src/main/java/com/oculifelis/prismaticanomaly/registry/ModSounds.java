package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, PrismaticAnomalyMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> STARSHARD_CAST = register("spell.starshard_volley.cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> LASH_WHIP = register("spell.lash_of_the_choir.cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRISMATIC_BLINK = register("spell.prismatic_blink.cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHROMATIC_CRUCIBLE_ERUPT = register("spell.chromatic_crucible.erupt");
    public static final DeferredHolder<SoundEvent, SoundEvent> OCULAR_WARD_CHIME = register("spell.ocular_ward.chime");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_JAVELIN_THROW = register("spell.rift_javelin.throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRISMATIC_SUPERCLUSTER = register("spell.prismatic_supercluster.erupt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAROUSEL_HUM = register("spell.gravity_carousel.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOLARIS_PRISM_BEAM = register("spell.solaris_prism_beam.beam");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARLIGHT_DELUGE_CHORD = register("spell.starlight_deluge.chord");
    public static final DeferredHolder<SoundEvent, SoundEvent> TENDRIL_DRAIN = register("spell.iridescent_tendrils.drain");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUPERNOVA_CHARGE = register("spell.supernova_apotheosis.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUPERNOVA_DETONATE = register("spell.supernova_apotheosis.detonate");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHOIR_AMBIENT = register("entity.the_choir_of_the_rift.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHOIR_PHASE = register("entity.the_choir_of_the_rift.phase");
    public static final DeferredHolder<SoundEvent, SoundEvent> REFRACTION_SHATTER = register("spell.refraction.shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCSTORM_STRIKE = register("spell.chromatic_arcstorm.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYPERFOLD_SHIFT = register("entity.the_hyperfold.shift");
    public static final DeferredHolder<SoundEvent, SoundEvent> KALEIDOSCOPE_SHATTER = register("spell.kaleidoscope_cataclysm.shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRISMATIC_BLINK_CHIME = register("spell.prismatic_blink.chime");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARSHARD_CHIME = register("spell.starshard_volley.chime");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARSHARD_SPARKLE = register("spell.starshard_volley.sparkle");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARSHARD_LAUNCH = register("spell.starshard_volley.launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARSHARD_IMPACT = register("spell.starshard_volley.impact");

    // Tertiary ring
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_MERIDIAN_MARK = register("spell.sword_meridian.mark");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_MERIDIAN_RELEASE = register("spell.sword_meridian.release");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_MERIDIAN_BLADE = register("spell.sword_meridian.blade");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_MERIDIAN_SHATTER = register("spell.sword_meridian.shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_SUN_OPEN = register("spell.black_sun_aperture.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_SUN_CLOSE = register("spell.black_sun_aperture.close");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_SUN_BURN = register("spell.black_sun_aperture.burn");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPECTRAL_GYRE_FORM = register("spell.spectral_gyre.form");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPECTRAL_GYRE_HOWL = register("spell.spectral_gyre.howl");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPECTRAL_GYRE_FLING = register("spell.spectral_gyre.fling");
    public static final DeferredHolder<SoundEvent, SoundEvent> HARDLIGHT_COLOSSUS_FORM = register("spell.hardlight_colossus.form");
    public static final DeferredHolder<SoundEvent, SoundEvent> HARDLIGHT_COLOSSUS_SWING = register("spell.hardlight_colossus.swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> HARDLIGHT_COLOSSUS_IMPACT = register("spell.hardlight_colossus.impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> HARDLIGHT_COLOSSUS_BLOCK = register("spell.hardlight_colossus.block");
    public static final DeferredHolder<SoundEvent, SoundEvent> HARDLIGHT_COLOSSUS_BREAK = register("spell.hardlight_colossus.break");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALLERY_PLACE = register("spell.gallery_of_angles.place");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALLERY_LINK = register("spell.gallery_of_angles.link");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALLERY_PASS = register("spell.gallery_of_angles.pass");
    public static final DeferredHolder<SoundEvent, SoundEvent> REFRACTION_LOOM_WEAVE = register("spell.refraction_loom.weave");
    public static final DeferredHolder<SoundEvent, SoundEvent> REFRACTION_LOOM_TAUT = register("spell.refraction_loom.taut");
    public static final DeferredHolder<SoundEvent, SoundEvent> REFRACTION_LOOM_SNAP = register("spell.refraction_loom.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPIRE_BLOOM_RISE = register("spell.spire_bloom.rise");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPIRE_BLOOM_SHATTER = register("spell.spire_bloom.shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPIRE_BLOOM_SLAM = register("spell.spire_bloom.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMET_DIVE_LAUNCH = register("spell.comet_dive.launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMET_DIVE_CHARGE = register("spell.comet_dive.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMET_DIVE_FALL = register("spell.comet_dive.fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMET_DIVE_IMPACT = register("spell.comet_dive.impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIELD_OF_EYES_OPEN = register("spell.field_of_eyes.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIELD_OF_EYES_BEAM = register("spell.field_of_eyes.beam");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(PrismaticAnomalyMod.id(name)));
    }

    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
    }

    private ModSounds() {}
}
