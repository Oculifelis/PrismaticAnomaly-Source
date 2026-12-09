package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

public final class PrismaticFxHelper {
    private static final int[] COSMIC_STOPS = {
            0xA844FF, // Neon Violet
            0xFF3CA6, // Rose Magenta
            0xFFD86B, // Astral Gold
            0x2BE8FF, // Starlight Cyan
            0x2CEFA8  // Bioluminescent Viridian
    };

    private static float scrollTime() {
        return (System.currentTimeMillis() % 100000L) / 1000.0F;
    }

    // --- Animation Easing Curves ---
    public static float clamp01(float x) { return Math.max(0.0F, Math.min(1.0F, x)); }
    public static float easeOutCubic(float t) { float u = 1.0F - clamp01(t); return 1.0F - u * u * u; }
    public static float easeInExpo(float t) { float c = clamp01(t); return c <= 0.0F ? 0.0F : (float) Math.pow(2.0, 10.0 * (c - 1.0)); }
    public static float easeOutBack(float t) {
        float c = clamp01(t) - 1.0F;
        return 1.0F + 2.70158F * c * c * c + 1.70158F * c * c;
    }

    public static RenderType additiveBeamType() {
        return PrismaticRenderTypes.additiveGlow(PrismaticShaders.PLASMA_BEAM_TEXTURE);
    }

    public static RenderType emissiveSolidType() {
        return PrismaticRenderTypes.additiveGlow(PrismaticShaders.STAR_GLOW_TEXTURE);
    }

    public static int rainbowRgb(float phase) {
        float wrapped = phase - (float) Math.floor(phase);
        float scaled = wrapped * COSMIC_STOPS.length;
        int i0 = ((int) Math.floor(scaled)) % COSMIC_STOPS.length;
        int i1 = (i0 + 1) % COSMIC_STOPS.length;
        float t = scaled - (float) Math.floor(scaled);
        t = t * t * (3.0F - 2.0F * t);
        int c0 = COSMIC_STOPS[i0], c1 = COSMIC_STOPS[i1];
        int r = (int) (((c0 >> 16) & 0xFF) * (1.0F - t) + ((c1 >> 16) & 0xFF) * t);
        int g = (int) (((c0 >> 8) & 0xFF) * (1.0F - t) + ((c1 >> 8) & 0xFF) * t);
        int b = (int) ((c0 & 0xFF) * (1.0F - t) + (c1 & 0xFF) * t);
        return (r << 16) | (g << 8) | b;
    }

    public static void renderTerrainConformingDisk(Level level, Vec3 worldOrigin, PoseStack poseStack,
                                                   MultiBufferSource buffer, float radius, int rgb, float alpha,
                                                   boolean useAfterburnShader) {
        boolean custom = useAfterburnShader
                ? PrismaticShaders.shouldUseCustomAfterburnShader()
                : PrismaticShaders.shouldUseCustomShader();
        RenderType rt = useAfterburnShader
                ? PrismaticShaders.getAfterburnRenderType()
                : PrismaticShaders.getRiftRenderType();
        VertexConsumer vc = buffer.getBuffer(rt);
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();

        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        int baseX = (int) Math.floor(worldOrigin.x);
        int baseY = (int) Math.floor(worldOrigin.y);
        int baseZ = (int) Math.floor(worldOrigin.z);
        int radI = Math.min(18, (int) Math.ceil(radius));
        float invDiam = 1.0F / (radius * 2.0F);
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();

        // Every exposed face of every box in each block's outline shape inside the burn's sphere gets the
        // scorch, projected flat onto that face's own plane. Fences, walls, slabs, stairs, panes and modelled
        // blocks get it on their real posts, rails and steps, never on a full-cube slab around them.
        // Side faces fade out with height, so tall or stacked blocks never show a hard edge.
        int radY = Math.min(8, radI);
        float reach = radius + 0.85F;
        float off = 0.032F;
        float distFade = radius * 0.6F + 1.5F;
        for (int dx = -radI; dx <= radI; dx++) {
            for (int dz = -radI; dz <= radI; dz++) {
                for (int dy = radY; dy >= -radY; dy--) {
                    int bx = baseX + dx, by = baseY + dy, bz = baseZ + dz;
                    float cx = (bx + 0.5F) - (float) worldOrigin.x;
                    float cy = (by + 0.5F) - (float) worldOrigin.y;
                    float cz = (bz + 0.5F) - (float) worldOrigin.z;
                    if (cx * cx + cy * cy * 1.4F + cz * cz > reach * reach) continue;
                    mpos.set(bx, by, bz);
                    BlockState state = level.getBlockState(mpos);
                    if (state.isAir() || !state.blocksMotion()) continue;

                    VoxelShape shape = state.getShape(level, mpos);
                    if (shape.isEmpty()) continue;
                    List<AABB> boxes = shape.toAabbs();
                    // very busy modelled shapes keep only their top faces
                    boolean sides = boxes.size() <= 12;
                    float ox = (float) (bx - worldOrigin.x), oy = (float) (by - worldOrigin.y), oz = (float) (bz - worldOrigin.z);
                    for (AABB box : boxes) {
                        float x0 = ox + (float) box.minX, x1 = ox + (float) box.maxX;
                        float z0 = oz + (float) box.minZ, z1 = oz + (float) box.maxZ;
                        float yTop = oy + (float) box.maxY, yBot = oy + (float) box.minY;

                        boolean topCovered = false;
                        if (box.maxY >= 0.999) {
                            above.set(bx, by + 1, bz);
                            topCovered = level.getBlockState(above).isSolidRender(level, above);
                        }
                        if (!topCovered) {
                            // floor: UV from x/z, fades with height away from the burn's centre
                            int af = scaleAlpha(a, 1.0F - Math.abs(yTop) / distFade);
                            if (af > 0) {
                                float y = yTop + off;
                                float u0 = (x0 + radius) * invDiam, u1 = (x1 + radius) * invDiam;
                                float v0 = (z0 + radius) * invDiam, v1 = (z1 + radius) * invDiam;
                                emitShaderQuadVertex(vc, mat, pose, x0, y, z0, u0, v0, r, g, b, af, custom);
                                emitShaderQuadVertex(vc, mat, pose, x0, y, z1, u0, v1, r, g, b, af, custom);
                                emitShaderQuadVertex(vc, mat, pose, x1, y, z1, u1, v1, r, g, b, af, custom);
                                emitShaderQuadVertex(vc, mat, pose, x1, y, z0, u1, v0, r, g, b, af, custom);
                            }
                        }
                        if (!sides) continue;
                        float vt = (yTop + radius) * invDiam, vb = (yBot + radius) * invDiam;
                        float ht = heightFade(yTop), hb = heightFade(yBot);
                        if (ht <= 0.0F && hb <= 0.0F) continue;
                        // north / south faces: UV from x and y, fade by distance in z and by height
                        for (int side = -1; side <= 1; side += 2) {
                            boolean onEdge = side < 0 ? box.minZ <= 0.001 : box.maxZ >= 0.999;
                            if (onEdge) {
                                neighbor.set(bx, by, bz + side);
                                if (level.getBlockState(neighbor).isSolidRender(level, neighbor)) continue;
                            }
                            float zf = side < 0 ? z0 - off : z1 + off;
                            if (zf * side > 0.5F) continue; // only faces that look toward the burn
                            float df = 1.0F - Math.abs(zf) / distFade;
                            int at = scaleAlpha(a, df * ht), ab = scaleAlpha(a, df * hb);
                            if (at <= 0 && ab <= 0) continue;
                            float u0 = (x0 + radius) * invDiam, u1 = (x1 + radius) * invDiam;
                            float xa = side < 0 ? x0 : x1, xb = side < 0 ? x1 : x0, ua = side < 0 ? u0 : u1, ub = side < 0 ? u1 : u0;
                            emitShaderQuadVertex(vc, mat, pose, xa, yTop, zf, ua, vt, r, g, b, at, custom);
                            emitShaderQuadVertex(vc, mat, pose, xb, yTop, zf, ub, vt, r, g, b, at, custom);
                            emitShaderQuadVertex(vc, mat, pose, xb, yBot, zf, ub, vb, r, g, b, ab, custom);
                            emitShaderQuadVertex(vc, mat, pose, xa, yBot, zf, ua, vb, r, g, b, ab, custom);
                        }
                        // west / east faces: UV from z and y, fade by distance in x and by height
                        for (int side = -1; side <= 1; side += 2) {
                            boolean onEdge = side < 0 ? box.minX <= 0.001 : box.maxX >= 0.999;
                            if (onEdge) {
                                neighbor.set(bx + side, by, bz);
                                if (level.getBlockState(neighbor).isSolidRender(level, neighbor)) continue;
                            }
                            float xf = side < 0 ? x0 - off : x1 + off;
                            if (xf * side > 0.5F) continue;
                            float df = 1.0F - Math.abs(xf) / distFade;
                            int at = scaleAlpha(a, df * ht), ab = scaleAlpha(a, df * hb);
                            if (at <= 0 && ab <= 0) continue;
                            float u0 = (z0 + radius) * invDiam, u1 = (z1 + radius) * invDiam;
                            float za = side < 0 ? z1 : z0, zb = side < 0 ? z0 : z1, ua = side < 0 ? u1 : u0, ub = side < 0 ? u0 : u1;
                            emitShaderQuadVertex(vc, mat, pose, xf, yTop, za, ua, vt, r, g, b, at, custom);
                            emitShaderQuadVertex(vc, mat, pose, xf, yTop, zb, ub, vt, r, g, b, at, custom);
                            emitShaderQuadVertex(vc, mat, pose, xf, yBot, zb, ub, vb, r, g, b, ab, custom);
                            emitShaderQuadVertex(vc, mat, pose, xf, yBot, za, ua, vb, r, g, b, ab, custom);
                        }
                    }
                }
            }
        }
    }

