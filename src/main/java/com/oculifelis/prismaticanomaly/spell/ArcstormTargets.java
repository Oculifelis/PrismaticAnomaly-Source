package com.oculifelis.prismaticanomaly.spell;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;

/**
 * Who the Chromatic Arcstorm cone and its kill forks may hit, read from
 * {@code data/<namespace>/prismatic_anomaly/spell_tuning/arcstorm.json}. By default tamed pets (anything with an
 * owner, such as wolves, cats, parrots and horses) are spared. Villagers are not.
 */
public final class ArcstormTargets {
    private static final String KEY = "arcstorm";

    private ArcstormTargets() {}

    /** True unless a datapack sets {@code "spare_tamed_pets": false}. */
    public static boolean spareTamedPets() {
        JsonObject entry = KillBurstTuning.TABLE.raw(PrismaticAnomalyMod.id(KEY));
        JsonElement value = entry == null ? null : entry.get("spare_tamed_pets");
        return value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean() || value.getAsBoolean();
    }

    public static boolean isTamedPet(LivingEntity entity) {
        return entity instanceof OwnableEntity pet && pet.getOwnerUUID() != null;
    }

    /** False for a target the storm must leave alone. */
    public static boolean mayHit(LivingEntity target) {
        return !(spareTamedPets() && isTamedPet(target));
    }
}
