package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

public final class ModTags {
    public static final class Entities {
        public static final TagKey<EntityType<?>> RIFT_IMMUNE = TagKey.create(
                Registries.ENTITY_TYPE, PrismaticAnomalyMod.id("rift_immune"));
        public static final TagKey<EntityType<?>> GRAVITY_CAROUSEL_IMMUNE = TagKey.create(
                Registries.ENTITY_TYPE, PrismaticAnomalyMod.id("gravity_carousel_immune"));
        /** Moving spell entities that are not projectiles but still stop at the Refraction Aegis (wisps, swarms). */
        public static final TagKey<EntityType<?>> AEGIS_BLOCKABLE = TagKey.create(
                Registries.ENTITY_TYPE, PrismaticAnomalyMod.id("aegis_blockable"));
        /** Projectiles the Refraction Aegis lets through, such as area clouds and breath cones. */
        public static final TagKey<EntityType<?>> AEGIS_IGNORED = TagKey.create(
                Registries.ENTITY_TYPE, PrismaticAnomalyMod.id("aegis_ignored"));
        /** Rift creatures and prism beasts that guard the same places: their area attacks and shots spare each other. */
        public static final TagKey<EntityType<?>> RIFT_KIN = TagKey.create(
                Registries.ENTITY_TYPE, PrismaticAnomalyMod.id("rift_kin"));

        /** Whether both are rift kin, so one's attack should pass the other by. */
        public static boolean areKin(net.minecraft.world.entity.Entity a, net.minecraft.world.entity.Entity b) {
            return a != null && b != null && a.getType().is(RIFT_KIN) && b.getType().is(RIFT_KIN);
        }
    }

    public static final class Spells {
        /** Beam and ray spells whose damage stops at the Refraction Aegis when the wall stands between caster and target. */
        public static final TagKey<io.redspace.ironsspellbooks.api.spells.AbstractSpell> AEGIS_BEAMS = TagKey.create(
                io.redspace.ironsspellbooks.api.registry.SpellRegistry.SPELL_REGISTRY_KEY, PrismaticAnomalyMod.id("aegis_beams"));
    }

    public static final class Items {
        public static final TagKey<Item> PRISMATIC_FOCUS =
                TagKey.create(Registries.ITEM, PrismaticAnomalyMod.id("prismatic_focus"));
        public static final TagKey<Item> PRISMATIC_SPELLBOOKS = TagKey.create(
                Registries.ITEM, PrismaticAnomalyMod.id("prismatic_spellbooks"));
        /** Items Chromatic Echo copies never use, for other mods' loot bags and event starters. */
        public static final TagKey<Item> ECHO_NEVER_COPIED = TagKey.create(
                Registries.ITEM, PrismaticAnomalyMod.id("echo_never_copied"));
    }

    private ModTags() {}
}