    /** Side glow fades out over about a block and a quarter above or below the burn plane. */
    private static float heightFade(float y) {
        float f = 1.0F - Math.abs(y) / 1.25F;
        return f <= 0.0F ? 0.0F : f * f * (3.0F - 2.0F * f);
    }

    private static int scaleAlpha(int a, float f) {
        return f <= 0.0F ? 0 : (int) (a * Math.min(1.0F, f));
    }

    /**
     * Sculpted 3D Double-Edged Spectral Sword aligned along +Z (tip at +1.85, pommel at -1.05).
     * Features beveled diamond-cross-section blade, bright inner fuller spine, swept winged crossguard, grip, and pommel.
     */
    public static void renderSculptedSword(PoseStack poseStack, MultiBufferSource buffer, int bladeRgb, int guardRgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.PLASMA_BEAM_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int br = (bladeRgb >> 16) & 0xFF, bg = (bladeRgb >> 8) & 0xFF, bb = bladeRgb & 0xFF;
        int gr = (guardRgb >> 16) & 0xFF, gg = (guardRgb >> 8) & 0xFF, gb = guardRgb & 0xFF;
        int a = clampAlpha(alpha);
        float vScroll = -scrollTime() * 2.4F;

        // 1. Main Double-Edged Beveled Blade (from z=-0.35 to z=+1.40, then tapering to razor tip at +1.95)
        float wBase = 0.16F, wMid = 0.12F, th = 0.045F;
        // 4 beveled faces of shaft (top-right, top-left, bot-right, bot-left)
        emitQuadUv(vc, mat, pose, 0, th, -0.35F, wBase, 0, -0.35F, wMid, 0, 1.40F, 0, th * 0.7F, 1.40F, 0.5F, vScroll, 1.0F, vScroll + 1.8F, br, bg, bb, a);
        emitQuadUv(vc, mat, pose, 0, th, -0.35F, -wBase, 0, -0.35F, -wMid, 0, 1.40F, 0, th * 0.7F, 1.40F, 0.5F, vScroll, 0.0F, vScroll + 1.8F, br, bg, bb, a);
        emitQuadUv(vc, mat, pose, 0, -th, -0.35F, wBase, 0, -0.35F, wMid, 0, 1.40F, 0, -th * 0.7F, 1.40F, 0.5F, vScroll, 1.0F, vScroll + 1.8F, br, bg, bb, a);
        emitQuadUv(vc, mat, pose, 0, -th, -0.35F, -wBase, 0, -0.35F, -wMid, 0, 1.40F, 0, -th * 0.7F, 1.40F, 0.5F, vScroll, 0.0F, vScroll + 1.8F, br, bg, bb, a);

        // Razor Tip (z=1.40 -> z=1.95)
        emitQuadUv(vc, mat, pose, 0, th * 0.7F, 1.40F, wMid, 0, 1.40F, 0, 0, 1.95F, 0, 0, 1.95F, 0.5F, 0, 1, 1, 255, 255, 255, a);
        emitQuadUv(vc, mat, pose, 0, th * 0.7F, 1.40F, -wMid, 0, 1.40F, 0, 0, 1.95F, 0, 0, 1.95F, 0.5F, 0, 0, 1, 255, 255, 255, a);
        emitQuadUv(vc, mat, pose, 0, -th * 0.7F, 1.40F, wMid, 0, 1.40F, 0, 0, 1.95F, 0, 0, 1.95F, 0.5F, 0, 1, 1, 255, 255, 255, a);
        emitQuadUv(vc, mat, pose, 0, -th * 0.7F, 1.40F, -wMid, 0, 1.40F, 0, 0, 1.95F, 0, 0, 1.95F, 0.5F, 0, 0, 1, 255, 255, 255, a);

        // White-hot inner fuller core ridge
        emitQuadUv(vc, mat, pose, -0.035F, 0, -0.30F, 0.035F, 0, -0.30F, 0.015F, 0, 1.72F, -0.015F, 0, 1.72F, 0.35F, 0, 0.65F, 1, 255, 255, 255, a);

        // 2. Swept Winged Astral Gold Crossguard (curving slightly forward toward +Z)
        float gw = 0.52F, gz = -0.35F, gTipZ = -0.18F;
        emitQuadUv(vc, mat, pose, 0, 0.08F, gz, gw, 0.02F, gTipZ, gw, -0.02F, gTipZ, 0, -0.08F, gz, 0, 0, 1, 1, gr, gg, gb, a);
        emitQuadUv(vc, mat, pose, 0, 0.08F, gz, -gw, 0.02F, gTipZ, -gw, -0.02F, gTipZ, 0, -0.08F, gz, 0, 0, 1, 1, gr, gg, gb, a);
        emitQuadUv(vc, mat, pose, 0, 0.08F, gz, gw, 0.02F, gTipZ, 0, 0, gz - 0.14F, 0, 0, gz - 0.14F, 0, 0, 1, 1, gr, gg, gb, a);
        emitQuadUv(vc, mat, pose, 0, 0.08F, gz, -gw, 0.02F, gTipZ, 0, 0, gz - 0.14F, 0, 0, gz - 0.14F, 0, 0, 1, 1, gr, gg, gb, a);

        // 3. Hilt Grip & Pommel Gem
        emitQuadUv(vc, mat, pose, -0.045F, 0, -0.40F, 0.045F, 0, -0.40F, 0.035F, 0, -0.95F, -0.035F, 0, -0.95F, 0.2F, 0, 0.8F, 1, 168, 68, 255, a);
        emitQuadUv(vc, mat, pose, 0, -0.045F, -0.40F, 0, 0.045F, -0.40F, 0, 0.035F, -0.95F, 0, -0.035F, -0.95F, 0.2F, 0, 0.8F, 1, 168, 68, 255, a);
    }

