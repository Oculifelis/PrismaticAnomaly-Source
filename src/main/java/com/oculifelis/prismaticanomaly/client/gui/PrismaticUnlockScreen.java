package com.oculifelis.prismaticanomaly.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.item.PrismaticManuscriptItem;
import com.oculifelis.prismaticanomaly.network.LearnPrismaticSpellPayload;
import com.oculifelis.prismaticanomaly.spell.tertiary.TertiaryRing;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Prismatic Manuscript's spell menu: spell nodes on an eight-point, four-ring compass web inside a framed starfield, joined by
 * spectrum threads, one spoke and one hue per kind of spell.
 * Hold a node to learn it. Everything eases in when the menu opens and eases out when it closes.
 */
public class PrismaticUnlockScreen extends Screen {
    private static final ResourceLocation WINDOW = PrismaticAnomalyMod.id("textures/gui/unlock/window.png");
    private static final ResourceLocation GLOW = PrismaticAnomalyMod.id("textures/gui/unlock/window_glow.png");
    private static final ResourceLocation FRAME = PrismaticAnomalyMod.id("textures/gui/unlock/spell_frame.png");
    private static final int W = 252, H = 256;
    private static final int IN_X = 9, IN_Y = 18, IN_W = 234, IN_H = 229;
    private static final float OPEN_TICKS = 6.0F;
    private static final float CLOSE_TICKS = 5.0F;
    private static final float NODE_GROW = 8.0F;
    private static final float LINE_GROW = 7.0F;
    private static final int HOLD_TICKS = 20;
    private static final int WEB_SPOKES = 6;
    private static final float[] WEB_RADII = {38.0F, 69.0F, 98.0F};
    private static final float WEB_TWIST = 16.0F * Mth.DEG_TO_RAD;
    /** Compass layout: the centre spell, then per spoke (clockwise from the top) its spells inner to outer; null keeps a slot open. */
    private static final String COMPASS_CENTRE = "starshard_volley";
    private static final String[][] COMPASS = {
            {"lash_of_the_choir", "rift_javelin", "starlight_deluge", "sword_meridian"},                  // Shards
            {"prism_barrage", "solaris_prism_beam", "supernova_apotheosis", "black_sun_aperture"},        // Beams
            {"chromatic_arcstorm", "prism_crush", "prismatic_supercluster", "spectral_gyre"},              // Storm
            {"chromatic_mending", "sanctum_sigil", "last_hue", "hardlight_colossus"},                     // Wards
            {"refraction_aegis", "ocular_ward", "shattered_self", "gallery_of_angles"},                   // Mirrors
            {"reeling_hook", "silk_moths", "iridescent_tendrils", "refraction_loom"},                     // Threads
            {"chromatic_crucible", "gravity_carousel", "kaleidoscope_cataclysm", "spire_bloom"},          // Fields
            {"lightweave", "prismatic_blink", "hyperfold_manifestation", "comet_dive"},                   // Motion
    };
    private static final float[] COMPASS_RADII = {33.0F, 57.0F, 80.0F, 102.0F};
    private static final float COMPASS_NODE = 0.72F;
    private static final int PATH_STEPS = 32;
    private static final int GLOW_CELL = 8;     // the border light is tinted in 8x8 cells

    private record Node(AbstractSpell spell, float x, float y, float hue, float delay, int ring) {}
    private record Link(int a, int b, float[] path) {}  // path: window-local x,y pairs, a to b

    private final InteractionHand hand;
    private final List<Node> nodes = new ArrayList<>();
    private final List<Link> links = new ArrayList<>();
    private boolean[] learnedBefore = new boolean[0];
    private float[] learnFlash = new float[0];
    private int left, top;
    private float age;              // ticks since opening, with partial ticks
    private float closingAt = -1;   // age when closing started
    private int held = -1;
    private float holdTime;
    private int lastTick = -1;
    private int openedAt = Integer.MIN_VALUE;
    private boolean hasGlow;
    private float nodeScale = 1.0F;  // node size on the current layout
    private float fit = 1.0F;        // shrinks the whole window when the screen is too small for it

