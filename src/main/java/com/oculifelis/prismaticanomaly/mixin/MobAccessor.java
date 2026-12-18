package com.oculifelis.prismaticanomaly.mixin;

import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a rift creature go back to normal despawning once the Prismatic Rift has closed. */
@Mixin(Mob.class)
public interface MobAccessor {
    @Accessor("persistenceRequired")
    void prismatic_anomaly$setPersistenceRequired(boolean value);
}
