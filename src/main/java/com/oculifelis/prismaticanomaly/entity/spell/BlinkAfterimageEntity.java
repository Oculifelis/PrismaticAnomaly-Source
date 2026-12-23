package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.spell.CasterRules;
import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.registry.ModSounds;
import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.registry.ModSpells;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.UUID;

public class BlinkAfterimageEntity extends Entity {
    private static final EntityDataAccessor<Boolean> TRAIL_ONLY =
            SynchedEntityData.defineId(BlinkAfterimageEntity.class, EntityDataSerializers.BOOLEAN);

    private float shatterDamage = 0.0F;
    @Nullable private UUID ownerUuid;

    public BlinkAfterimageEntity(EntityType<? extends BlinkAfterimageEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public BlinkAfterimageEntity(Level level) {
        this(ModEntities.BLINK_AFTERIMAGE.get(), level);
    }

    public BlinkAfterimageEntity(Level level, LivingEntity owner, float shatterDamage) {
        this(ModEntities.BLINK_AFTERIMAGE.get(), level);
        this.ownerUuid = owner.getUUID();
        this.shatterDamage = shatterDamage;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(TRAIL_ONLY, false); }

    public void setTrailOnly() { entityData.set(TRAIL_ONLY, true); }
    public boolean isTrailOnly() { return entityData.get(TRAIL_ONLY); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && !isTrailOnly()) {
            if (tickCount == 1) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.blinkDepart(position());
            if (tickCount == 12) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.blinkShatter(position());
        }
        if (!(level() instanceof ServerLevel sl)) return;
        if (tickCount == 12 && shatterDamage > 0.1F) {
            LivingEntity owner = ownerUuid != null && sl.getEntity(ownerUuid) instanceof LivingEntity le ? le : null;
            sl.playSound(null, blockPosition(), ModSounds.REFRACTION_SHATTER.get(), SoundSource.PLAYERS, 1.5F, 1.4F);
            AABB box = getBoundingBox().inflate(4.2);
            for (LivingEntity v : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != owner && e.isAlive() && (owner == null || !e.isAlliedTo(owner)) && !CasterRules.spares(sl, ownerUuid, e))) {
                if (owner != null) {
                    DamageSources.applyDamage(v, shatterDamage, ModSpells.PRISMATIC_BLINK.get().getDamageSource(this, owner));
                    PrismaticSynergyHandler.applyRefraction(v, 140, 2);
                } else {
                    v.hurt(ModDamageTypes.burn(level()), shatterDamage);
                }
            }
        }
        if (tickCount > (isTrailOnly() ? 8 : 18)) discard();
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