    public PrismaticUnlockScreen(Component title, InteractionHand hand) {
        super(title);
        this.hand = hand;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        fit = Math.min(1.0F, Math.min((height - 4) / (float) H, (width - 4) / (float) W));
        hasGlow = Minecraft.getInstance().getResourceManager().getResource(GLOW).isPresent();
        if (!nodes.isEmpty()) return; // a resize keeps the layout and the animation state
        List<AbstractSpell> spells = PrismaticManuscriptItem.learnableSpells();
        if (spells.isEmpty()) return;
        buildWeb(spells);
        learnedBefore = new boolean[nodes.size()];
        learnFlash = new float[nodes.size()];
        for (int k = 0; k < nodes.size(); k++) {
            learnedBefore[k] = isLearned(nodes.get(k));
            learnFlash[k] = -1;
        }
    }

    /**
     * Builds the web. The Compass layout comes first: one spell in the centre and 8 straight spokes of 4, one spoke per
     * kind of spell. Spells the layout does not name (other addons, later spells) take its open slots, inner rings
     * first. If they do not fit, the older spiral web takes every spell instead.
     */
    private void buildWeb(List<AbstractSpell> spells) {
        if (!buildCompass(spells)) {
            nodes.clear();
            links.clear();
            nodeScale = 1.0F;
            buildSpiral(spells);
        }
    }

    private boolean buildCompass(List<AbstractSpell> spells) {
        int spokes = COMPASS.length, rings = COMPASS_RADII.length;
        Map<ResourceLocation, AbstractSpell> byId = new LinkedHashMap<>();
        for (AbstractSpell s : spells) byId.put(s.getSpellResource(), s);
        AbstractSpell centre = byId.remove(PrismaticAnomalyMod.id(COMPASS_CENTRE));
        AbstractSpell[][] grid = new AbstractSpell[rings][spokes];
        for (int j = 0; j < spokes; j++) {
            for (int k = 0; k < rings; k++) {
                String id = COMPASS[j][k];
                if (id != null) grid[k][j] = byId.remove(PrismaticAnomalyMod.id(id));
            }
        }
        List<AbstractSpell> extra = new ArrayList<>(byId.values());
        if (centre == null) {
            if (extra.isEmpty()) return false;
            centre = extra.remove(0);
        }
        // spells the layout does not name fill the open slots, inner ring first, clockwise from the top
        for (int k = 0; k < rings && !extra.isEmpty(); k++) {
            for (int j = 0; j < spokes && !extra.isEmpty(); j++) {
                if (grid[k][j] == null) grid[k][j] = extra.remove(0);
            }
        }
        if (!extra.isEmpty()) return false;

        nodeScale = COMPASS_NODE;
        float cx = IN_X + IN_W / 2.0F, cy = IN_Y + IN_H / 2.0F;
        nodes.add(new Node(centre, cx - 8, cy - 8, 0.0F, OPEN_TICKS * 0.5F, 0));
        int[][] at = new int[rings][spokes];
        for (int k = 0; k < rings; k++) {
            Arrays.fill(at[k], -1);
            for (int j = 0; j < spokes; j++) {
                if (grid[k][j] == null) continue;
                float r = COMPASS_RADII[k], a = spokeAngle(spokes, j, k, 0.0F);
                float delay = OPEN_TICKS * 0.5F + (k + 1) * 5.0F + j * (6.0F / spokes);
                at[k][j] = nodes.size();
                nodes.add(new Node(grid[k][j], cx + r * Mth.cos(a) - 8, cy + r * Mth.sin(a) - 8, j / (float) spokes, delay, k + 1));
            }
        }
        // Spoke links join occupied neighbours. A gap leaves its segment of the spoke empty.
        for (int j = 0; j < spokes; j++) {
            float a = spokeAngle(spokes, j, 0, 0.0F);
            for (int k = 0; k < rings; k++) {
                int prev = k == 0 ? 0 : at[k - 1][j];
                if (prev < 0 || at[k][j] < 0) continue;
                float prevR = k == 0 ? 0 : COMPASS_RADII[k - 1];
                float r = COMPASS_RADII[k];
                float[] path = new float[(PATH_STEPS + 1) * 2];
                for (int u = 0; u <= PATH_STEPS; u++) {
                    float pr = Mth.lerp(u / (float) PATH_STEPS, prevR, r);
                    path[u * 2] = cx + pr * Mth.cos(a);
                    path[u * 2 + 1] = cy + pr * Mth.sin(a);
                }
                links.add(new Link(prev, at[k][j], path));
            }
        }
        ringThreads(at, spokes, COMPASS_RADII, 0.0F, cx, cy, false);
        return true;
    }

