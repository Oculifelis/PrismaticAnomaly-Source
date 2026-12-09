package com.oculifelis.prismaticanomaly.spell.tertiary;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Map;

/** The compass's fourth ring: each of these spells is learned only after the outer spell on its spoke. */
public final class TertiaryRing {
    /** Fourth-ring spell, then the third-ring spell on the same spoke that it needs. */
    public static final Map<String, String> REQUIRES = Map.of(
            "sword_meridian", "starlight_deluge",
            "black_sun_aperture", "supernova_apotheosis",
            "spectral_gyre", "prismatic_supercluster",
            "hardlight_colossus", "last_hue",
            "gallery_of_angles", "shattered_self",
            "refraction_loom", "iridescent_tendrils",
            "spire_bloom", "kaleidoscope_cataclysm",
            "comet_dive", "hyperfold_manifestation");

    private TertiaryRing() {}

    /** The spell that must be learned before {@code spell}, or null when it has none. */
    public static AbstractSpell requirement(AbstractSpell spell) {
        ResourceLocation id = spell.getSpellResource();
        if (!PrismaticAnomalyMod.MOD_ID.equals(id.getNamespace())) return null;
        String need = REQUIRES.get(id.getPath());
        if (need == null) return null;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> holder : ModSpells.SPELLS.getEntries()) {
            if (holder.getId().getPath().equals(need)) {
                AbstractSpell required = holder.get();
                // a disabled or always-known spell never blocks the ring
                return required.isEnabled() && required.requiresLearning() ? required : null;
            }
        }
        return null;
    }

    /** The unlearned spell blocking {@code spell} for this player, or null when it can be learned now. */
    public static AbstractSpell missing(Player player, AbstractSpell spell) {
        AbstractSpell need = requirement(spell);
        return need != null && !need.isLearned(player) ? need : null;
    }
}
