package com.oculifelis.prismaticanomaly.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class HyperfoldGeometry {
    public static final float BOSS_SCALE = 2.25F;
    public static final float AVATAR_SCALE = 1.55F;
    public static final float W_DISTANCE = 2.75F;
    public static final float PROJECTION = 1.85F;
    public static final float NODE_WIDTH = 9F / 16F;
    public static final float BOB = 0.18F;
    private static final double CLEARANCE = 0.25;

    private HyperfoldGeometry() {}

    public static float radius(float scale) {
        // A rotated 4D vertex has length 2. The largest projected length occurs at w = 4 / W_DISTANCE.
        double vertex = 2 * PROJECTION / Math.sqrt(W_DISTANCE * W_DISTANCE - 4);
        double corner = PROJECTION / (W_DISTANCE - 2) * NODE_WIDTH / BOSS_SCALE * Math.sqrt(3) / 2;
        double coreQuad = 1.45 * Math.sqrt(2);
        return (float) (scale * Math.max(coreQuad, vertex + corner));
    }

    public static float diameter(float scale) {
        return 2 * radius(scale);
    }

    public static float height(float scale) {
        return diameter(scale) + 2 * BOB;
    }

    public static float centerHeight(float scale, float time) {
        return radius(scale) + BOB + BOB * (float) Math.sin(time * 0.09);
    }

    public static Vec3 center(Entity entity, float scale) {
        return entity.position().add(0, centerHeight(scale, entity.tickCount), 0);
    }

    /** Looks across the full swept footprint and uses actual collision shapes, including slabs and stairs. */
    public static double hoverFloor(Entity entity, double x, double feet, double z, float scale) {
        double radius = radius(scale);
        AABB ground = new AABB(x - radius, feet - 2, z - radius, x + radius, feet + 1.25, z + radius);
        double min = Double.NEGATIVE_INFINITY;
        for (var shape : entity.level().getBlockCollisions(entity, ground)) {
            min = Math.max(min, shape.bounds().maxY + CLEARANCE);
        }
        return min;
    }
}
