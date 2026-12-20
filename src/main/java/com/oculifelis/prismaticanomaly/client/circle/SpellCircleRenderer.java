package com.oculifelis.prismaticanomaly.client.circle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.client.circle.SpellCircleCatalogue.Layer;
import com.oculifelis.prismaticanomaly.client.circle.SpellCircleCatalogue.Part;
import com.oculifelis.prismaticanomaly.client.circle.SpellCircleCatalogue.Style;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Draws catalogue circles as flat pixel-art planes, in the manner of the Runic Arrays school circles: the outer ring
 * turns one way and the inner core the other. The textures are premultiplied and drawn additively, so the alpha here
 * scales the color.
 */
public final class SpellCircleRenderer {
    private SpellCircleRenderer() {}

    /** Settings for one draw. */
    public static final class Look {
        public float radius = 2.0F;
        public float time;
        public int color = 0xFFFFFF;
        public float alpha = 1.0F;
        public float outerAlpha = 1.0F, innerAlpha = 1.0F;
        public float outerScale = 1.0F, innerScale = 1.0F;
        public float spinBoost = 1.0F;
        /** 0..1: mixes every tint toward white, for release flashes. */
        public float whiten;
        public Part only;
        /** 0..1: how far the rings have unfolded; the smallest layers open first, the widest last. */
        public float open = 1.0F;
    }

    /** Pale tint: the spell colour mixed halfway to white. */
    public static int pale(int rgb) {
        return mix(rgb, 0xFFFFFF, 0.5F);
    }

    public static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (r << 16) | (g << 8) | bl;
    }

    public static void draw(PoseStack pose, MultiBufferSource buf, Style style, Look look) {
        if (look.alpha <= 0.003F) return;
        float maxScale = 0.01F;
        for (Layer layer : style.layers()) maxScale = Math.max(maxScale, layer.scale());
        for (Layer layer : style.layers()) {
            boolean inner = layer.part() == Part.INNER;
            if (look.only != null && look.only != layer.part()) continue;
            float unfold = 1.0F;
            if (look.open < 1.0F) {
                float start = 0.55F * layer.scale() / maxScale;
                unfold = Math.max(0.0F, Math.min(1.0F, (look.open - start) / 0.45F));
                unfold = unfold * unfold * (3.0F - 2.0F * unfold);
            }
            float a = look.alpha * layer.alpha() * unfold * (inner ? look.innerAlpha : look.outerAlpha);
            if (a <= 0.003F) continue;
            int rgb = switch (layer.tint()) {
                case SPELL -> look.color;
                case PALE -> pale(look.color);
                case WHITE -> 0xFFFFFF;
            };
            if (look.whiten > 0) rgb = mix(rgb, 0xFFFFFF, look.whiten);
            float r = look.radius * layer.scale() * (inner ? look.innerScale : look.outerScale) * (0.55F + 0.45F * unfold);
            // outer rings turn with the clock, cores against it; spin 0 keeps a layer still
            float deg = look.time * layer.spin() * look.spinBoost * (inner ? -3.8F : 2.2F);
            pose.pushPose();
            pose.translate(0, (inner ? 0.012F : 0.0F) + layer.lift() * look.radius, 0);
            if (deg != 0) pose.mulPose(Axis.YP.rotationDegrees(deg));
            flatQuad(pose.last(), buf.getBuffer(PrismaticRenderTypes.additiveGlow(layer.texture())), r, rgb, a);
            pose.popPose();
        }
    }

    /**
     * Draws a catalogue style by id, for flat spell planes in other renderers. Returns false when the style is
     * missing (a pack removed it), so the caller can fall back to its own look.
     */
    public static boolean drawStyle(PoseStack pose, MultiBufferSource buf, ResourceLocation styleId, float radius, float time, int color, float alpha) {
        Style style = styleId == null ? null : SpellCircleCatalogue.style(styleId);
        if (style == null) return false;
        Look look = new Look();
        look.radius = radius;
        look.time = time;
        look.color = color;
        look.alpha = alpha;
        draw(pose, buf, style, look);
        return true;
    }

    /**
     * Draws ring {@code tier} of an effect's spell rings, cycling through the rings the catalogue lists for that
     * effect. {@code open} unfolds the elements from the center out. Returns false when the effect has none.
     */
    public static boolean drawRing(PoseStack pose, MultiBufferSource buf, String effectId, int tier, float radius, float time, int color, float alpha, float open) {
        java.util.List<ResourceLocation> list = SpellCircleCatalogue.effect(effectId);
        if (list.isEmpty()) return false;
        SpellCircleCatalogue.RingStyle ring = SpellCircleCatalogue.ring(list.get(Math.floorMod(tier, list.size())));
        if (ring == null) return false;
        Style px = ring.pixel() == null ? null : SpellCircleCatalogue.style(ring.pixel());
        if (px != null) {
            Look look = new Look();
            look.radius = radius;
            look.time = time;
            look.color = color;
            look.alpha = alpha;
            look.open = open;
            draw(pose, buf, px, look);
            return true;
        }
        SpellRingFx.draw(pose, buf, ring, radius, time, color, alpha, open);
        return true;
    }

    /**
     * Draws the first ring the catalogue lists for an effect with full {@link Look} settings (flash, spin, unfold).
     * Returns false when the effect has none, so a pack can turn it off with an empty list.
     */
    public static boolean drawEffect(PoseStack pose, MultiBufferSource buf, String effectId, Look look) {
        java.util.List<ResourceLocation> list = SpellCircleCatalogue.effect(effectId);
        if (list.isEmpty()) return false;
        SpellCircleCatalogue.RingStyle ring = SpellCircleCatalogue.ring(list.get(0));
        if (ring == null) return false;
        Style px = ring.pixel() == null ? null : SpellCircleCatalogue.style(ring.pixel());
        if (px != null) {
            draw(pose, buf, px, look);
            return true;
        }
        int rgb = look.whiten > 0 ? mix(look.color, 0xFFFFFF, look.whiten) : look.color;
        SpellRingFx.draw(pose, buf, ring, look.radius, look.time * look.spinBoost, rgb, look.alpha, look.open);
        return true;
    }

    private static void flatQuad(PoseStack.Pose last, VertexConsumer vc, float r, int rgb, float alpha) {
        Matrix4f m = last.pose();
        float k = Math.min(1.0F, alpha);
        int red = (int) (((rgb >> 16) & 0xFF) * k), green = (int) (((rgb >> 8) & 0xFF) * k), blue = (int) ((rgb & 0xFF) * k);
        int light = LightTexture.FULL_BRIGHT, ov = OverlayTexture.NO_OVERLAY;
        vc.addVertex(m, -r, 0f, -r).setColor(red, green, blue, 255).setUv(0f, 0f).setOverlay(ov).setLight(light).setNormal(last, 0, 1, 0);
        vc.addVertex(m, -r, 0f, r).setColor(red, green, blue, 255).setUv(0f, 1f).setOverlay(ov).setLight(light).setNormal(last, 0, 1, 0);
        vc.addVertex(m, r, 0f, r).setColor(red, green, blue, 255).setUv(1f, 1f).setOverlay(ov).setLight(light).setNormal(last, 0, 1, 0);
        vc.addVertex(m, r, 0f, -r).setColor(red, green, blue, 255).setUv(1f, 0f).setOverlay(ov).setLight(light).setNormal(last, 0, 1, 0);
    }
}
