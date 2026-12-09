package com.oculifelis.prismaticanomaly.entity.spell;

import com.oculifelis.prismaticanomaly.registry.ModEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class PrismaticAfterburnEntity extends Entity {
    public static final int STYLE_NUCLEAR_MELT = 0;
    public static final int STYLE_HEX_CRYSTAL = 1;
    public static final int STYLE_RIFT_TEAR = 2;
    public static final int STYLE_MIRROR_SHATTER = 3;
    public static final int STYLE_STARLIGHT_CRATER = 4;
    /** Ground burn only, with no rising beam or column. */
    public static final int STYLE_ARC_SCORCH = 5;
    public static final int STYLE_ARC_BURST = 6;

    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(PrismaticAfterburnEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DURATION =
            SynchedEntityData.defineId(PrismaticAfterburnEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(PrismaticAfterburnEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STYLE =
            SynchedEntityData.defineId(PrismaticAfterburnEntity.class, EntityDataSerializers.INT);

    public PrismaticAfterburnEntity(EntityType<? extends PrismaticAfterburnEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public static void spawn(Level level, double x, double y, double z, float radius, int durationTicks, int rgb) {
        spawn(level, x, y, z, radius, durationTicks, rgb, STYLE_NUCLEAR_MELT);
    }

    public static void spawn(Level level, double x, double y, double z, float radius, int durationTicks, int rgb, int style) {
        if (level.isClientSide) return;
        PrismaticAfterburnEntity burn = new PrismaticAfterburnEntity(ModEntities.PRISMATIC_AFTERBURN.get(), level);
        burn.setPos(x, y + 0.06, z);
        burn.entityData.set(RADIUS, radius);
        burn.entityData.set(DURATION, durationTicks);
        burn.entityData.set(COLOR, rgb);
        burn.entityData.set(STYLE, style);
        level.addFreshEntity(burn);
    }

    public float getRadius() { return entityData.get(RADIUS); }
    public int getDuration() { return entityData.get(DURATION); }
    public int getColorRgb() { return entityData.get(COLOR); }
    public int getStyle() { return entityData.get(STYLE); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 8.0F);
        builder.define(DURATION, 200);
        builder.define(COLOR, 0xFF3CA6);
        builder.define(STYLE, STYLE_NUCLEAR_MELT);
    }

    @Override
    public void tick() {
        super.tick();
        int dur = getDuration();
        if (level().isClientSide && getStyle() != STYLE_ARC_BURST) {
            net.minecraft.world.phys.Vec3 at = position();
            if (tickCount == 1) com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.burst(at, getRadius(), getColorRgb(), getStyle());
            // Let existing motes fade as the mark cools near the end of its life.
            if (tickCount < dur - 36) {
                com.oculifelis.prismaticanomaly.client.fx.SpellFxPresets.afterglow(
                        at, getRadius(), getColorRgb(), getStyle(), 1.0F - (float) tickCount / dur);
            }
        }
        if (level() instanceof ServerLevel sl) {
            if (tickCount >= dur) {
                discard();
                return;
            }
        }
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
