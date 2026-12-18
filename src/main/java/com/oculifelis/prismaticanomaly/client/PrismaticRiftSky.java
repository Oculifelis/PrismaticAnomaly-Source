package com.oculifelis.prismaticanomaly.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
import com.fundamentum.moon.MoonsClient;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.config.PrismaticClientConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * The Prismatic Rift's own night sky: while a Choir of the Rift is out near the player, or the rift night event runs,
 * a dark violet sky with slow spectral ribbons, prism caustics, a wheel of rainbow shafts and coloured stars eases in
 * over the vanilla sky, and eases back out when the Choir dies or leaves. Drawn right after the vanilla sky as a cube
 * round the camera through {@code prismatic_anomaly:prismatic_sky}; under a shader pack into the pack's sky buffer.
 *
 * <p>Its look is read from {@code assets/prismatic_anomaly/skies/prismatic_rift.json}, so a resource pack can retune
 * it. The client option {@code skyTintEnabled} turns it off.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class PrismaticRiftSky {
    private static final Logger LOG = LoggerFactory.getLogger("PrismaticAnomaly");
    public static final ResourceLocation SETTINGS = PrismaticAnomalyMod.id("skies/prismatic_rift.json");

    private static ShaderInstance shader;
    private static Settings settings = Settings.DEFAULT;
    private static float alpha;
    private static float alphaO;
    private static boolean wanted;
    private static float flash;
    private static int flashColor;

    public static void flash(int rgb, float strength) {
        if (!PrismaticClientConfig.SKY_TINT_ENABLED.get()) return;
        flash = Math.max(flash, strength);
        flashColor = rgb;
    }

    private PrismaticRiftSky() {}

    public static void setShader(ShaderInstance s) {
        shader = s;
    }

    /** How far the sky has faded in, 0..1, this frame. */
    public static float alpha(float partialTick) {
        return alphaO + (alpha - alphaO) * partialTick;
    }

    /** True while the sky is at least partly shown; spell tints keep out of its way. */
    public static boolean showing() {
        return alpha > 0.0F;
    }

    // ---- settings (client resources) ----

    record Settings(float fadeSeconds, float speed, float opacity, float bands, float caustics, float shafts,
                    float stars, float horizon, float hueShift, float prismYaw, float prismHeight, int deep, int high,
                    float fogBlend, float bossRange, Set<ResourceLocation> bosses, Set<String> nightEvents) {
        static final Settings DEFAULT = new Settings(6.0F, 1.0F, 0.94F, 1.0F, 0.8F, 0.9F, 1.0F, 0.02F, 0.0F, 2.3F,
                0.55F, 0x07031A, 0x1C0B3A, 0.55F, 160.0F, Set.of(PrismaticAnomalyMod.id("the_choir_of_the_rift")),
                Set.of("prismatic_anomaly:prismatic_rift"));

        static Settings parse(JsonObject j) {
            Settings d = DEFAULT;
            return new Settings(
                    Math.max(0.25F, GsonHelper.getAsFloat(j, "fade_seconds", d.fadeSeconds)),
                    GsonHelper.getAsFloat(j, "speed", d.speed),
                    clamp01(GsonHelper.getAsFloat(j, "opacity", d.opacity)),
                    GsonHelper.getAsFloat(j, "bands", d.bands),
                    GsonHelper.getAsFloat(j, "caustics", d.caustics),
                    GsonHelper.getAsFloat(j, "shafts", d.shafts),
                    GsonHelper.getAsFloat(j, "stars", d.stars),
                    GsonHelper.getAsFloat(j, "horizon", d.horizon),
                    GsonHelper.getAsFloat(j, "hue_shift", d.hueShift),
                    GsonHelper.getAsFloat(j, "prism_yaw", d.prismYaw),
                    clamp01(GsonHelper.getAsFloat(j, "prism_height", d.prismHeight)),
                    colour(j, "deep", d.deep),
                    colour(j, "high", d.high),
                    clamp01(GsonHelper.getAsFloat(j, "fog_blend", d.fogBlend)),
                    GsonHelper.getAsFloat(j, "boss_range", d.bossRange),
                    ids(j, "bosses", d.bosses),
                    strings(j, "night_events", d.nightEvents));
        }

        private static int colour(JsonObject j, String key, int fallback) {
            if (!j.has(key)) {
                return fallback;
            }
            String s = GsonHelper.getAsString(j, key).trim();
            if (s.startsWith("#")) {
                s = s.substring(1);
            }
            try {
                return Integer.parseInt(s, 16) & 0xFFFFFF;
            } catch (NumberFormatException e) {
                LOG.warn("Prismatic rift sky: bad colour '{}' for {}", s, key);
                return fallback;
            }
        }

        private static Set<ResourceLocation> ids(JsonObject j, String key, Set<ResourceLocation> fallback) {
            if (!j.has(key)) {
                return fallback;
            }
            Set<ResourceLocation> out = new HashSet<>();
            for (JsonElement e : GsonHelper.getAsJsonArray(j, key)) {
                ResourceLocation id = ResourceLocation.tryParse(e.getAsString());
                if (id != null) {
                    out.add(id);
                }
            }
            return Set.copyOf(out);
        }

        private static Set<String> strings(JsonObject j, String key, Set<String> fallback) {
            if (!j.has(key)) {
                return fallback;
            }
            Set<String> out = new HashSet<>();
            JsonArray a = GsonHelper.getAsJsonArray(j, key);
            for (JsonElement e : a) {
                out.add(e.getAsString());
            }
            return Set.copyOf(out);
        }
    }

    /** Reads the sky's settings; called on every resource reload. */
    public static void reload(ResourceManager manager) {
        Optional<Resource> res = manager.getResource(SETTINGS);
        if (res.isEmpty()) {
            settings = Settings.DEFAULT;
            return;
        }
        try (Reader r = res.get().openAsReader()) {
            settings = Settings.parse(JsonParser.parseReader(r).getAsJsonObject());
        } catch (Exception e) {
            LOG.error("Prismatic rift sky settings failed to load; using the defaults", e);
            settings = Settings.DEFAULT;
        }
    }

    // ---- when it shows ----

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        alphaO = alpha;
        flash *= 0.79F;
        if (mc.level == null || mc.player == null) {
            alpha = 0.0F;
            alphaO = 0.0F;
            wanted = false;
            flash = 0;
            return;
        }
        // the rift night is checked every tick; the boss search walks every loaded entity, so only every fifth tick
        if (!PrismaticClientConfig.SKY_TINT_ENABLED.get()) {
            wanted = false;
        } else if (riftNight()) {
            wanted = true;
        } else if (mc.level.getGameTime() % 5 == 0) {
            wanted = bossNearby(mc);
        }
        // eased both ways over fade_seconds, a little per tick, so the sky never pops in
        float step = 1.0F / (20.0F * settings.fadeSeconds());
        alpha = wanted ? Math.min(1.0F, alpha + step) : Math.max(0.0F, alpha - step);
    }

    private static boolean riftNight() {
        String ev = MoonsClient.event();
        return ev != null && settings.nightEvents().contains(ev);
    }

    private static boolean bossNearby(Minecraft mc) {
        double range = settings.bossRange();
        double r2 = range * range;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof LivingEntity living && living.isAlive() && !living.isRemoved()
                    && settings.bosses().contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()))
                    && e.distanceToSqr(mc.player) <= r2) {
                return true;
            }
        }
        return false;
    }

    // ---- drawing ----

    private static float smooth(float a) {
        return a * a * (3.0F - 2.0F * a);
    }

    private static float seconds() {
        return (float) (Util.getMillis() % 10_000_000L / 1000.0);
    }

    @SubscribeEvent
    public static void stage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || shader == null) {
            return;
        }
        float a = Math.max(smooth(alpha(event.getPartialTick().getGameTimeDeltaPartialTick(false))), flash);
        if (a <= 0.001F || !PrismaticClientConfig.SKY_TINT_ENABLED.get()) {
            return;
        }
        Settings s = settings;
        Matrix4f params = new Matrix4f(
                seconds(), a, s.speed(), s.opacity(),
                s.bands(), s.caustics(), s.shafts(), s.stars(),
                s.horizon(), s.hueShift(), s.prismYaw(), s.prismHeight(),
                0.0F, 0.0F, 0.0F, 0.0F);
        shader.safeGetUniform("Params").set(params);
        shader.safeGetUniform("Deep").set(r(s.deep()), g(s.deep()), b(s.deep()), 1.0F);
        float glow = flash * 0.82F;
        shader.safeGetUniform("High").set(r(s.high()) * (1 - glow) + r(flashColor) * glow,
                g(s.high()) * (1 - glow) + g(flashColor) * glow,
                b(s.high()) * (1 - glow) + b(flashColor) * glow, 1.0F);

        boolean pack = IrisSky.bind();
        // the sky stage runs before the level's view matrix is on the stack: put the camera's turn there for this draw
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
        if (pack) {
            IrisSky.unbind();
        }
    }

    /** The horizon haze leans toward the rift night's violet as the sky fades in, never all at once. */
    @SubscribeEvent(receiveCanceled = true)
    public static void fog(ViewportEvent.ComputeFogColor event) {
        float a = smooth(alpha((float) event.getPartialTick()));
        if (a <= 0.001F || !PrismaticClientConfig.SKY_TINT_ENABLED.get()) {
            return;
        }
        Settings s = settings;
        float k = a * s.fogBlend();
        int c = s.high();
        event.setRed(event.getRed() * (1.0F - k) + r(c) * k);
        event.setGreen(event.getGreen() * (1.0F - k) + g(c) * k);
        event.setBlue(event.getBlue() * (1.0F - k) + b(c) * k);
    }

    private static float r(int c) { return (c >> 16 & 255) / 255.0F; }
    private static float g(int c) { return (c >> 8 & 255) / 255.0F; }
    private static float b(int c) { return (c & 255) / 255.0F; }

    private static float clamp01(float x) {
        return Math.max(0.0F, Math.min(1.0F, x));
    }

    /** Six faces 100 blocks out, two triangles each. */
    private static MeshData cube() {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        float r = 100.0F;
        float[][] corners = new float[8][];
        for (int i = 0; i < 8; i++) {
            corners[i] = new float[] {(i & 1) == 0 ? -r : r, (i & 2) == 0 ? -r : r, (i & 4) == 0 ? -r : r};
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        for (int[] f : faces) {
            for (int i : new int[] {f[0], f[1], f[2], f[0], f[2], f[3]}) {
                b.addVertex(corners[i][0], corners[i][1], corners[i][2]);
            }
        }
        return b.buildOrThrow();
    }
}
