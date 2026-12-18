package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.rift.PrismaticRift;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * The tear in the sky that hangs over a player while the Prismatic Rift event runs. It drifts above its anchor player,
 * grows in as the event starts, and fades out and removes itself once the event ends.
 */
public class PrismaticRiftEntity extends Entity {
    public static final float HEIGHT_ABOVE = 34.0F;
    private static final int FADE_TICKS = 60;
    private static final EntityDataAccessor<Integer> WAVE =
            SynchedEntityData.defineId(PrismaticRiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FADE =
            SynchedEntityData.defineId(PrismaticRiftEntity.class, EntityDataSerializers.INT);

    private UUID anchor;

    public PrismaticRiftEntity(EntityType<? extends PrismaticRiftEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    public PrismaticRiftEntity(ServerLevel level, Player anchor) {
        this(ModEntities.PRISMATIC_RIFT.get(), level);
        this.anchor = anchor.getUUID();
        this.moveTo(anchor.getX(), anchor.getY() + HEIGHT_ABOVE, anchor.getZ());
    }

    public UUID getAnchor() {
        return this.anchor;
    }

    /** Starts the fade-out now, for a second rift found over the same player. */
    public void close() {
        if (this.entityData.get(FADE) <= 0) {
            this.entityData.set(FADE, 1);
        }
    }

    public boolean isClosing() {
        return this.entityData.get(FADE) > 0;
    }

    public int getWave() {
        return this.entityData.get(WAVE);
    }

    /** 0 while fully open, rising to 1 as it closes. */
    public float fadeOut(float partialTick) {
        int f = this.entityData.get(FADE);
        return f <= 0 ? 0.0F : Math.min(1.0F, (f + partialTick) / FADE_TICKS);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WAVE, 0);
        builder.define(FADE, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        int fade = this.entityData.get(FADE);
        if (fade > 0) {
            if (fade >= FADE_TICKS) {
                this.discard();
            } else {
                this.entityData.set(FADE, fade + 1);
            }
            return;
        }
        if (!PrismaticRift.isActive(server)) {
            this.entityData.set(FADE, 1);
            return;
        }
        this.entityData.set(WAVE, PrismaticRift.wave(server));
        Player p = this.anchor == null ? null : server.getPlayerByUUID(this.anchor);
        if (p != null) {
            double ty = Math.max(p.getY(), server.getSeaLevel()) + HEIGHT_ABOVE;
            double dx = p.getX() - this.getX(), dz = p.getZ() - this.getZ();
            if (dx * dx + dz * dz > 96.0 * 96.0) {
                // After a long teleport the rift jumps over the player instead of trailing behind for minutes.
                this.setPos(p.getX(), ty, p.getZ());
                return;
            }
            this.setPos(this.getX() + (p.getX() - this.getX()) * 0.02, this.getY() + (ty - this.getY()) * 0.02,
                    this.getZ() + (p.getZ() - this.getZ()) * 0.02);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0 * 256.0;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Anchor")) {
            this.anchor = tag.getUUID("Anchor");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.anchor != null) {
            tag.putUUID("Anchor", this.anchor);
        }
    }
}