    /**
     * Sculpted 3D Dimensional Rift Lance aligned along +Z (forked twin plasma prongs + fluted shaft).
     */
    public static void renderSculptedSpear(PoseStack poseStack, MultiBufferSource buffer, int primaryRgb, int accentRgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.PLASMA_BEAM_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int pr = (primaryRgb >> 16) & 0xFF, pg = (primaryRgb >> 8) & 0xFF, pb = primaryRgb & 0xFF;
        int ar = (accentRgb >> 16) & 0xFF, ag = (accentRgb >> 8) & 0xFF, ab = accentRgb & 0xFF;
        int a = clampAlpha(alpha);
        float vScroll = -scrollTime() * 3.5F;

        // Long fluted glowing shaft (-1.6 -> +0.8)
        int sides = 6;
        for (int i = 0; i < sides; i++) {
            double a0 = (i * Math.PI * 2.0) / sides, a1 = ((i + 1) * Math.PI * 2.0) / sides;
            float x0 = (float) Math.cos(a0) * 0.055F, y0 = (float) Math.sin(a0) * 0.055F;
            float x1 = (float) Math.cos(a1) * 0.055F, y1 = (float) Math.sin(a1) * 0.055F;
            emitQuadUv(vc, mat, pose, x0, y0, -1.6F, x1, y1, -1.6F, x1, y1, 0.8F, x0, y0, 0.8F, 0.2F, vScroll, 0.8F, vScroll + 2.0F, pr, pg, pb, a);
        }
        // Twin swept outer fork-blades (left & right curving forward to +2.35!)
        for (int s : new int[]{-1, 1}) {
            emitQuadUv(vc, mat, pose, s * 0.08F, 0, 0.35F, s * 0.38F, 0, 0.85F, s * 0.14F, 0, 2.05F, s * 0.04F, 0, 1.35F, 0, 0, 1, 1, ar, ag, ab, a);
            emitQuadUv(vc, mat, pose, s * 0.08F, 0.06F, 0.35F, s * 0.38F, 0, 0.85F, s * 0.14F, 0, 2.05F, s * 0.04F, 0.04F, 1.35F, 0, 0, 1, 1, 255, 255, 255, a);
        }
        // Central needle spire tip (+0.75 -> +2.45)
        emitQuadUv(vc, mat, pose, -0.09F, 0, 0.75F, 0.09F, 0, 0.75F, 0, 0, 2.45F, 0, 0, 2.45F, 0.25F, 0, 0.75F, 1, 255, 255, 255, a);
        emitQuadUv(vc, mat, pose, 0, -0.09F, 0.75F, 0, 0.09F, 0.75F, 0, 0, 2.45F, 0, 0, 2.45F, 0.25F, 0, 0.75F, 1, 255, 255, 255, a);
    }

    /**
     * Faceted 6-sided Cut-Glass Hexagonal Prism Pillar with directional facet shading & pyramidal tips.
     */
    public static void renderHexPrism(PoseStack poseStack, MultiBufferSource buffer, float radius, float halfHeight, int rgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.IRIDESCENT_TENDRILS_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        float tipH = halfHeight + radius * 1.45F;
        int sides = 6;
        for (int i = 0; i < sides; i++) {
            double a0 = (i * Math.PI * 2.0) / sides, a1 = ((i + 1) * Math.PI * 2.0) / sides;
            float x0 = (float) Math.cos(a0) * radius, z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius, z1 = (float) Math.sin(a1) * radius;
            // Alternate facet brightness so individual glass facets catch light crisply!
            float shade = (i % 2 == 0) ? 1.0F : 0.72F;
            int fr = (int) (r * shade), fg = (int) (g * shade), fb = (int) (b * shade);
            float u0 = (float) i / sides, u1 = (float) (i + 1) / sides;

            emitQuadUv(vc, mat, pose, x0, -halfHeight, z0, x1, -halfHeight, z1, x1, halfHeight, z1, x0, halfHeight, z0, u0, 0.15F, u1, 0.85F, fr, fg, fb, a);
            emitQuadUv(vc, mat, pose, x0, halfHeight, z0, x1, halfHeight, z1, 0, tipH, 0, 0, tipH, 0, u0, 0.85F, u1, 1.0F, 255, 255, 255, a);
            emitQuadUv(vc, mat, pose, x1, -halfHeight, z1, x0, -halfHeight, z0, 0, -tipH, 0, 0, -tipH, 0, u0, 0.0F, u1, 0.15F, fr, fg, fb, a);
        }
    }

    /**
     * Smooth 3D Geodesic Energy Sphere / Expanding Shockwave Dome.
     */
    public static void renderGeodesicSphere(PoseStack poseStack, MultiBufferSource buffer, float radius, int stacks, int slices, int rgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.PLASMA_BEAM_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        float vScroll = -scrollTime() * 1.6F;

        for (int i = 0; i < stacks; i++) {
            float phi0 = (float) (-Math.PI * 0.5 + (i * Math.PI) / stacks);
            float phi1 = (float) (-Math.PI * 0.5 + ((i + 1) * Math.PI) / stacks);
            float y0 = (float) Math.sin(phi0) * radius, rr0 = (float) Math.cos(phi0) * radius;
            float y1 = (float) Math.sin(phi1) * radius, rr1 = (float) Math.cos(phi1) * radius;
            float v0 = vScroll + (float) i / stacks, v1 = vScroll + (float) (i + 1) / stacks;

            for (int j = 0; j < slices; j++) {
                float th0 = (float) (j * Math.PI * 2.0 / slices);
                float th1 = (float) ((j + 1) * Math.PI * 2.0 / slices);
                float u0 = (float) j / slices, u1 = (float) (j + 1) / slices;
                emitQuadUv(vc, mat, pose,
                        (float) Math.cos(th0) * rr0, y0, (float) Math.sin(th0) * rr0,
                        (float) Math.cos(th1) * rr0, y0, (float) Math.sin(th1) * rr0,
                        (float) Math.cos(th1) * rr1, y1, (float) Math.sin(th1) * rr1,
                        (float) Math.cos(th0) * rr1, y1, (float) Math.sin(th0) * rr1,
                        u0, v0, u1, v1, r, g, b, a);
            }
        }
    }

