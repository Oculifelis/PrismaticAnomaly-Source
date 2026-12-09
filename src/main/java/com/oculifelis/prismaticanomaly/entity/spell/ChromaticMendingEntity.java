package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class ChromaticMendingEntity extends Entity {
    public ChromaticMendingEntity(EntityType<? extends ChromaticMendingEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public ChromaticMendingEntity(Level level) {
        this(ModEntities.CHROMATIC_MENDING.get(), level);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount <= 30) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.mendingTick(position(), tickCount);
        if (level() instanceof ServerLevel sl) {
            if (tickCount > 36) discard();
        }
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