    /**
     * The older spider web: one spell in the centre, the rest on spokes at even angles with every ring turned a little
     * further, so the spokes curve into spiral arms. Other counts fill the inner rings first and spread the outer ring's
     * spells evenly round the spokes so the gaps stay symmetric; more than 18 outer spells add spokes instead of rings.
     */
    private void buildSpiral(List<AbstractSpell> spells) {
        float cx = IN_X + IN_W / 2.0F, cy = IN_Y + IN_H / 2.0F;
        int rest = spells.size() - 1;
        int spokes = Math.max(WEB_SPOKES, Mth.ceil(rest / (float) WEB_RADII.length));
        int rings = Mth.ceil(rest / (float) spokes);
        nodes.add(new Node(spells.get(0), cx - 8, cy - 8, 0.0F, OPEN_TICKS * 0.5F, 0));
        // index of the node at [ring][spoke], or -1 where the outer ring leaves a gap
        int[][] at = new int[rings][spokes];
        int next = 1;
        for (int k = 0; k < rings; k++) {
            Arrays.fill(at[k], -1);
            int count = Math.min(spokes, rest - k * spokes);
            for (int t = 0; t < count; t++) {
                int j = count == spokes ? t : Math.round(t * spokes / (float) count) % spokes;
                float r = WEB_RADII[k], a = spokeAngle(spokes, j, k, WEB_TWIST);
                float delay = OPEN_TICKS * 0.5F + (k + 1) * 5.0F + j * (6.0F / spokes);
                at[k][j] = nodes.size();
                nodes.add(new Node(spells.get(next++), cx + r * Mth.cos(a) - 8, cy + r * Mth.sin(a) - 8,
                        j / (float) spokes, delay, k + 1));
            }
        }
        // spoke links: from the centre out along each arm, easing radius and angle together between rings
        for (int j = 0; j < spokes; j++) {
            int prev = 0;
            float prevR = 0, prevA = spokeAngle(spokes, j, 0, WEB_TWIST);
            for (int k = 0; k < rings && at[k][j] >= 0; k++) {
                float r = WEB_RADII[k], a = spokeAngle(spokes, j, k, WEB_TWIST);
                float[] path = new float[(PATH_STEPS + 1) * 2];
                for (int u = 0; u <= PATH_STEPS; u++) {
                    float f = u / (float) PATH_STEPS;
                    float pr = Mth.lerp(f, prevR, r), pa = Mth.lerp(f, prevA, a);
                    path[u * 2] = cx + pr * Mth.cos(pa);
                    path[u * 2 + 1] = cy + pr * Mth.sin(pa);
                }
                links.add(new Link(prev, at[k][j], path));
                prev = at[k][j];
                prevR = r;
                prevA = a;
            }
        }
        ringThreads(at, spokes, WEB_RADII, WEB_TWIST, cx, cy, true);
    }

    /** Ring threads sag toward the centre between neighbouring spells. The spiral also joins across gaps. */
    private void ringThreads(int[][] at, int spokes, float[] radii, float twist, float cx, float cy, boolean bridgeGaps) {
        for (int k = 0; k < at.length; k++) {
            List<Integer> on = new ArrayList<>();
            for (int j = 0; j < spokes; j++) if (at[k][j] >= 0) on.add(j);
            int n = on.size();
            if (n < 2) continue;
            float r = radii[k], sag = r * 0.06F;
            for (int t = 0; t < (bridgeGaps && n == 2 ? 1 : n); t++) {
                int j0 = on.get(t), j1 = on.get((t + 1) % n);
                int span = ((j1 - j0) % spokes + spokes) % spokes;
                if (!bridgeGaps && span != 1) continue;
                float a0 = spokeAngle(spokes, j0, k, twist), a1 = a0 + Mth.TWO_PI * span / spokes;
                float[] path = new float[(PATH_STEPS + 1) * 2];
                for (int u = 0; u <= PATH_STEPS; u++) {
                    float f = u / (float) PATH_STEPS;
                    float pr = r - sag * Mth.sin(Mth.PI * f), pa = Mth.lerp(f, a0, a1);
                    path[u * 2] = cx + pr * Mth.cos(pa);
                    path[u * 2 + 1] = cy + pr * Mth.sin(pa);
                }
                links.add(new Link(at[k][j0], at[k][j1], path));
            }
        }
    }

