package com.oculifelis.prismaticanomaly.block.entity;

import com.oculifelis.prismaticanomaly.registry.ModDamageTypes;
import com.oculifelis.prismaticanomaly.entity.spell.RefractionArcEntity;
import com.oculifelis.prismaticanomaly.registry.ModBlockEntities;
import com.oculifelis.prismaticanomaly.registry.ModParticles;
import com.oculifelis.prismaticanomaly.spell.PrismaticSynergyHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.List;

public class RefractionPylonBlockEntity extends BlockEntity {
    private int cooldown = 0;

    public RefractionPylonBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REFRACTION_PYLON.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RefractionPylonBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (++be.cooldown < 35) return;
        be.cooldown = 0;

        // the crystal's tip, wherever the pylon points
        net.minecraft.core.Direction facing = state.hasProperty(com.oculifelis.prismaticanomaly.block.RefractionPylonBlock.FACING)
                ? state.getValue(com.oculifelis.prismaticanomaly.block.RefractionPylonBlock.FACING) : net.minecraft.core.Direction.UP;
        double tx = pos.getX() + 0.5 + facing.getStepX() * 0.45;
        double ty = pos.getY() + 0.5 + facing.getStepY() * 0.45;
        double tz = pos.getZ() + 0.5 + facing.getStepZ() * 0.45;
        AABB box = new AABB(pos).inflate(14.0);
        List<Monster> hostiles = sl.getEntitiesOfClass(Monster.class, box, Monster::isAlive);
        Monster target = hostiles.stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(tx, ty, tz))).orElse(null);
        if (target != null) {
            sl.addFreshEntity(new RefractionArcEntity(sl,
                    tx, ty, tz,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ()));
            target.hurt(ModDamageTypes.burn(sl), 5.0F);
            PrismaticSynergyHandler.applyRefraction(target, 140, 1);
            sl.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.8F, 1.3F);
            sl.sendParticles(ModParticles.STAR_SPARK.get(), tx + facing.getStepX() * 0.15, ty + facing.getStepY() * 0.15, tz + facing.getStepZ() * 0.15, 6, 0.2, 0.2, 0.2, 0.06);
        }
    }
}