    public static void renderAfterburnDisk(PoseStack poseStack, MultiBufferSource buffer, float radius, int rgb, float alpha) {
        boolean custom = PrismaticShaders.shouldUseCustomAfterburnShader();
        VertexConsumer vc = buffer.getBuffer(PrismaticShaders.getAfterburnRenderType());
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        emitShaderQuadVertex(vc, mat, pose, -radius, 0, -radius, 0.0F, 0.0F, r, g, b, a, custom);
        emitShaderQuadVertex(vc, mat, pose, radius, 0, -radius, 1.0F, 0.0F, r, g, b, a, custom);
        emitShaderQuadVertex(vc, mat, pose, radius, 0, radius, 1.0F, 1.0F, r, g, b, a, custom);
        emitShaderQuadVertex(vc, mat, pose, -radius, 0, radius, 0.0F, 1.0F, r, g, b, a, custom);
    }

    public static void renderOctahedron(PoseStack poseStack, MultiBufferSource buffer, float rx, float ry, float rz, int rgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.STAR_GLOW_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);

        float[][] top = {
                {0, ry, 0}, {rx, 0, 0}, {0, 0, rz},
                {0, ry, 0}, {0, 0, rz}, {-rx, 0, 0},
                {0, ry, 0}, {-rx, 0, 0}, {0, 0, -rz},
                {0, ry, 0}, {0, 0, -rz}, {rx, 0, 0}
        };
        float[][] bot = {
                {0, -ry, 0}, {0, 0, rz}, {rx, 0, 0},
                {0, -ry, 0}, {-rx, 0, 0}, {0, 0, rz},
                {0, -ry, 0}, {0, 0, -rz}, {-rx, 0, 0},
                {0, -ry, 0}, {rx, 0, 0}, {0, 0, -rz}
        };
        for (int i = 0; i < 12; i += 3) {
            emitQuadUv(vc, mat, pose, top[i][0], top[i][1], top[i][2], top[i+1][0], top[i+1][1], top[i+1][2], top[i+2][0], top[i+2][1], top[i+2][2], top[i+2][0], top[i+2][1], top[i+2][2], 0.25F, 0.25F, 0.75F, 0.75F, r, g, b, a);
            emitQuadUv(vc, mat, pose, bot[i][0], bot[i][1], bot[i][2], bot[i+1][0], bot[i+1][1], bot[i+1][2], bot[i+2][0], bot[i+2][1], bot[i+2][2], bot[i+2][0], bot[i+2][1], bot[i+2][2], 0.25F, 0.25F, 0.75F, 0.75F, r, g, b, a);
        }
        float hr = Math.max(rx, Math.max(ry, rz)) * 1.75F;
        emitQuadUv(vc, mat, pose, -hr, -hr, 0, hr, -hr, 0, hr, hr, 0, -hr, hr, 0, 0, 0, 1, 1, r, g, b, clampAlpha(alpha * 0.65F));
        emitQuadUv(vc, mat, pose, 0, -hr, -hr, 0, -hr, hr, 0, hr, hr, 0, hr, -hr, 0, 0, 1, 1, r, g, b, clampAlpha(alpha * 0.65F));
    }

    public static void renderFang(PoseStack poseStack, MultiBufferSource buffer, float height, float baseRadius, int rgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.IRIDESCENT_TENDRILS_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        int sides = 5;
        float tipCurveZ = height * 0.28F;
        for (int i = 0; i < sides; i++) {
            double a0 = (i * Math.PI * 2.0) / sides, a1 = ((i + 1) * Math.PI * 2.0) / sides;
            float x0 = (float) Math.cos(a0) * baseRadius, z0 = (float) Math.sin(a0) * baseRadius;
            float x1 = (float) Math.cos(a1) * baseRadius, z1 = (float) Math.sin(a1) * baseRadius;
            float mx0 = x0 * 0.45F, mz0 = z0 * 0.45F + tipCurveZ * 0.35F;
            float mx1 = x1 * 0.45F, mz1 = z1 * 0.45F + tipCurveZ * 0.35F;
            float u0 = (float) i / sides, u1 = (float) (i + 1) / sides;
            emitQuadUv(vc, mat, pose, x0, 0, z0, x1, 0, z1, mx1, height * 0.55F, mz1, mx0, height * 0.55F, mz0, u0, 0, u1, 0.5F, r, g, b, a);
            emitQuadUv(vc, mat, pose, mx0, height * 0.55F, mz0, mx1, height * 0.55F, mz1, 0, height, tipCurveZ, 0, height, tipCurveZ, u0, 0.5F, u1, 1.0F, 255, 255, 255, a);
        }
    }

    public static void renderCrescentArc(PoseStack poseStack, MultiBufferSource buffer, float radius, float arcWidth, float thickness, float sweepDeg, int rgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.PLASMA_BEAM_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        float vScroll = -scrollTime() * 5.0F;
        int segs = 22;
        float startRad = (float) Math.toRadians(-sweepDeg * 0.5F);
        float endRad = (float) Math.toRadians(sweepDeg * 0.5F);

        for (int i = 0; i < segs; i++) {
            float t0 = (float) i / segs, t1 = (float) (i + 1) / segs;
            float ang0 = startRad + (endRad - startRad) * t0;
            float ang1 = startRad + (endRad - startRad) * t1;
            float env0 = (float) Math.sin(t0 * Math.PI), env1 = (float) Math.sin(t1 * Math.PI);
            float outer0 = radius + arcWidth * 0.5F * env0, inner0 = radius - arcWidth * 0.5F * env0;
            float outer1 = radius + arcWidth * 0.5F * env1, inner1 = radius - arcWidth * 0.5F * env1;
            float h0 = thickness * env0, h1 = thickness * env1;
            float c0 = (float) Math.cos(ang0), s0 = (float) Math.sin(ang0);
            float c1 = (float) Math.cos(ang1), s1 = (float) Math.sin(ang1);
            int aMid = clampAlpha(alpha * Math.max(env0, env1));

            emitQuadUv(vc, mat, pose, inner0 * c0, h0 * 0.2F, inner0 * s0, outer0 * c0, 0, outer0 * s0, outer1 * c1, 0, outer1 * s1, inner1 * c1, h1 * 0.2F, inner1 * s1, 0, vScroll + t0 * 2.0F, 1, vScroll + t1 * 2.0F, r, g, b, aMid);
            emitQuadUv(vc, mat, pose, radius * c0, h0, radius * s0, outer0 * c0, 0, outer0 * s0, outer1 * c1, 0, outer1 * s1, radius * c1, h1, radius * s1, 0.25F, vScroll + t0 * 2.0F, 0.75F, vScroll + t1 * 2.0F, 255, 255, 255, aMid);
            emitQuadUv(vc, mat, pose, radius * c0, -h0, radius * s0, outer0 * c0, 0, outer0 * s0, outer1 * c1, 0, outer1 * s1, radius * c1, -h1, radius * s1, 0.25F, vScroll + t0 * 2.0F, 0.75F, vScroll + t1 * 2.0F, r, g, b, aMid);
        }
    }

    public static void renderVolumetricBeam(PoseStack poseStack, MultiBufferSource buffer, float length, float halfWidth, int rgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.PLASMA_BEAM_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        float vScroll = -scrollTime() * 3.8F;
        float vEnd = vScroll + Math.max(1.0F, length * 0.35F);
        emitQuadUv(vc, mat, pose, -halfWidth, 0, 0, halfWidth, 0, 0, halfWidth, 0, length, -halfWidth, 0, length, 0, vScroll, 1, vEnd, r, g, b, a);
        emitQuadUv(vc, mat, pose, 0, -halfWidth, 0, 0, halfWidth, 0, 0, halfWidth, length, 0, -halfWidth, length, 0, vScroll, 1, vEnd, r, g, b, a);
    }

    /** The glow ring, drawn as the pixel-art glow ring layers at the glow_ring texture's size. */
    public static void renderRing(PoseStack poseStack, MultiBufferSource buffer, float innerR, float outerR, int segments, int rgb, float alpha) {
        com.oculifelis.prismaticanomaly.client.circle.SpellRingFx.glowRing(poseStack, buffer, Math.max(outerR, innerR + 0.1F), rgb, alpha);
    }

    /** The ring square with any ring texture, added on top. The glow ring texture is drawn as the pixel-art glow ring instead. */
    public static void renderRing(PoseStack poseStack, MultiBufferSource buffer, net.minecraft.resources.ResourceLocation texture,
                                  float innerR, float outerR, int rgb, float alpha) {
        if (PrismaticShaders.GLOW_RING_TEXTURE.equals(texture)) {
            renderRing(poseStack, buffer, innerR, outerR, 0, rgb, alpha);
            return;
        }
        renderRing(poseStack, buffer, PrismaticRenderTypes.additiveGlow(texture), innerR, outerR, rgb, alpha);
    }

    static void renderRing(PoseStack poseStack, MultiBufferSource buffer, RenderType type,
                           float innerR, float outerR, int rgb, float alpha) {
        if (type == PrismaticRenderTypes.softAdditiveGlow(PrismaticShaders.GLOW_RING_TEXTURE)
                || type == PrismaticRenderTypes.additiveGlow(PrismaticShaders.GLOW_RING_TEXTURE)) {
            renderRing(poseStack, buffer, innerR, outerR, 0, rgb, alpha);
            return;
        }
        VertexConsumer vc = buffer.getBuffer(type);
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        float rad = Math.max(outerR, innerR + 0.1F);
        emitQuadUv(vc, mat, pose, -rad, 0, -rad, rad, 0, -rad, rad, 0, rad, -rad, 0, rad, 0, 0, 1, 1, r, g, b, a);
    }

    /** A soft glow square in the pose's XY plane; rotate the pose to face the camera first. */
    public static void renderGlowBillboard(PoseStack poseStack, MultiBufferSource buffer, float radius, int rgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.softAdditiveGlow(PrismaticShaders.STAR_GLOW_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        emitQuadUv(vc, mat, pose, -radius, -radius, 0, radius, -radius, 0, radius, radius, 0, -radius, radius, 0, 0, 0, 1, 1, r, g, b, a);
    }

    public static void renderRibbonTrail(PoseStack poseStack, MultiBufferSource buffer, List<Vec3> trail, Vec3 entityPos, float maxHalfWidth, int rgb, float maxAlpha) {
        renderRibbonTrail(poseStack, buffer, trail, entityPos, maxHalfWidth, maxHalfWidth * 1.4F, rgb, maxAlpha);
    }

    public static void renderRibbonTrail(PoseStack poseStack, MultiBufferSource buffer, List<Vec3> trail, Vec3 entityPos,
                                         float maxHalfWidth, float maxHalfHeight, int rgb, float maxAlpha) {
        if (trail.size() < 2) return;
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.PLASMA_BEAM_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        float vScroll = -scrollTime() * 4.5F;

        int n = trail.size();
        for (int i = 0; i < n - 1; i++) {
            float t0 = (float) i / (n - 1), t1 = (float) (i + 1) / (n - 1);
            float w0 = maxHalfWidth * t0 * 1.4F, w1 = maxHalfWidth * t1 * 1.4F;
            float h0 = maxHalfHeight * t0, h1 = maxHalfHeight * t1;
            int a = clampAlpha(maxAlpha * t0);
            Vec3 p0 = trail.get(i).subtract(entityPos), p1 = trail.get(i + 1).subtract(entityPos);
            float v0 = vScroll + t0 * 2.0F, v1 = vScroll + t1 * 2.0F;
            emitQuadUv(vc, mat, pose, (float) p0.x, (float) p0.y - h0, (float) p0.z, (float) p0.x, (float) p0.y + h0, (float) p0.z, (float) p1.x, (float) p1.y + h1, (float) p1.z, (float) p1.x, (float) p1.y - h1, (float) p1.z, 0, v0, 1, v1, r, g, b, a);
            emitQuadUv(vc, mat, pose, (float) p0.x - w0, (float) p0.y, (float) p0.z, (float) p0.x + w0, (float) p0.y, (float) p0.z, (float) p1.x + w1, (float) p1.y, (float) p1.z, (float) p1.x - w1, (float) p1.y, (float) p1.z, 0, v0, 1, v1, r, g, b, a);
        }
    }

    public static void renderTentacle(PoseStack poseStack, MultiBufferSource buffer, float height, float baseRadius, float curlPhase, int rgb, float alpha) {
        Vec3 p0 = Vec3.ZERO;
        Vec3 p1 = new Vec3(Math.sin(curlPhase) * 0.45, height * 0.35, Math.cos(curlPhase) * 0.45);
        Vec3 p2 = new Vec3(-Math.cos(curlPhase * 1.1) * 0.85, height * 0.72, Math.sin(curlPhase * 0.9) * 0.85);
        Vec3 p3 = new Vec3(Math.sin(curlPhase * 1.3) * 1.05, height, Math.cos(curlPhase * 1.2) * 1.05);
        renderModeledTentacleBezier(poseStack, buffer, p0, p1, p2, p3, baseRadius, baseRadius * 0.10F, curlPhase * 2.5F, (rgb & 0xFF) / 255.0F, LightTexture.FULL_BRIGHT);
    }

    public static void renderIridescentWhip(PoseStack poseStack, MultiBufferSource buffer,
                                            float length, float baseRadius, float whipTime, float hueOffset, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.IRIDESCENT_TENDRILS_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        float vScroll = -scrollTime() * 4.2F;
        int segments = 16, sides = 6;
        Vector3f[] centers = new Vector3f[segments + 1];
        float[] radii = new float[segments + 1];
        for (int i = 0; i <= segments; i++) {
            float t = (float) i / segments;
            float z = length * t;
            float waveEnv = (0.28F + 1.35F * t) * (float) Math.sin(t * Math.PI * 0.94F);
            float coilAng = whipTime * 0.45F - t * 8.5F + hueOffset * 6.28318F;
            float x = (float) Math.sin(coilAng) * waveEnv + (float) Math.cos(whipTime * 0.22F + t * 3.5F) * 0.45F * t;
            float y = (float) Math.cos(coilAng * 0.92F) * waveEnv * 0.9F + (float) Math.sin(whipTime * 0.27F - t * 4.0F) * 0.35F * t;
            float pulse = 1.0F + 0.28F * (float) Math.sin(t * 16.0F - whipTime * 0.65F);
            centers[i] = new Vector3f(x, y, z);
            radii[i] = baseRadius * (1.0F - t * 0.88F) * pulse;
        }
        renderTubeFromSpine(vc, mat, pose, centers, radii, sides, vScroll, 0xFFFFFF, true, hueOffset - whipTime * 0.045F, alpha);
    }

    private static void renderTubeFromSpine(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                                            Vector3f[] centers, float[] radii, int sides, float vScroll,
                                            int fixedRgb, boolean rainbow, float hueBase, float alpha) {
        int segs = centers.length - 1;
        Vector3f[][] rings = new Vector3f[segs + 1][sides];
        for (int i = 0; i <= segs; i++) {
            Vector3f tangent = new Vector3f();
            if (i == 0) centers[1].sub(centers[0], tangent);
            else if (i == segs) centers[segs].sub(centers[segs - 1], tangent);
            else centers[i + 1].sub(centers[i - 1], tangent);
            if (tangent.lengthSquared() < 1e-6F) tangent.set(0, 1, 0);
            tangent.normalize();
            Vector3f ref = Math.abs(tangent.y) < 0.9F ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
            Vector3f normal = new Vector3f();
            tangent.cross(ref, normal).normalize();
            Vector3f binormal = new Vector3f();
            tangent.cross(normal, binormal).normalize();
            float rad = radii[i];
            for (int s = 0; s < sides; s++) {
                double ang = (s * Math.PI * 2.0) / sides;
                float ca = (float) Math.cos(ang) * rad, sa = (float) Math.sin(ang) * rad;
                rings[i][s] = new Vector3f(centers[i].x + normal.x * ca + binormal.x * sa, centers[i].y + normal.y * ca + binormal.y * sa, centers[i].z + normal.z * ca + binormal.z * sa);
            }
        }
        for (int i = 0; i < segs; i++) {
            float t0 = (float) i / segs, t1 = (float) (i + 1) / segs;
            int rgb = rainbow ? rainbowRgb(hueBase + t0 * 1.25F) : fixedRgb;
            int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
            int a = clampAlpha(alpha * (1.0F - t0 * 0.22F));
            float v0 = vScroll + t0 * 3.5F, v1 = vScroll + t1 * 3.5F;
            for (int s = 0; s < sides; s++) {
                int sn = (s + 1) % sides;
                float u0 = (float) s / sides, u1 = (float) (s + 1) / sides;
                Vector3f p00 = rings[i][s], p01 = rings[i][sn], p11 = rings[i + 1][sn], p10 = rings[i + 1][s];
                emitQuadUv(vc, mat, pose, p00.x, p00.y, p00.z, p01.x, p01.y, p01.z, p11.x, p11.y, p11.z, p10.x, p10.y, p10.z, u0, v0, u1, v1, r, g, b, a);
            }
        }
    }

    public static void renderShaderCylinder(PoseStack poseStack, MultiBufferSource buffer, float height, float radius, int rgb, float alpha, float spinDeg) {
        boolean custom = PrismaticShaders.shouldUseCustomBeamShader();
        VertexConsumer vc = buffer.getBuffer(PrismaticShaders.getBeamRenderType());
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        float vScroll = custom ? 0.0F : (-scrollTime() * 4.0F);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(spinDeg));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int sides = 12;
        for (int i = 0; i < sides; i++) {
            double a0 = (i * Math.PI * 2.0) / sides, a1 = ((i + 1) * Math.PI * 2.0) / sides;
            float x0 = (float) Math.cos(a0) * radius, z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius, z1 = (float) Math.sin(a1) * radius;
            float u0 = (float) i / sides, u1 = (float) (i + 1) / sides;
            emitShaderQuadVertex(vc, mat, pose, x0, 0, z0, u0, vScroll, r, g, b, a, custom);
            emitShaderQuadVertex(vc, mat, pose, x1, 0, z1, u1, vScroll, r, g, b, a, custom);
            emitShaderQuadVertex(vc, mat, pose, x1, height, z1, u1, vScroll + 3.5F, r, g, b, a, custom);
            emitShaderQuadVertex(vc, mat, pose, x0, height, z0, u0, vScroll + 3.5F, r, g, b, a, custom);
        }
        poseStack.popPose();
    }

    public static void renderSingularityDisk(PoseStack poseStack, MultiBufferSource buffer, float radius, int rgb, float alpha) {
        boolean custom = PrismaticShaders.shouldUseCustomSingularityShader();
        VertexConsumer vc = buffer.getBuffer(PrismaticShaders.getSingularityRenderType());
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        emitShaderQuadVertex(vc, mat, pose, -radius, 0, -radius, 0.0F, 0.0F, r, g, b, a, custom);
        emitShaderQuadVertex(vc, mat, pose, radius, 0, -radius, 1.0F, 0.0F, r, g, b, a, custom);
        emitShaderQuadVertex(vc, mat, pose, radius, 0, radius, 1.0F, 1.0F, r, g, b, a, custom);
        emitShaderQuadVertex(vc, mat, pose, -radius, 0, radius, 0.0F, 1.0F, r, g, b, a, custom);
    }

    public static void renderLightningBolt(PoseStack poseStack, MultiBufferSource buffer,
                                           float x0, float y0, float z0, float x1, float y1, float z1,
                                           int segments, float jitter, float width, int seed, int rgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.LIGHTNING_ARC_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        float w = width * 2.1F;

        float px = x0, py = y0, pz = z0;
        for (int i = 1; i <= segments; i++) {
            float t = (float) i / segments;
            float nx = x0 + (x1 - x0) * t, ny = y0 + (y1 - y0) * t, nz = z0 + (z1 - z0) * t;
            if (i < segments) {
                float s1 = (float) Math.sin(seed * 12.9898 + i * 78.233);
                float s2 = (float) Math.cos(seed * 39.3468 + i * 11.135);
                float s3 = (float) Math.sin(seed * 73.1560 + i * 52.719);
                nx += s1 * jitter; ny += s2 * jitter * 0.7F; nz += s3 * jitter;
            }
            emitQuadUv(vc, mat, pose, px - w, py, pz, px + w, py, pz, nx + w, ny, nz, nx - w, ny, nz, 0, 0, 1, 1, r, g, b, a);
            emitQuadUv(vc, mat, pose, px, py - w, pz, px, py + w, pz, nx, ny + w, nz, nx, ny - w, nz, 0, 0, 1, 1, r, g, b, a);
            px = nx; py = ny; pz = nz;
        }
    }

    private static void emitQuadUv(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                                   float x0, float y0, float z0, float x1, float y1, float z1,
                                   float x2, float y2, float z2, float x3, float y3, float z3,
                                   float u0, float v0, float u1, float v1,
                                   int r, int g, int b, int a) {
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    private static void emitShaderQuadVertex(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                                             float x, float y, float z, float u, float v, int r, int g, int b, int a, boolean custom) {
        if (custom) {
            vc.addVertex(mat, x, y, z).setUv(u, v).setColor(r, g, b, a);
        } else {
            vc.addVertex(mat, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        }
    }

    private static int clampAlpha(float alpha) {
        return Math.max(0, Math.min(255, (int) (alpha * 255.0F)));
    }

    
    public static final net.minecraft.resources.ResourceLocation TENTACLE_SKIN_TEXTURE =
            com.oculifelis.prismaticanomaly.PrismaticAnomalyMod.id("textures/entity/iridescent_tendrils_skin.png");

    /**
     * Renders a SOLID, depth-buffered 3D modeled tentacle with true 3D surface normals,
     * directional cylindrical shading, 8-sided tapered organic anatomy, closed tip, and
     * protruding 3D bioluminescent suckers along the underside — contorting smoothly
     * along a Cubic Bezier curve from p0 to p3 (e.g., from caster to locked target!).
     */
    public static void renderModeledTentacleBezier(PoseStack poseStack, MultiBufferSource buffer,
                                                   Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3,
                                                   float baseRadius, float tipRadius, float animTime,
                                                   float hueOffset, int packedLight) {
        int segments = 18;
        int sides = 8;

        Vector3f[] centers = new Vector3f[segments + 1];
        float[] radii = new float[segments + 1];

        for (int i = 0; i <= segments; i++) {
            float t = (float) i / segments;
            float u = 1.0F - t;
            // Cubic Bezier evaluation
            double bx = u*u*u*p0.x + 3*u*u*t*p1.x + 3*u*t*t*p2.x + t*t*t*p3.x;
            double by = u*u*u*p0.y + 3*u*u*t*p1.y + 3*u*t*t*p2.y + t*t*t*p3.y;
            double bz = u*u*u*p0.z + 3*u*u*t*p1.z + 3*u*t*t*p2.z + t*t*t*p3.z;

            // Organic traveling muscular contortion wave along the spine (fades at root & locked tip)
            float waveMask = (float) Math.sin(t * Math.PI);
            float wave = (float) Math.sin(animTime * 0.42F - t * 8.5F + hueOffset * 6.28318F) * 0.28F * waveMask;
            float wave2 = (float) Math.cos(animTime * 0.34F - t * 6.8F + hueOffset * 4.0F) * 0.22F * waveMask;
            centers[i] = new Vector3f((float) bx + wave, (float) by + wave2, (float) bz);

            // Organic muscular taper + subtle peristaltic pulse
            float taper = (1.0F - t) * baseRadius + t * tipRadius;
            float pulse = 1.0F + 0.14F * (float) Math.sin(t * 16.0F - animTime * 0.55F);
            radii[i] = Math.max(0.015F, taper * pulse);
        }

        renderSolidModeledTube(poseStack, buffer, centers, radii, sides, animTime, hueOffset, packedLight);
    }

    private static void renderSolidModeledTube(PoseStack poseStack, MultiBufferSource buffer,
                                               Vector3f[] centers, float[] radii, int sides,
                                               float animTime, float hueOffset, int packedLight) {
        // Keep the shell two-sided as tight bends can pass close to the camera.
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TENTACLE_SKIN_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        int segs = centers.length - 1;

        Vector3f[][] rings = new Vector3f[segs + 1][sides];
        Vector3f[][] normals = new Vector3f[segs + 1][sides];
        Vector3f[] ventralDirs = new Vector3f[segs + 1];

        // Parallel-transport frames so the tentacle never pinches or twists abruptly
        Vector3f prevNormal = null;
        for (int i = 0; i <= segs; i++) {
            Vector3f tangent = new Vector3f();
            if (i == 0) centers[1].sub(centers[0], tangent);
            else if (i == segs) centers[segs].sub(centers[segs - 1], tangent);
            else centers[i + 1].sub(centers[i - 1], tangent);
            if (tangent.lengthSquared() < 1e-6F) tangent.set(0, 1, 0);
            tangent.normalize();

            Vector3f normal = new Vector3f();
            if (prevNormal == null) {
                Vector3f ref = Math.abs(tangent.y) < 0.9F ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
                tangent.cross(ref, normal).normalize();
            } else {
                // Project previous normal orthogonal to new tangent
                float dot = prevNormal.dot(tangent);
                normal.set(prevNormal.x - tangent.x * dot, prevNormal.y - tangent.y * dot, prevNormal.z - tangent.z * dot);
                if (normal.lengthSquared() < 1e-6F) {
                    Vector3f ref = Math.abs(tangent.y) < 0.9F ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
                    tangent.cross(ref, normal);
                }
                normal.normalize();
            }
            prevNormal = new Vector3f(normal);
            Vector3f binormal = new Vector3f();
            tangent.cross(normal, binormal).normalize();
            ventralDirs[i] = new Vector3f(binormal).negate();

            float rad = radii[i];
            for (int s = 0; s < sides; s++) {
                double ang = (s * Math.PI * 2.0) / sides;
                float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
                Vector3f n = new Vector3f(normal.x * ca + binormal.x * sa, normal.y * ca + binormal.y * sa, normal.z * ca + binormal.z * sa).normalize();
                normals[i][s] = n;
                rings[i][s] = new Vector3f(centers[i].x + n.x * rad, centers[i].y + n.y * rad, centers[i].z + n.z * rad);
            }
        }

        // Fixed directional light vector for crisp 3D cylindrical volume shading
        Vector3f lightDir = new Vector3f(0.45F, 0.82F, 0.35F).normalize();

        for (int i = 0; i < segs; i++) {
            float t0 = (float) i / segs, t1 = (float) (i + 1) / segs;
            int iridRgb = rainbowRgb(hueOffset + t0 * 0.95F - animTime * 0.03F);
            float ir = ((iridRgb >> 16) & 0xFF) / 255.0F;
            float ig = ((iridRgb >> 8) & 0xFF) / 255.0F;
            float ib = (iridRgb & 0xFF) / 255.0F;
            float v0 = t0 * 3.0F, v1 = t1 * 3.0F;

            for (int s = 0; s < sides; s++) {
                int sn = (s + 1) % sides;
                float u0 = (float) s / sides, u1 = (float) (s + 1) / sides;
                Vector3f p00 = rings[i][s], p01 = rings[i][sn], p11 = rings[i + 1][sn], p10 = rings[i + 1][s];
                Vector3f n0 = normals[i][s], n1 = normals[i][sn];

                // Directional 3D shading + iridescent rim highlight
                float ndl0 = Math.max(0.0F, n0.dot(lightDir));
                float shade0 = 0.42F + 0.58F * ndl0;
                int r0 = clampAlpha(shade0 * (0.55F + 0.45F * ir));
                int g0 = clampAlpha(shade0 * (0.55F + 0.45F * ig));
                int b0 = clampAlpha(shade0 * (0.62F + 0.38F * ib));

                float ndl1 = Math.max(0.0F, n1.dot(lightDir));
                float shade1 = 0.42F + 0.58F * ndl1;
                int r1 = clampAlpha(shade1 * (0.55F + 0.45F * ir));
                int g1 = clampAlpha(shade1 * (0.55F + 0.45F * ig));
                int b1 = clampAlpha(shade1 * (0.62F + 0.38F * ib));

                float gloss0 = 0.18F + 0.65F * (float) Math.pow(Math.max(0, Math.cos(u0 * 6.28F + t0 * 9.0F - animTime * 0.2F)), 5);
                float gloss1 = 0.18F + 0.65F * (float) Math.pow(Math.max(0, Math.cos(u1 * 6.28F + t0 * 9.0F - animTime * 0.2F)), 5);
                int sheen0 = GeoShapes.mix((r0 << 16) | (g0 << 8) | b0, iridRgb, gloss0);
                int sheen1 = GeoShapes.mix((r1 << 16) | (g1 << 8) | b1, iridRgb, gloss1);
                GeoShapes.vertex(vc, pose, p00.x, p00.y, p00.z, u0, v0, sheen0, 255);
                GeoShapes.vertex(vc, pose, p01.x, p01.y, p01.z, u1, v0, sheen1, 255);
                GeoShapes.vertex(vc, pose, p11.x, p11.y, p11.z, u1, v1, sheen1, 255);
                GeoShapes.vertex(vc, pose, p10.x, p10.y, p10.z, u0, v1, sheen0, 255);
            }
        }

        for (int side = 0; side < sides; side++) {
            int next = (side + 1) % sides;
            GeoShapes.tri(vc, pose, centers[0], rings[0][next], rings[0][side], rainbowRgb(hueOffset), 255);
            GeoShapes.tri(vc, pose, centers[segs], rings[segs][side], rings[segs][next], rainbowRgb(hueOffset + 0.95F), 255);
        }

        // Modeled 3D Bioluminescent Suckers / Prism Nodes along the ventral underside!
        for (int i = 2; i < segs - 1; i += 2) {
            float rad = radii[i] * 0.45F;
            if (rad < 0.025F) continue;
            Vector3f c = centers[i];
            Vector3f vd = ventralDirs[i];
            int nodeCol = rainbowRgb(hueOffset + (i / (float) segs) * 1.1F + 0.25F);
            poseStack.pushPose();
            poseStack.translate(c.x + vd.x * radii[i] * 0.92F, c.y + vd.y * radii[i] * 0.92F, c.z + vd.z * radii[i] * 0.92F);
            renderOctahedron(poseStack, buffer, rad, rad, rad, nodeCol, 0.92F);
            poseStack.popPose();
        }
    }

    
    /**
     * True 3D sculpted tubular Torus Ring in the XZ plane (with real 3D thickness & facets).
     * Use this instead of flat 2D rings whenever a ring is on a projectile, vertical aperture, or orbiting aura!
     */
    public static void render3DTorusRing(PoseStack poseStack, MultiBufferSource buffer,
                                         float majorRadius, float tubeRadius, int majorSegs, int tubeSegs,
                                         int rgb, float alpha) {
        VertexConsumer vc = buffer.getBuffer(PrismaticRenderTypes.additiveGlow(PrismaticShaders.PLASMA_BEAM_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        float vScroll = -scrollTime() * 2.2F;

        for (int i = 0; i < majorSegs; i++) {
            float u0 = (float) i / majorSegs, u1 = (float) (i + 1) / majorSegs;
            double th0 = u0 * Math.PI * 2.0, th1 = u1 * Math.PI * 2.0;
            float ct0 = (float) Math.cos(th0), st0 = (float) Math.sin(th0);
            float ct1 = (float) Math.cos(th1), st1 = (float) Math.sin(th1);

            for (int j = 0; j < tubeSegs; j++) {
                float v0 = (float) j / tubeSegs, v1 = (float) (j + 1) / tubeSegs;
                double ph0 = v0 * Math.PI * 2.0, ph1 = v1 * Math.PI * 2.0;
                float cp0 = (float) Math.cos(ph0), sp0 = (float) Math.sin(ph0);
                float cp1 = (float) Math.cos(ph1), sp1 = (float) Math.sin(ph1);

                float r0 = majorRadius + tubeRadius * cp0;
                float r1 = majorRadius + tubeRadius * cp1;
                float y0 = tubeRadius * sp0;
                float y1 = tubeRadius * sp1;

                emitQuadUv(vc, mat, pose,
                        r0 * ct0, y0, r0 * st0,
                        r0 * ct1, y0, r0 * st1,
                        r1 * ct1, y1, r1 * st1,
                        r1 * ct0, y1, r1 * st0,
                        v0, vScroll + u0 * 2.0F, v1, vScroll + u1 * 2.0F, r, g, b, a);
            }
        }
    }

    /**
     * Tapered 3D Plasma Beam Cylinder (thin rBottom near caster/camera, wide rTop downrange).
     * Makes first-person beam spells crystal-clear while still looking massive!
     */
    public static void renderTaperedBeamCylinder(PoseStack poseStack, MultiBufferSource buffer,
                                                 float height, float rBottom, float rTop,
                                                 int rgb, float alpha, float spinDeg) {
        boolean custom = PrismaticShaders.shouldUseCustomBeamShader();
        VertexConsumer vc = buffer.getBuffer(PrismaticShaders.getBeamRenderType());
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, a = clampAlpha(alpha);
        float vScroll = custom ? 0.0F : (-scrollTime() * 4.2F);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(spinDeg));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int sides = 12;
        for (int i = 0; i < sides; i++) {
            double a0 = (i * Math.PI * 2.0) / sides, a1 = ((i + 1) * Math.PI * 2.0) / sides;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float u0 = (float) i / sides, u1 = (float) (i + 1) / sides;
            emitShaderQuadVertex(vc, mat, pose, c0 * rBottom, 0, s0 * rBottom, u0, vScroll, r, g, b, a, custom);
            emitShaderQuadVertex(vc, mat, pose, c1 * rBottom, 0, s1 * rBottom, u1, vScroll, r, g, b, a, custom);
            emitShaderQuadVertex(vc, mat, pose, c1 * rTop, height, s1 * rTop, u1, vScroll + 3.5F, r, g, b, a, custom);
            emitShaderQuadVertex(vc, mat, pose, c0 * rTop, height, s0 * rTop, u0, vScroll + 3.5F, r, g, b, a, custom);
        }
        poseStack.popPose();
    }

    private PrismaticFxHelper() {}


}