    private static float spokeAngle(int spokes, int j, int ring, float twist) {
        return -Mth.HALF_PI + Mth.TWO_PI * j / spokes + twist * ring;
    }

    private static boolean isLearned(Node node) {
        return node.spell.isLearned(Minecraft.getInstance().player);
    }

    // ---------- timing ----------

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private static float easeBack(float t) {
        t = Mth.clamp(t, 0, 1);
        float c = 1.7F;
        float u = t - 1;
        return 1 + (c + 1) * u * u * u + c * u * u;
    }

    /** 0..1 for the whole menu: grows in on open, shrinks out on close. */
    private float shown() {
        float in = ease(age / OPEN_TICKS);
        if (closingAt < 0) return in;
        return in * (1 - ease((age - closingAt) / CLOSE_TICKS));
    }

    private float nodeShown(Node n) {
        float in = (age - n.delay) / NODE_GROW;
        if (closingAt >= 0) {
            float out = 1 - (age - closingAt) / CLOSE_TICKS;
            return Mth.clamp(Math.min(in, out), 0, 1);
        }
        return Mth.clamp(in, 0, 1);
    }

    // ---------- rendering ----------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float pt) {
        // drawn in render() so it fades with the menu
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (openedAt == Integer.MIN_VALUE) openedAt = player.tickCount;
        age = (player.tickCount - openedAt) + pt;
        tickHold(player);
        if (closingAt >= 0 && age - closingAt >= CLOSE_TICKS) {
            super.onClose();
            return;
        }
        float s = shown();
        g.fillGradient(0, 0, width, height, (int) (s * 0xB0) << 24 | 0x05040C, (int) (s * 0xD0) << 24 | 0x0A0818);

        // the whole window grows from 92% and fades in
        g.pose().pushPose();
        float scale = (0.92F + 0.08F * s) * fit;
        g.pose().translate(left + W / 2.0F, top + H / 2.0F, 0);
        g.pose().scale(scale, scale, 1);
        g.pose().translate(-(left + W / 2.0F), -(top + H / 2.0F), 0);

