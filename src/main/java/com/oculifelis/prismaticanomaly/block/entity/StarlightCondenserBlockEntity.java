package com.oculifelis.prismaticanomaly.block.entity;

import com.oculifelis.prismaticanomaly.registry.ModBlockEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class StarlightCondenserBlockEntity extends BlockEntity {
    public static final int MAX_ICHOR = 16;
    private int storedIchor = 0;
    private int progress = 0;

    public StarlightCondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STARLIGHT_CONDENSER.get(), pos, state);
    }

    public int getStoredIchor() { return storedIchor; }

    public int takeAllIchor() {
        int out = storedIchor;
        storedIchor = 0;
        setChanged();
        return out;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, StarlightCondenserBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.storedIchor >= MAX_ICHOR) return;
        // Distills starlight into Prismatic Ichor at night under open sky!
        if (sl.isNight() && sl.canSeeSky(pos.above())) {
            if (++be.progress >= 600) { // 1 Ichor every 30 seconds of open-sky night
                be.progress = 0;
                be.storedIchor++;
                be.setChanged();
                sl.sendParticles(ModParticles.STAR_SPARK.get(), pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5, 14, 0.25, 0.35, 0.25, 0.06);
            } else if (be.progress % 30 == 0) {
                sl.sendParticles(ModParticles.VOID_WISP.get(), pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 1, 0.15, 0.25, 0.15, 0.01);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("StoredIchor", storedIchor);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        storedIchor = tag.getInt("StoredIchor");
        progress = tag.getInt("Progress");
    }
}
