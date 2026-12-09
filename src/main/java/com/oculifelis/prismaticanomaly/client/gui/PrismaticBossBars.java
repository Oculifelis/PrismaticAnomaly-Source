package com.oculifelis.prismaticanomaly.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.datamap.BossStatsData;
import com.oculifelis.prismaticanomaly.datamap.PrismaticDataMaps;
import com.oculifelis.prismaticanomaly.entity.boss.TheThousandFacetsEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Each Prismatic boss's own animated health bar, drawn in place of the vanilla one. Resource packs define them in
 * {@code assets/<ns>/boss_bars/<boss>.json}:
 * <ul>
 *   <li>{@code bar_names}: the translation keys the bar answers to (default {@code entity.<ns>.<boss>});</li>
 *   <li>{@code frame}, {@code width}, {@code height}: the frame strip, frames stacked top to bottom, trough baked in;</li>
 *   <li>{@code fill}, {@code fill_x}, {@code fill_y}: the 182x5 fill strip (one row per frame) and its corner;</li>
 *   <li>{@code frames}, {@code frame_ms}: loop length and frame time;</li>
 *   <li>{@code variants} (optional): the strips hold this many blocks of {@code frames}, one per boss phase;</li>
 *   <li>{@code pips} (optional): {@code texture} (empty and lit columns, one row per frame), {@code size},
 *       {@code x} (array) and {@code y} inside the frame; the boss's heart hits light them.</li>
 * </ul>
 * A boss with no file, or one renamed with a name tag, keeps the vanilla bar. While a boss dies the server turns the
 * bar to the PROGRESS overlay; the themed bar keeps draining and a spectrum sheen runs over the fill.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class PrismaticBossBars {
    static final int FILL_W = 182, FILL_H = 5;
    private static final String FACETS = "entity.prismatic_anomaly.the_thousand_facets";
    private static final Logger LOG = LogUtils.getLogger();

    record Pips(ResourceLocation texture, int size, int[] x, int y) { }

    record Bar(ResourceLocation frame, int width, int height, ResourceLocation fill, int fillX, int fillY, int frames,
               int frameMs, int variants, @Nullable Pips pips) { }

    /** What the bar shows beyond health: which phase block to draw and how many pips are lit. */
    record State(int variant, int lit) {
        static final State NONE = new State(0, 0);
    }

    private static Map<String, Bar> byName = Map.of();

    private PrismaticBossBars() {}

    /** Reload listener body; registered with the client reload listeners in {@code PrismaticClientEvents}. */
    public static void load(ResourceManager rm) {
        Map<String, Bar> out = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> en : rm.listResources("boss_bars", id -> id.getPath().endsWith(".json")).entrySet()) {
            ResourceLocation file = en.getKey();
            String boss = file.getPath().substring("boss_bars/".length(), file.getPath().length() - ".json".length());
            try (Reader r = en.getValue().openAsReader()) {
                JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                Pips pips = null;
                if (o.has("pips")) {
                    JsonObject p = GsonHelper.getAsJsonObject(o, "pips");
                    JsonArray xs = GsonHelper.getAsJsonArray(p, "x");
                    int[] x = new int[xs.size()];
                    for (int i = 0; i < x.length; i++) x[i] = xs.get(i).getAsInt();
                    pips = new Pips(ResourceLocation.parse(GsonHelper.getAsString(p, "texture")),
                            Math.max(1, GsonHelper.getAsInt(p, "size")), x, GsonHelper.getAsInt(p, "y"));
                }
                Bar bar = new Bar(ResourceLocation.parse(GsonHelper.getAsString(o, "frame")), GsonHelper.getAsInt(o, "width"),
                        GsonHelper.getAsInt(o, "height"), ResourceLocation.parse(GsonHelper.getAsString(o, "fill")),
                        GsonHelper.getAsInt(o, "fill_x"), GsonHelper.getAsInt(o, "fill_y"),
                        Math.max(1, GsonHelper.getAsInt(o, "frames", 1)), Math.max(1, GsonHelper.getAsInt(o, "frame_ms", 100)),
                        Math.max(1, GsonHelper.getAsInt(o, "variants", 1)), pips);
                JsonArray names = GsonHelper.getAsJsonArray(o, "bar_names", null);
                if (names == null || names.isEmpty()) {
                    out.put("entity." + file.getNamespace() + "." + boss, bar);
                } else {
                    for (JsonElement n : names) out.put(n.getAsString(), bar);
                }
            } catch (Exception ex) {
                LOG.warn("Boss bar {} could not be read: {}", file, ex.toString());
            }
        }
        byName = Map.copyOf(out);
    }

    /** The translation key a bar's name was built from (searching its parts too), or null for a plain name. */
    @Nullable
    static String keyOf(Component c) {
        if (c.getContents() instanceof TranslatableContents t) return t.getKey();
        for (Component s : c.getSiblings()) {
            String k = keyOf(s);
            if (k != null) return k;
        }
        return null;
    }

    private static boolean themedInStack;

    /** Called as the boss overlay starts drawing its stack. */
    public static void startStack() {
        themedInStack = false;
    }

    /** True once a themed bar has been drawn in the current stack; the stack may then reach half the screen. */
    public static boolean themedInStack() {
        return themedInStack;
    }

    /** True when a loaded bar answers to this translation key. */
    public static boolean defines(String key) {
        return byName.containsKey(key);
    }

    @SubscribeEvent
    public static void draw(CustomizeGuiOverlayEvent.BossEventProgress e) {
        if (byName.isEmpty()) return;
        LerpingBossEvent event = e.getBossEvent();
        String key = keyOf(event.getName());
        Bar bar = key == null ? null : byName.get(key);
        if (bar == null) return;
        e.setCanceled(true);
        themedInStack = true;
        GuiGraphics g = e.getGuiGraphics();
        Minecraft mc = Minecraft.getInstance();
        State state = FACETS.equals(key) ? facetsState(mc, event) : State.NONE;
        int x = e.getX(), y = e.getY();
        int t = bar.frames() > 1 ? (int) (Util.getMillis() / bar.frameMs() % bar.frames()) : 0;
        int row = Mth.clamp(state.variant(), 0, bar.variants() - 1) * bar.frames() + t;
        int rows = bar.frames() * bar.variants();
        int fx = x - bar.fillX(), fy = y + 1;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(bar.frame(), fx, fy, 0F, row * bar.height(), bar.width(), bar.height(), bar.width(), bar.height() * rows);
        float progress = Mth.clamp(event.getProgress(), 0F, 1F);
        int w = Mth.ceil(progress * FILL_W);
        if (w > 0) {
            g.blit(bar.fill(), x, fy + bar.fillY(), 0F, row * FILL_H, w, FILL_H, FILL_W, FILL_H * rows);
            if (event.getOverlay() == BossEvent.BossBarOverlay.PROGRESS) sheen(g, x, fy + bar.fillY(), w);
        }
        Pips pips = bar.pips();
        if (pips != null) {
            int s = pips.size();
            for (int i = 0; i < Math.min(state.lit(), pips.x().length); i++) {
                g.blit(pips.texture(), fx + pips.x()[i], fy + pips.y(), s, t * s, s, s, s * 2, s * bar.frames());
            }
        }
        RenderSystem.disableBlend();
        Component name = event.getName();
        g.drawString(mc.font, name, g.guiWidth() / 2 - mc.font.width(name) / 2, y - 9, 0xFFFFFFFF);
        // the next bar's name starts two pixels under this frame
        e.setIncrement(Math.max(e.getIncrement(), bar.height() + 12));
    }

    /** The death drain: a spectrum band that runs along the fill while the boss comes apart. */
    private static void sheen(GuiGraphics g, int x, int y, int w) {
        float scroll = (Util.getMillis() % 2000L) / 2000F;
        for (int i = 0; i < w; i += 2) {
            int color = Mth.hsvToRgb(Mth.frac(i / 182F - scroll), 0.6F, 1F);
            g.fill(x + i, y, x + Math.min(w, i + 2), y + 2, 0x88000000 | color);
        }
    }

    /**
     * Phase block and lit pips for the Thousand Facets: read from the nearest Facets in the client level (its phase and
     * heart hits are synced). The pips show progress toward the next phase, scaled to the data map's hits per phase.
     */
    private static State facetsState(Minecraft mc, LerpingBossEvent event) {
        if (mc.level == null || mc.player == null) return fromColor(event);
        TheThousandFacetsEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (TheThousandFacetsEntity f : mc.level.getEntitiesOfClass(TheThousandFacetsEntity.class,
                mc.player.getBoundingBox().inflate(192))) {
            if (f.isRemoved()) continue;
            double d = f.distanceToSqr(mc.player);
            if (d < bestD) {
                bestD = d;
                best = f;
            }
        }
        if (best == null) return fromColor(event);
        BossStatsData stats = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(best.getType()).getData(PrismaticDataMaps.BOSS_STATS);
        int needed = stats != null ? stats.heartHitsPerPhase() : BossStatsData.DEFAULT.heartHitsPerPhase();
        int lit = needed <= 0 ? 0 : Mth.clamp(Math.round(best.heartHits() * 3F / needed), 0, 3);
        return new State(Mth.clamp(best.getPhase() - 1, 0, 2), lit);
    }

    /** Without the entity in range, the bar colour still names the phase (it cycles only during the death). */
    private static State fromColor(LerpingBossEvent event) {
        return switch (event.getColor()) {
            case BLUE -> new State(1, 0);
            case PINK -> new State(2, 0);
            default -> State.NONE;
        };
    }
}
