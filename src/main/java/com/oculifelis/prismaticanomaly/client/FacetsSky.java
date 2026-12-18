package com.oculifelis.prismaticanomaly.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.fundamentum.client.IrisSky;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import com.oculifelis.prismaticanomaly.entity.boss.TheThousandFacetsEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.io.Reader;
import java.util.Optional;

/**
 * The Thousand Facets' sky. While the boss is near, the sky turns into a dome of tinted glass facets with glowing seams
 * and the moon splits into seven coloured copies. When it calls the storm down, panes flash and drop out of the dome;
 * when it becomes the giant, the dome breaks and light pours through. Eases in and out, and follows the boss's form
 * every frame. Looks come from {@code assets/prismatic_anomaly/skies/thousand_facets.json}; the client option
 * {@code skyTintEnabled} turns it off.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class FacetsSky {
    public static final ResourceLocation SETTINGS = PrismaticAnomalyMod.id("skies/thousand_facets.json");

    private static ShaderInstance shader;
    private static Settings settings = Settings.DEFAULT;
    private static float alpha, alphaO;
    private static TheThousandFacetsEntity boss;
    private static float lastStage = 1;
    private static float flash, flashO;

    private FacetsSky() {}

    public static void setShader(ShaderInstance s) {
        shader = s;
    }

    record Settings(float fadeSeconds, float opacity, float facetScale, float seams, float moons, float stars, float range,
                    int deep, int high, float fogBlend) {
        static final Settings DEFAULT = new Settings(3.0F, 0.95F, 2.6F, 1.0F, 1.0F, 1.0F, 160.0F, 0x0A0618, 0x241044, 0.5F);

        static Settings parse(JsonObject j) {
            Settings d = DEFAULT;
            return new Settings(Math.max(0.25F, GsonHelper.getAsFloat(j, "fade_seconds", d.fadeSeconds)),
                    clamp01(GsonHelper.getAsFloat(j, "opacity", d.opacity)),
                    Math.max(0.2F, GsonHelper.getAsFloat(j, "facet_scale", d.facetScale)),
                    GsonHelper.getAsFloat(j, "seams", d.seams),
                    GsonHelper.getAsFloat(j, "moons", d.moons),
                    GsonHelper.getAsFloat(j, "stars", d.stars),
                    GsonHelper.getAsFloat(j, "boss_range", d.range),
                    colour(j, "deep", d.deep),
                    colour(j, "high", d.high),
                    clamp01(GsonHelper.getAsFloat(j, "fog_blend", d.fogBlend)));
        }

        private static int colour(JsonObject j, String key, int fallback) {
            if (!j.has(key)) return fallback;
            String s = GsonHelper.getAsString(j, key).trim();
            if (s.startsWith("#")) s = s.substring(1);
            try {
                return Integer.parseInt(s, 16) & 0xFFFFFF;
            } catch (NumberFormatException e) {
                return fallback;
            }
        }
    }

    public static void reload(ResourceManager manager) {
        Optional<Resource> res = manager.getResource(SETTINGS);
        settings = Settings.DEFAULT;
        if (res.isEmpty()) return;
        try (Reader r = res.get().openAsReader()) {
            settings = Settings.parse(JsonParser.parseReader(r).getAsJsonObject());
        } catch (Exception e) {
            PrismaticAnomalyMod.LOGGER.error("Thousand Facets sky settings failed to load; using the defaults", e);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        alphaO = alpha;
        flashO = flash;
        flash *= 0.86F;
        if (mc.level == null || mc.player == null) {
            alpha = alphaO = 0;
            boss = null;
            return;
        }
        if (boss != null && (boss.isRemoved() || boss.level() != mc.level || boss.distanceToSqr(mc.player) > settings.range() * settings.range())) {
            boss = null;
        }
        if (boss == null && mc.level.getGameTime() % 5 == 0 && PrismaticClientConfig.SKY_TINT_ENABLED.get()) {
            double best = settings.range() * settings.range();
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof TheThousandFacetsEntity f && f.isAlive() && f.distanceToSqr(mc.player) <= best) {
                    best = f.distanceToSqr(mc.player);
                    boss = f;
                }
            }
        }
        boolean wanted = boss != null && boss.isAlive() && PrismaticClientConfig.SKY_TINT_ENABLED.get();
        float step = 1.0F / (20.0F * settings.fadeSeconds());
        alpha = wanted ? Math.min(1.0F, alpha + step) : Math.max(0.0F, alpha - step);
        if (boss != null) {
            float stage = stage(boss, 0);
            // the form changes start with a flash across the sky
            if ((int) stage != (int) lastStage || (stage % 1 > 0 && lastStage % 1 == 0)) flash = 1.0F;
            lastStage = stage;
        }
    }

    /** 1 small, 2 storm, 3 giant, fractional while the form changes. */
    public static float stage(TheThousandFacetsEntity boss, float pt) {
        int phase = boss.getPhase();
        if (phase <= 1) return 1.0F;
        float p = boss.isReforming() ? boss.reformProgress(pt) : 1.0F;
        return phase - 1 + p;
    }

    private static float smooth(float a) {
        return a * a * (3.0F - 2.0F * a);
    }

    /** How far the boss's sky has faded in this frame, 0..1; other sky tints can step aside. */
    public static float alpha(float pt) {
        return smooth(alphaO + (alpha - alphaO) * pt);
    }

    /** How much of the clouds still shows (1 none of the dome, 0 the dome fully up); off with the sky tint. */
    public static float cloudFactor(float pt) {
        if (!PrismaticClientConfig.SKY_TINT_ENABLED.get()) return 1.0F;
        return 1.0F - alpha(pt);
    }

    @SubscribeEvent
    public static void stage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || shader == null) return;
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float a = alpha(pt);
        if (a <= 0.001F || !PrismaticClientConfig.SKY_TINT_ENABLED.get()) return;
        TheThousandFacetsEntity b = boss;
        float stage = b != null ? stage(b, pt) : lastStage;
        float summon = b != null && b.isSummoning() ? b.summonProgress(pt) : 1.0F;
        Settings s = settings;
        float seconds = (float) (Util.getMillis() % 10_000_000L / 1000.0);
        float fl = flashO + (flash - flashO) * pt;
        Matrix4f params = new Matrix4f(
                seconds, a, stage, s.opacity() * summon,
                s.facetScale(), s.seams(), s.moons() * summon, s.stars(),
                2.4F, fl, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F);
        shader.safeGetUniform("Params").set(params);
        shader.safeGetUniform("Deep").set(r(s.deep()), g(s.deep()), bl(s.deep()), 1.0F);
        shader.safeGetUniform("High").set(r(s.high()), g(s.high()), bl(s.high()), 1.0F);

        boolean pack = IrisSky.bind();
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
        BufferUploader.drawWithShader(cube());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
        if (pack) IrisSky.unbind();
    }

    @SubscribeEvent(receiveCanceled = true)
    public static void fog(ViewportEvent.ComputeFogColor event) {
        float a = alpha((float) event.getPartialTick());
        if (a <= 0.001F || !PrismaticClientConfig.SKY_TINT_ENABLED.get()) return;
        float k = a * settings.fogBlend();
        int c = settings.high();
        event.setRed(event.getRed() * (1.0F - k) + r(c) * k);
        event.setGreen(event.getGreen() * (1.0F - k) + g(c) * k);
        event.setBlue(event.getBlue() * (1.0F - k) + bl(c) * k);
    }

    private static float r(int c) { return (c >> 16 & 255) / 255.0F; }
    private static float g(int c) { return (c >> 8 & 255) / 255.0F; }
    private static float bl(int c) { return (c & 255) / 255.0F; }

    private static float clamp01(float x) {
        return Math.max(0.0F, Math.min(1.0F, x));
    }

    private static MeshData cube() {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        float r = 100.0F;
        float[][] corners = new float[8][];
        for (int i = 0; i < 8; i++) {
            corners[i] = new float[] {(i & 1) == 0 ? -r : r, (i & 2) == 0 ? -r : r, (i & 4) == 0 ? -r : r};
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        for (int[] f : faces) {
            for (int i : new int[] {f[0], f[1], f[2], f[0], f[2], f[3]}) b.addVertex(corners[i][0], corners[i][1], corners[i][2]);
        }
        return b.buildOrThrow();
    }
}
