package com.oculifelis.prismaticanomaly.client.circle;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The spell circle catalogue, read from client resources so a resource pack can change it.
 *
 * <p>{@code assets/<ns>/spell_circles/styles/<name>.json} defines a texture circle style (id {@code <ns>:<name>}): its
 * layers, each a flat texture with a tint, a spin, a part (which way it turns), a size, a height and a strength.
 * {@code assets/<ns>/spell_circles/rings/<name>.json} defines a smooth spell ring built from geometry: a kind (ring or
 * circle) and a list of elements (bands, dashes, ticks, spokes, stars, nodes, runes, discs). An optional
 * {@code pixel_style} names a texture style with the same ring baked as pixel art, which is drawn instead.
 * {@code assets/<ns>/spell_circles/effects/<any>.json} names the rings an effect draws, by effect id; an effect with
 * several rings cycles through them. Later packs override earlier entries, and an empty list turns the extra rings off.
 */
public final class SpellCircleCatalogue {
    private static final Logger LOG = LoggerFactory.getLogger("PrismaticAnomaly");

    public enum Tint { SPELL, PALE, WHITE }
    public enum Part { OUTER, INNER }

    public record Layer(ResourceLocation texture, Tint tint, Part part, float spin, float scale, float lift, float alpha) {}
    public record Style(ResourceLocation id, List<Layer> layers) {}

    public enum Kind { RING, CIRCLE }
    public enum ElementType { BAND, DASHES, TICKS, SPOKES, STAR, NODES, RUNES, DISC }

    public record Element(ElementType type, float radius, float width, float glow, int count, int step, float size,
                          float length, float duty, float inner, Tint tint, float alpha, float spin, float lift,
                          float phase, int seed) {}
    /** {@code pixel} names a texture style that draws this ring as pixel art; null keeps the smooth geometry. */
    public record RingStyle(ResourceLocation id, Kind kind, List<Element> elements, @Nullable ResourceLocation pixel) {}

    private static Map<ResourceLocation, Style> styles = Map.of();
    private static Map<ResourceLocation, RingStyle> rings = Map.of();
    private static Map<String, List<ResourceLocation>> effects = Map.of();

    private SpellCircleCatalogue() {}

    @Nullable
    public static Style style(ResourceLocation id) {
        return styles.get(id);
    }

    @Nullable
    public static RingStyle ring(ResourceLocation id) {
        return rings.get(id);
    }

    /** The rings an effect cycles through, or an empty list when it draws none. */
    public static List<ResourceLocation> effect(String effectId) {
        return effects.getOrDefault(effectId, List.of());
    }

    public static int styleCount() {
        return styles.size();
    }

    public static void load(ResourceManager rm) {
        Map<ResourceLocation, Style> st = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> en : rm.listResources("spell_circles/styles", id -> id.getPath().endsWith(".json")).entrySet()) {
            ResourceLocation file = en.getKey();
            String name = file.getPath().substring("spell_circles/styles/".length(), file.getPath().length() - ".json".length());
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(file.getNamespace(), name);
            try (Reader r = en.getValue().openAsReader()) {
                JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                List<Layer> layers = new ArrayList<>();
                for (JsonElement el : GsonHelper.getAsJsonArray(o, "layers")) {
                    JsonObject l = el.getAsJsonObject();
                    layers.add(new Layer(ResourceLocation.parse(GsonHelper.getAsString(l, "texture")),
                            Tint.valueOf(GsonHelper.getAsString(l, "tint", "spell").toUpperCase(Locale.ROOT)),
                            Part.valueOf(GsonHelper.getAsString(l, "part", "outer").toUpperCase(Locale.ROOT)),
                            GsonHelper.getAsFloat(l, "spin", 1.0F), GsonHelper.getAsFloat(l, "scale", 1.0F),
                            GsonHelper.getAsFloat(l, "lift", 0.0F), GsonHelper.getAsFloat(l, "alpha", 1.0F)));
                }
                st.put(id, new Style(id, List.copyOf(layers)));
            } catch (Exception ex) {
                LOG.warn("Spell circle style {} could not be read: {}", file, ex.toString());
            }
        }

        Map<ResourceLocation, RingStyle> rs = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> en : rm.listResources("spell_circles/rings", id -> id.getPath().endsWith(".json")).entrySet()) {
            ResourceLocation file = en.getKey();
            String name = file.getPath().substring("spell_circles/rings/".length(), file.getPath().length() - ".json".length());
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(file.getNamespace(), name);
            try (Reader r = en.getValue().openAsReader()) {
                JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                List<Element> els = new ArrayList<>();
                for (JsonElement el : GsonHelper.getAsJsonArray(o, "elements")) {
                    JsonObject l = el.getAsJsonObject();
                    els.add(new Element(ElementType.valueOf(GsonHelper.getAsString(l, "type").toUpperCase(Locale.ROOT)),
                            GsonHelper.getAsFloat(l, "radius", 1.0F), GsonHelper.getAsFloat(l, "width", 0.004F),
                            GsonHelper.getAsFloat(l, "glow", 0.0F), GsonHelper.getAsInt(l, "count", 1),
                            GsonHelper.getAsInt(l, "step", 1), GsonHelper.getAsFloat(l, "size", 0.04F),
                            GsonHelper.getAsFloat(l, "length", 0.02F), GsonHelper.getAsFloat(l, "duty", 0.5F),
                            GsonHelper.getAsFloat(l, "inner", 0.0F),
                            Tint.valueOf(GsonHelper.getAsString(l, "tint", "spell").toUpperCase(Locale.ROOT)),
                            GsonHelper.getAsFloat(l, "alpha", 1.0F), GsonHelper.getAsFloat(l, "spin", 0.0F),
                            GsonHelper.getAsFloat(l, "lift", 0.0F), GsonHelper.getAsFloat(l, "phase", 0.0F),
                            GsonHelper.getAsInt(l, "seed", 0)));
                }
                String px = GsonHelper.getAsString(o, "pixel_style", "");
                rs.put(id, new RingStyle(id, Kind.valueOf(GsonHelper.getAsString(o, "kind", "ring").toUpperCase(Locale.ROOT)), List.copyOf(els),
                        px.isEmpty() ? null : ResourceLocation.parse(px)));
            } catch (Exception ex) {
                LOG.warn("Spell ring {} could not be read: {}", file, ex.toString());
            }
        }

        Map<String, List<ResourceLocation>> ef = new HashMap<>();
        // every pack's files, lowest pack first, so higher packs override
        for (Map.Entry<ResourceLocation, List<Resource>> en : rm.listResourceStacks("spell_circles/effects", id -> id.getPath().endsWith(".json")).entrySet()) {
            for (Resource res : en.getValue()) {
                try (Reader r = res.openAsReader()) {
                    JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                    if (GsonHelper.getAsBoolean(o, "replace", false)) ef.clear();
                    for (Map.Entry<String, JsonElement> s : GsonHelper.getAsJsonObject(o, "effects").entrySet()) {
                        List<ResourceLocation> list = new ArrayList<>();
                        for (JsonElement x : s.getValue().getAsJsonArray()) list.add(ResourceLocation.parse(x.getAsString()));
                        ef.put(s.getKey(), List.copyOf(list));
                    }
                } catch (Exception ex) {
                    LOG.warn("Spell circle effect list {} could not be read: {}", en.getKey(), ex.toString());
                }
            }
        }
        styles = Map.copyOf(st);
        rings = Map.copyOf(rs);
        effects = Map.copyOf(ef);
        LOG.info("Spell circles: {} styles, {} rings, {} ring effects", styles.size(), rings.size(), effects.size());
    }
}
