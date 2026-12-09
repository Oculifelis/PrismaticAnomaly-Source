package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registry names used up to 2.0.0.10 and the names they carry today. Worlds, inventories, Curios slots, spellbooks,
 * scrolls and learned spells saved with an old name load as the new entry. This is the one list of old to new names.
 */
public final class LegacyIds {
    private LegacyIds() {}

    // old -> new, per registry
    private static final String[][] SPELLS = {
            {"maw_of_the_festival", "prismatic_supercluster"},
            {"acidic_sigil", "chromatic_crucible"},
            {"gaze_of_the_abyss", "solaris_prism_beam"},
    };
    private static final String[][] ENTITIES = {
            {"maw_eruption", "prismatic_supercluster"},
            {"acidic_sigil", "chromatic_crucible"},
            {"abyssal_gaze_beam", "solaris_prism_beam"},
            {"hyperfold_avatar", "hyperfold_manifestation"},
            {"chromatic_lightning", "chromatic_arcstorm"},
            {"iridescent_tendril", "iridescent_tendrils"},
            {"choir_of_the_rift", "the_choir_of_the_rift"},
            {"prismatic_rift_invasion", "prismatic_rift"},
            {"compass_effect", "prismatic_spell_effect"},
            {"boss_death_burst", "prismatic_boss_death_burst"},
    };
    private static final String[][] ITEMS = {
            {"ring_of_refraction", "ring_of_endless_refraction"},
            {"rift_altar", "rift_summoning_altar"},
            {"astral_celebrant_helmet", "astral_celebrant_cowl"},
            {"astral_celebrant_chestplate", "astral_celebrant_robes"},
            {"astral_celebrant_boots", "astral_celebrant_slippers"},
            {"choir_regalia_helmet", "choir_regalia_crown"},
            {"choir_regalia_chestplate", "choir_regalia_vestments"},
    };
    private static final String[][] BLOCKS = {
            {"rift_altar", "rift_summoning_altar"},
    };
    private static final String[][] EFFECTS = {
            {"refraction", "prismatic_refraction"},
    };
    private static final String[][] ATTRIBUTES = {
            {"prismatic_magic_resist", "prismatic_magic_resistance"},
    };
    private static final String[][] SOUNDS = {
            {"spell.maw_of_the_festival.erupt", "spell.prismatic_supercluster.erupt"},
            {"spell.acidic_sigil.erupt", "spell.chromatic_crucible.erupt"},
            {"spell.gaze_of_the_abyss.beam", "spell.solaris_prism_beam.beam"},
            {"entity.choir_of_the_rift.ambient", "entity.the_choir_of_the_rift.ambient"},
            {"entity.choir_of_the_rift.phase", "entity.the_choir_of_the_rift.phase"},
            {"entity.hyperfold.shift", "entity.the_hyperfold.shift"},
    };
    private static final String[][] TABS = {
            {"main", "prismatic_anomaly"},
    };

    /** Must run before the registries fire their RegisterEvent, i.e. from the mod constructor. */
    public static void register() {
        add(ModSpells.SPELLS, SPELLS);
        add(ModEntities.ENTITIES, ENTITIES);
        add(ModItems.ITEMS, ITEMS);
        add(ModBlocks.BLOCKS, BLOCKS);
        add(ModEffects.EFFECTS, EFFECTS);
        add(ModAttributes.ATTRIBUTES, ATTRIBUTES);
        add(ModSounds.SOUNDS, SOUNDS);
        add(ModCreativeTabs.TABS, TABS);
    }

    public static int count() {
        return SPELLS.length + ENTITIES.length + ITEMS.length + BLOCKS.length + EFFECTS.length + ATTRIBUTES.length
                + SOUNDS.length + TABS.length;
    }

    private static void add(DeferredRegister<?> register, String[][] pairs) {
        for (String[] pair : pairs) register.addAlias(PrismaticAnomalyMod.id(pair[0]), PrismaticAnomalyMod.id(pair[1]));
    }
}
