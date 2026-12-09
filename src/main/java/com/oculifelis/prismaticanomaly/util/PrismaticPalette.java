package com.oculifelis.prismaticanomaly.util;

import org.joml.Vector3f;

public final class PrismaticPalette {
    public static final int ABYSSAL_VOID = 0x0A0618;
    public static final int NEON_VIOLET = 0xA844FF;
    public static final int FESTIVAL_MAGENTA = 0xFF3CA6;
    public static final int ELECTRIC_CYAN = 0x2BE8FF;
    public static final int ACID_GREEN = 0x2CEFA8;   // Bioluminescent Viridian-Teal (cohesive with cosmic palette)
    public static final int ASTRAL_GOLD = 0xFFD86B;

    public static Vector3f toVec3f(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        return new Vector3f(r, g, b);
    }

    private PrismaticPalette() {}
}
