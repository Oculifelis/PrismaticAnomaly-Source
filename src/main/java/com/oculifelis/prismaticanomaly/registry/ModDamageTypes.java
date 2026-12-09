package com.oculifelis.prismaticanomaly.registry;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;


/**
 * Prismatic damage types and the sources built from them. Every Prismatic hit that is not a spell's own
 * school damage goes through here, so the death screen names the Prismatic cause instead of plain magic.
 *
 * Spell school damage uses Fundamentum's shared prismatic type. The Prismatic-only causes below are tagged
 * #fundamentum:element/prismatic, so Fundamentum's prismatic damage and resistance apply to them too.
 */
public final class ModDamageTypes {
    /** School damage of every Prismatic spell (Iron's names the spell itself on the death screen). */
    public static final ResourceKey<DamageType> PRISMATIC_MAGIC =
            ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("fundamentum", "prismatic"));
    /** Refraction hits from a known attacker: mobs, bosses, counters, the longbow, Refraction shatter. */
    public static final ResourceKey<DamageType> REFRACTION = key("refraction");
    /** Prismatic hits with no attacker left: pylons, orphaned spell entities. */
    public static final ResourceKey<DamageType> PRISMATIC_BURN = key("prismatic_burn");
    /** The Void Burn effect's damage over time. */
    public static final ResourceKey<DamageType> VOID_BURN = key("void_burn");

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, PrismaticAnomalyMod.id(name));
    }

    private static Holder<DamageType> holder(Level level, ResourceKey<DamageType> key) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
    }

    /** Refraction damage credited to {@code attacker}; with no attacker it is a plain Prismatic burn. */
    public static DamageSource refraction(Level level, Entity direct, Entity attacker) {
        if (attacker == null && direct == null) return burn(level);
        return new DamageSource(holder(level, REFRACTION), direct, attacker);
    }

    public static DamageSource refraction(Level level, Entity attacker) {
        return refraction(level, attacker, attacker);
    }

    public static DamageSource burn(Level level) {
        return new DamageSource(holder(level, PRISMATIC_BURN));
    }

    public static DamageSource voidBurn(Level level) {
        return new DamageSource(holder(level, VOID_BURN));
    }

    private ModDamageTypes() {}
}
