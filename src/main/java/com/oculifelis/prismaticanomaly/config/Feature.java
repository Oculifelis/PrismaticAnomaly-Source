package com.oculifelis.prismaticanomaly.config;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Locale;

/**
 * The feature groups in prismatic_anomaly-common.toml. Registries route a group's entries to a register that is never
 * attached when the group is off, and data files name a group with the {@code prismatic_anomaly:feature} condition.
 * The core (Prismatic school, its main spells, materials, spellbooks, staffs, building blocks and the two structures)
 * has no switch.
 */
public enum Feature {
    DEFENSE_SPELLS("defenseSpells",
            "Defense spells: Ocular Ward, Chromatic Mending, Refraction Aegis and Sanctum Sigil."),
    TERTIARY_SPELLS("tertiarySpells",
            "Tertiary ring spells unlocked by mastering a main spell (Sword Meridian, Black Sun Aperture and the rest), plus",
            "the Field of Eyes scroll found in End Cities."),
    RIFT_CREATURES("riftCreatures",
            "Rift creatures (Lumen Wisp, Prismweaver Acolyte, Lens Cantor, Rift-Touched Acolyte, Refracted Sentinel), their spawn",
            "eggs and natural spawns, and the Prismatic Rift night event that brings them in waves."),
    BEASTS("beasts",
            "Prism beasts: Prism Stag, Lantern Ape, Lantern-Chest Ape and Crest Raptor, with their spawn eggs and loot."),
    BOSSES("bosses",
            "Bosses: the Choir of the Rift, the Hyperfold and the Thousand Facets, with the Rift Summoning Altar, Rift Resonator,",
            "Fractured Heart, Unfolded Facet, boss spawn eggs and the Prismatic Boss Bag."),
    WEAPONS("weapons",
            "Weapons: the three cord whips, Refracted Spear, Refracted Greatsword, Spectrum Longbow, Facet Gauntlets and Facet Shards."),
    ARMOR("armor",
            "Armor sets: Prismweaver, Astral Celebrant and Choir Regalia, with their set bonuses."),
    ACCESSORIES("accessories",
            "Curios accessories (rings, necklaces, the Halo of the Choir, the Tesseract Catalyst) and the Prism Wings."),
    MACHINES("machines",
            "Machines: Refraction Pylon, Starlight Condenser and Aurora Brazier.");

    final String key;
    final String[] comment;
    ModConfigSpec.ConfigValue<Boolean> value;
    private Boolean cached;

    Feature(String key, String... comment) {
        this.key = key;
        this.comment = comment;
    }

    /** The name used in the config file and in {@code {"type": "prismatic_anomaly:feature", "feature": "..."}}. */
    public String key() {
        return this.key;
    }

    /** Whether this group is on. Read once; the config is a startup config, so it never changes while running. */
    public boolean on() {
        Boolean c = this.cached;
        if (c != null) return c;
        if (!PrismaticCommonConfig.SPEC.isLoaded()) {
            PrismaticAnomalyMod.LOGGER.warn("Feature {} checked before prismatic_anomaly-common.toml loaded; treating it as on", this.key);
            return true;
        }
        this.cached = c = this.value.get();
        return c;
    }

    public static Feature byKey(String key) {
        for (Feature f : values()) {
            if (f.key.equals(key) || f.name().toLowerCase(Locale.ROOT).equals(key)) return f;
        }
        return null;
    }
}