        drawBackdrop(g, s);
        int sx0 = scaledX(left + IN_X, scale), sy0 = scaledY(top + IN_Y, scale);
        int sx1 = scaledX(left + IN_X + IN_W, scale), sy1 = scaledY(top + IN_Y + IN_H, scale);
        g.enableScissor(sx0, sy0, sx1, sy1);
        // node positions are window-local (so a resize keeps them); draw them at the window's corner
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        drawLinks(g);
        List<FormattedCharSequence> tip = null;
        for (int k = 0; k < nodes.size(); k++) {
            Node n = nodes.get(k);
            boolean hover = closingAt < 0 && hovering(n, mouseX, mouseY);
            drawNode(g, k, n, hover);
            if (hover && nodeShown(n) > 0.6F) tip = tooltip(n.spell, font);
        }
        g.pose().popPose();
        g.disableScissor();

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, s);
        g.blit(WINDOW, left, top, 0, 0, W, H);
        if (hasGlow) drawBorderGlow(g, s);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        if (s > 0.05F) {
            int a = Math.max(4, (int) (s * 255));
            g.drawString(font, title, left + 10, top + 6, a << 24 | 0xF2ECD0, false);
        }
        g.pose().popPose();
        if (tip != null) g.renderTooltip(font, tip, mouseX, mouseY);
    }

    /** Screen position of a window point after the grow and fit scale, for the scissor box (which ignores the pose). */
    private int scaledX(float x, float scale) {
        return Math.round(left + W / 2.0F + (x - (left + W / 2.0F)) * scale);
    }

    private int scaledY(float y, float scale) {
        return Math.round(top + H / 2.0F + (y - (top + H / 2.0F)) * scale);
    }

    private static boolean isLocked(Node node) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && !node.spell.isLearned(player) && TertiaryRing.missing(player, node.spell) != null;
    }

    private void drawBackdrop(GuiGraphics g, float s) {
        float x0 = left + IN_X, y0 = top + IN_Y, x1 = x0 + IN_W, y1 = y0 + IN_H;
        Matrix4f m = g.pose().last().pose();
        VertexConsumer portal = g.bufferSource().getBuffer(RenderType.endPortal());
        portal.addVertex(m, x0, y1, 0);
        portal.addVertex(m, x1, y1, 0);
        portal.addVertex(m, x1, y0, 0);
        portal.addVertex(m, x0, y0, 0);
        g.flush();
        // a slow spectrum wash over the stars, with a dark veil that lifts as the menu opens
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        float t = age * 0.004F;
        int c0 = Mth.hsvToRgb(t % 1.0F, 0.7F, 0.5F);
        int c1 = Mth.hsvToRgb((t + 0.33F) % 1.0F, 0.7F, 0.5F);
        int c2 = Mth.hsvToRgb((t + 0.66F) % 1.0F, 0.7F, 0.5F);
        int veil = (int) ((1 - s) * 255);
        quadColors(vc, m, x0, y0, x1, y1, argb(0x30, c0), argb(0x30, c1), argb(0x30, c2), argb(0x30, c1));
        quadColors(vc, m, x0, y0, x1, y1, veil << 24, veil << 24, veil << 24, veil << 24);
        g.flush();
    }

    private void drawLinks(GuiGraphics g) {
        Matrix4f m = g.pose().last().pose();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        float pulse = Mth.sin(age * 0.12F);
        pulse = 0.55F + 0.45F * pulse * pulse;
        for (Link l : links) {
            Node a = nodes.get(l.a), b = nodes.get(l.b);
            // a line grows out of its inner node once both ends are in
            float start = Math.max(a.delay, b.delay) + NODE_GROW * 0.5F;
            float grow = ease((age - start) / LINE_GROW);
            if (closingAt >= 0) grow = Math.min(grow, 1 - ease((age - closingAt) / CLOSE_TICKS));
            if (grow <= 0) continue;
            int ca = lineColor(a, pulse), cb = lineColor(b, pulse);
            // the line grows along its path in short straight steps, its colour blending from a to b
            float[] p = l.path;
            int steps = p.length / 2 - 1;
            float end = grow * steps;
            for (int u = 0; u < steps && u < end; u++) {
                float part = Math.min(1, end - u);
                float x0 = p[u * 2], y0 = p[u * 2 + 1];
                float x1 = Mth.lerp(part, x0, p[u * 2 + 2]), y1 = Mth.lerp(part, y0, p[u * 2 + 3]);
                float dx = x1 - x0, dy = y1 - y0;
                float len = Mth.sqrt(dx * dx + dy * dy);
                if (len < 0.01F) continue;
                // each step reaches a little past both ends so neighbouring steps overlap without gaps
                float ex = dx / len * 0.4F, ey = dy / len * 0.4F;
                float ox = -dy / len * 1.25F, oy = dx / len * 1.25F;
                int c0 = lerpColor(u / (float) steps, ca, cb), c1 = lerpColor((u + part) / steps, ca, cb);
                vc.addVertex(m, x0 - ex + ox, y0 - ey + oy, 0).setColor(c0);
                vc.addVertex(m, x1 + ex + ox, y1 + ey + oy, 0).setColor(c1);
                vc.addVertex(m, x1 + ex - ox, y1 + ey - oy, 0).setColor(c1);
                vc.addVertex(m, x0 - ex - ox, y0 - ey - oy, 0).setColor(c0);
            }
        }
        g.flush();
    }

    // each node's colour drifts slowly round the spectrum, keeping its place relative to the others
    private float liveHue(Node n) {
        return (n.hue + age * 0.003F) % 1.0F;
    }

    private int lineColor(Node n, float pulse) {
        if (isLearned(n)) {
            int rgb = Mth.hsvToRgb(liveHue(n), n.ring == 0 ? 0.0F : 0.75F, 1.0F);
            return argb((int) (150 + 90 * pulse), rgb);
        }
        return isLocked(n) ? argb(55, 0x3A3C50) : argb(90, 0x5A6078);
    }

    private void drawNode(GuiGraphics g, int k, Node n, boolean hover) {
        float shownT = nodeShown(n);
        if (shownT <= 0) return;
        boolean learned = isLearned(n);
        if (learned && !learnedBefore[k]) {
            learnedBefore[k] = true;
            learnFlash[k] = age;
        }
        float grow = closingAt >= 0 ? ease(shownT) : easeBack(shownT);
        float sc = grow * (hover ? 1.12F : 1.0F) * nodeScale;
        float cx = n.x + 8, cy = n.y + 8;
        int rgb = Mth.hsvToRgb(liveHue(n), n.ring == 0 ? 0.0F : 0.75F, 1.0F);
        float alpha = Mth.clamp(shownT * 1.5F, 0, 1);

        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(sc, sc, 1);
        g.pose().translate(-cx, -cy, 0);
        RenderSystem.enableBlend();

        boolean locked = !learned && isLocked(n);
        float dim = learned ? 1 : locked ? 0.22F : 0.55F;
        RenderSystem.setShaderColor(dim, dim, learned ? 1 : dim * 1.13F, alpha);
        g.blit(n.spell.getSpellIconResource(), (int) n.x, (int) n.y, 0, 0, 16, 16, 16, 16);
        float frameTint = locked ? 0.45F : 1.0F;
        RenderSystem.setShaderColor(frameTint, frameTint, frameTint, alpha);
        g.blit(FRAME, (int) n.x - 8, (int) n.y - 8, learned ? 32 : 0, 0, 32, 32, 64, 32);
        RenderSystem.setShaderColor(1, 1, 1, 1);

        // hold progress: a square of spectrum light growing out from the middle
        if (k == held && holdTime > 0 && !learned) {
            float p = Mth.clamp(holdTime / HOLD_TICKS, 0, 1);
            int half = Math.max(1, Mth.ceil(8 * p));
            g.fill((int) cx - half, (int) cy - half, (int) cx + half, (int) cy + half, argb((int) (90 + 80 * p), rgb));
        }
        g.pose().popPose();

        // learn burst: a ring that widens and fades
        if (learnFlash[k] >= 0) {
            float t = (age - learnFlash[k]) / 14.0F;
            if (t >= 1) {
                learnFlash[k] = -1;
            } else {
                int r = (int) ((10 + 18 * ease(t)) * nodeScale);
                int c = argb((int) (220 * (1 - t)), rgb);
                int x = (int) cx, y = (int) cy;
                g.fill(x - r, y - r, x + r, y - r + 2, c);
                g.fill(x - r, y + r - 2, x + r, y + r, c);
                g.fill(x - r, y - r + 2, x - r + 2, y + r - 2, c);
                g.fill(x + r - 2, y - r + 2, x + r, y + r - 2, c);
                int f = Math.round(8 * nodeScale);
                g.fill(x - f, y - f, x + f, y + f, argb((int) (160 * (1 - t)), 0xFFFFFF));
            }
        }
    }

    private static void quadColors(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1,
                                   int c00, int c10, int c11, int c01) {
        vc.addVertex(m, x0, y0, 0).setColor(c00);
        vc.addVertex(m, x0, y1, 0).setColor(c01);
        vc.addVertex(m, x1, y1, 0).setColor(c11);
        vc.addVertex(m, x1, y0, 0).setColor(c10);
    }

    /**
     * The border's light layer, tinted round the spectrum by angle from the window centre (red at the top) and drifting
     * at the same slow rate as the spell nodes, so the whole frame cycles its colours about every 17 seconds.
     */
    private void drawBorderGlow(GuiGraphics g, float alpha) {
        float drift = age * 0.003F;
        for (int cy = 0; cy < H; cy += GLOW_CELL) {
            for (int cx = 0; cx < W; cx += GLOW_CELL) {
                int w = Math.min(GLOW_CELL, W - cx), h = Math.min(GLOW_CELL, H - cy);
                // cells wholly inside the opening carry no light
                if (cx >= IN_X && cx + w <= IN_X + IN_W && cy >= IN_Y && cy + h <= IN_Y + IN_H) continue;
                float ang = (float) Mth.atan2(cy + GLOW_CELL / 2.0F - H / 2.0F, cx + GLOW_CELL / 2.0F - W / 2.0F);
                float hue = (ang + Mth.HALF_PI) / Mth.TWO_PI + drift;
                hue -= Mth.floor(hue);
                int rgb = Mth.hsvToRgb(hue, 0.7F, 1.0F);
                RenderSystem.setShaderColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, alpha);
                g.blit(GLOW, left + cx, top + cy, cx, cy, w, h);
            }
        }
    }

    private static int lerpColor(float f, int c0, int c1) {
        int out = 0;
        for (int sh = 0; sh < 32; sh += 8) {
            out |= Math.round(Mth.lerp(f, c0 >>> sh & 0xFF, c1 >>> sh & 0xFF)) << sh;
        }
        return out;
    }

    private static int argb(int a, int rgb) {
        return Mth.clamp(a, 0, 255) << 24 | (rgb & 0xFFFFFF);
    }

    private static List<FormattedCharSequence> tooltip(AbstractSpell spell, Font font) {
        boolean learned = spell.isLearned(Minecraft.getInstance().player);
        MutableComponent name = spell.getDisplayName(Minecraft.getInstance().player).copy()
                .withStyle(learned ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE).withStyle(ChatFormatting.UNDERLINE);
        List<FormattedCharSequence> out = new ArrayList<>();
        out.add(name.getVisualOrderText());
        out.addAll(font.split(Component.translatable(spell.getComponentId() + ".guide").withStyle(ChatFormatting.GRAY), 180));
        out.add(FormattedCharSequence.EMPTY);
        AbstractSpell need = learned ? null : TertiaryRing.missing(Minecraft.getInstance().player, spell);
        if (need != null) {
            out.add(Component.translatable("ui.prismatic_anomaly.unlock_requires", Component.translatable(need.getComponentId()))
                    .withStyle(ChatFormatting.RED).getVisualOrderText());
            return out;
        }
        out.add(Component.translatable(learned ? "ui.prismatic_anomaly.unlock_learned" : "ui.prismatic_anomaly.unlock_hold")
                .withStyle(learned ? ChatFormatting.DARK_AQUA : ChatFormatting.GOLD).getVisualOrderText());
        return out;
    }

    // ---------- input ----------

    private void tickHold(LocalPlayer player) {
        if (player.tickCount == lastTick) return;
        lastTick = player.tickCount;
        boolean holding = held >= 0 && held < nodes.size() && !isLearned(nodes.get(held)) && !isLocked(nodes.get(held)) && closingAt < 0
                && player.getItemInHand(hand).getItem() instanceof PrismaticManuscriptItem;
        if (holding) {
            holdTime++;
            if (lastTick % 2 == 0) {
                player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.MASTER, 0.8F,
                        Mth.lerp(holdTime / HOLD_TICKS, 0.6F, 1.8F));
            }
            if (holdTime >= HOLD_TICKS) {
                PacketDistributor.sendToServer(new LearnPrismaticSpellPayload(hand == InteractionHand.MAIN_HAND,
                        nodes.get(held).spell.getSpellId()));
                holdTime = 0;
                held = -1;
            }
        } else if (holdTime > 0) {
            holdTime = Math.max(0, holdTime - 3);
        }
    }

    private boolean hovering(Node n, double mx, double my) {
        // undo the window's grow scale so hit boxes match what is drawn
        float scale = (0.92F + 0.08F * shown()) * fit;
        double ux = (mx - (left + W / 2.0)) / scale + W / 2.0;
        double uy = (my - (top + H / 2.0)) / scale + H / 2.0;
        float half = 10 * nodeScale;
        return Math.abs(ux - (n.x + 8)) < half && Math.abs(uy - (n.y + 8)) < half;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && closingAt < 0) {
            for (int k = 0; k < nodes.size(); k++) {
                if (nodeShown(nodes.get(k)) > 0.6F && hovering(nodes.get(k), mx, my)) {
                    if (held != k) holdTime = 0;
                    held = k;
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        held = -1;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() {
        if (closingAt < 0) closingAt = age;
        held = -1;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
