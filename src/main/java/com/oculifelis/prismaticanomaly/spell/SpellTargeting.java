package com.oculifelis.prismaticanomaly.spell;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public final class SpellTargeting {
    private static final double EDGE = 0.02;
    private static final double AIM_DROP = 24.0;
    // VoxelShape.clip samples 0.1% along the ray to check whether it starts inside a block.
    private static final double RAY_START_FACTOR = 0.001;
    private static final double TARGET_HEADROOM = AIM_DROP * RAY_START_FACTOR + EDGE;
    private static final double FLAT_TOLERANCE = 0.18;
    private static final int SAMPLE_COUNT = 8;

    @Nullable
    public static Vec3 groundTarget(Level level, LivingEntity caster, double range, double radius) {
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(range));
        BlockHitResult block = clip(level, caster, eye, end);
        Vec3 reach = block.getLocation();
        AABB search = caster.getBoundingBox().expandTowards(reach.subtract(eye)).inflate(1.0);
        EntityHitResult target = ProjectileUtil.getEntityHitResult(caster, eye, reach, search,
                candidate -> candidate instanceof LivingEntity living && living.isAlive()
                        && !living.isSpectator() && living.isPickable(), eye.distanceToSqr(reach));
        if (target != null) {
            Vec3 belowTarget = target.getEntity().position().add(0, TARGET_HEADROOM, 0);
            return finish(level, caster, surfaceBelow(level, caster, belowTarget, AIM_DROP), radius);
        }
        return groundAtImpact(level, caster, block, radius);
    }

    @Nullable
    static Vec3 groundAtImpact(Level level, LivingEntity caster, BlockHitResult impact, double radius) {
        if (isUsableTop(level, impact)) {
            Vec3 surface = impact.getLocation();
            if (level.getFluidState(impact.getBlockPos()).is(FluidTags.WATER)) return surface;
            return bestFootprint(level, caster, surface, radius);
        }
        Vec3 aim = impact.getLocation();
        if (impact.getType() == HitResult.Type.BLOCK) {
            aim = aim.add(Vec3.atLowerCornerOf(impact.getDirection().getNormal()).scale(EDGE));
        }
        return finish(level, caster, surfaceBelow(level, caster, aim, AIM_DROP), radius);
    }

    @Nullable
    private static Vec3 finish(Level level, LivingEntity caster, @Nullable Vec3 surface, double radius) {
        if (surface == null) {
            Vec3 feet = caster.position();
            double depth = Math.max(0, feet.y - level.getMinBuildHeight());
            double headroom = depth * RAY_START_FACTOR + EDGE;
            surface = surfaceBelow(level, caster, feet.add(0, headroom, 0), depth + headroom);
        }
        return surface == null ? null : bestFootprint(level, caster, surface, radius);
    }

    private static Vec3 bestFootprint(Level level, LivingEntity caster, Vec3 origin, double radius) {
        int bestScore = supportedPoints(level, caster, origin, radius);
        if (bestScore == SAMPLE_COUNT) return origin;

        Vec3 best = origin;
        for (int i = 0; i < SAMPLE_COUNT; i++) {
            double angle = Math.PI * 2.0 * i / SAMPLE_COUNT;
            Vec3 probe = origin.add(1.8 * Math.cos(angle), 1.25, 1.8 * Math.sin(angle));
            Vec3 candidate = surfaceBelow(level, caster, probe, 2.5);
            if (candidate == null) continue;
            int score = supportedPoints(level, caster, candidate, radius);
            if (score > bestScore) {
                best = candidate;
                bestScore = score;
                if (score == SAMPLE_COUNT) break;
            }
        }
        return best;
    }

    private static int supportedPoints(Level level, LivingEntity caster, Vec3 center, double radius) {
        int supported = 0;
        for (int i = 0; i < SAMPLE_COUNT; i++) {
            double angle = Math.PI * 2.0 * i / SAMPLE_COUNT;
            Vec3 probe = center.add(radius * 0.82 * Math.cos(angle), FLAT_TOLERANCE,
                    radius * 0.82 * Math.sin(angle));
            Vec3 surface = surfaceBelow(level, caster, probe, FLAT_TOLERANCE * 2);
            if (surface != null) supported++;
        }
        return supported;
    }

    @Nullable
    private static Vec3 surfaceBelow(Level level, LivingEntity caster, Vec3 start, double distance) {
        if (distance <= 0 || !level.hasChunkAt(BlockPos.containing(start))) return null;
        Vec3 bottom = new Vec3(start.x, Math.max(level.getMinBuildHeight() - EDGE, start.y - distance), start.z);
        Vec3 cursor = start;
        while (cursor.y > bottom.y) {
            BlockHitResult hit = level.clip(new ClipContext(cursor, bottom, ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, caster) {
                @Override
                public VoxelShape getBlockShape(BlockState state, BlockGetter blocks, BlockPos pos) {
                    return state.is(BlockTags.LEAVES) ? Shapes.empty() : super.getBlockShape(state, blocks, pos);
                }
            });
            if (hit.getType() == HitResult.Type.MISS) return null;
            if (isUsableTop(level, hit)) return hit.getLocation();
            cursor = new Vec3(start.x, hit.getBlockPos().getY() - EDGE, start.z);
        }
        return null;
    }

    private static boolean isUsableTop(Level level, BlockHitResult hit) {
        return hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP
                && !hit.isInside() && !level.getBlockState(hit.getBlockPos()).is(BlockTags.LEAVES);
    }

    private static BlockHitResult clip(Level level, LivingEntity caster, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, caster));
    }

    private SpellTargeting() {}
}
