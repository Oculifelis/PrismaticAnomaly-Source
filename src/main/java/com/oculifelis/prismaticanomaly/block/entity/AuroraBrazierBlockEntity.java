package com.oculifelis.prismaticanomaly.block.entity;

import com.oculifelis.prismaticanomaly.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds no data; it is only there so the brazier's flame can be drawn as animated camera-facing ribbons. */
public class AuroraBrazierBlockEntity extends BlockEntity {
    public AuroraBrazierBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AURORA_BRAZIER.get(), pos, state);
    }
}
