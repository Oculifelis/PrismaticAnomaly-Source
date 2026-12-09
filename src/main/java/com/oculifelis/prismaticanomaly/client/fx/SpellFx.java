package com.oculifelis.prismaticanomaly.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticRenderTypes;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-side spell motes: textured camera-facing glows with their own motion, colour drift,
 * twinkle and long eased fades. Every spell builds its own set from {@link SpellFxPresets}.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class SpellFx {
    public static final ResourceLocation SOFT = tex("mote_soft");
    public static final ResourceLocation STAR = tex("mote_star");
    public static final ResourceLocation SHARD = tex("mote_shard");
    public static final ResourceLocation HAZE = tex("mote_haze");
    public static final ResourceLocation RING = tex("mote_ring");
    public static final ResourceLocation FLASH = tex("mote_flash");
    public static final ResourceLocation FEATHER = tex("mote_feather");
    public static final ResourceLocation PETAL = tex("mote_petal");
    public static final ResourceLocation ARC = tex("mote_arc");
    public static final ResourceLocation WISP = tex("mote_wisp");

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(PrismaticAnomalyMod.MOD_ID, "textures/fx/" + name + ".png");
    }

    public enum Facing { CAMERA, STRETCH, FLAT }

    private static final int MAX_MOTES = 4000;
    private static final List<Mote> MOTES = new ArrayList<>();
    public static final RandomSource RNG = RandomSource.create();

    public static final class Mote {
        double x, y, z, px, py, pz, vx, vy, vz;
        double ax, ay, az; float pull;
        float drag = 0.92F, gravity = 0.0F;
        float size0 = 0.2F, size1 = 0.0F, stretch = 1.0F;
        int rgb0 = 0xFFFFFF, rgb1 = -1; float hueSpeed = 0.0F, huePhase = 0.0F;
        float alpha = 1.0F, fadeIn = 0.0F, holdFrac = 0.15F;
        float twinkle = 0.0F, twinkleFreq = 0.6F, phase;
        float spin, spinVel;
        int age, life = 20;
        ResourceLocation texture = SOFT;
        boolean additive = true;
        Facing facing = Facing.CAMERA;

        public Mote vel(double x, double y, double z) { vx = x; vy = y; vz = z; return this; }
        public Mote vel(Vec3 v) { return vel(v.x, v.y, v.z); }
        public Mote drag(float d) { drag = d; return this; }
        public Mote gravity(float g) { gravity = g; return this; }
        public Mote size(float from, float to) { size0 = from; size1 = to; return this; }
        public Mote stretch(float s) { stretch = s; facing = Facing.STRETCH; return this; }
        public Mote color(int rgb) { rgb0 = rgb; rgb1 = -1; return this; }
        public Mote color(int from, int to) { rgb0 = from; rgb1 = to; return this; }
        public Mote rainbow(float speed, float phase0) { hueSpeed = speed; huePhase = phase0; return this; }
        public Mote alpha(float a) { alpha = a; return this; }
        public Mote fadeIn(float ticks) { fadeIn = ticks; return this; }
        public Mote hold(float frac) { holdFrac = frac; return this; }
        public Mote twinkle(float amount, float freq) { twinkle = amount; twinkleFreq = freq; return this; }
        public Mote spin(float start, float perTick) { spin = start; spinVel = perTick; return this; }
        public Mote life(int ticks) { life = Math.max(1, ticks); return this; }
        public Mote tex(ResourceLocation t) { texture = t; return this; }
        public Mote smoke() { additive = false; return this; }
        public Mote flat() { facing = Facing.FLAT; return this; }
        public Mote attract(Vec3 to, float strength) { ax = to.x; ay = to.y; az = to.z; pull = strength; return this; }
    }

    public static Mote mote(double x, double y, double z) {
        Mote m = new Mote();
        m.x = m.px = x; m.y = m.py = y; m.z = m.pz = z;
        m.phase = RNG.nextFloat() * 6.283F;
        if (MOTES.size() < MAX_MOTES) MOTES.add(m);
        return m;
    }

    public static Mote mote(Vec3 p) { return mote(p.x, p.y, p.z); }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { MOTES.clear(); return; }
        if (mc.isPaused()) return;
        for (int i = MOTES.size() - 1; i >= 0; i--) {
            Mote m = MOTES.get(i);
            if (++m.age >= m.life) { MOTES.remove(i); continue; }
            m.px = m.x; m.py = m.y; m.pz = m.z;
            if (m.pull != 0.0F) {
                double dx = m.ax - m.x, dy = m.ay - m.y, dz = m.az - m.z;
                double d = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-4;
                m.vx += dx / d * m.pull; m.vy += dy / d * m.pull; m.vz += dz / d * m.pull;
            }
            m.vy -= m.gravity;
            m.vx *= m.drag; m.vy *= m.drag; m.vz *= m.drag;
            m.x += m.vx; m.y += m.vy; m.z += m.vz;
            m.spin += m.spinVel;
        }
    }

    /** Smooth envelope: ease in, hold, then a long smoothstep tail so nothing ever cuts out. */
    private static float envelope(Mote m, float age) {
        float in = m.fadeIn <= 0.0F ? 1.0F : PrismaticFxHelper.clamp01(age / m.fadeIn);
        in = in * in * (3.0F - 2.0F * in);
        float t = PrismaticFxHelper.clamp01(age / m.life);
        float out = t <= m.holdFrac ? 1.0F : 1.0F - PrismaticFxHelper.clamp01((t - m.holdFrac) / (1.0F - m.holdFrac));
        out = out * out * (3.0F - 2.0F * out);
        return in * out;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || MOTES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Camera cam = event.getCamera();
        Vec3 c = cam.getPosition();
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack ps = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Quaternionf camRot = cam.rotation();
        Quaternionf invCam = new Quaternionf(camRot).conjugate();
        Vector3f tmp = new Vector3f();

        ps.pushPose();
        for (Mote m : MOTES) {
            float age = m.age + pt;
            float env = envelope(m, age);
            if (env <= 0.003F) continue;
            float tw = m.twinkle <= 0.0F ? 1.0F : 1.0F - m.twinkle * (0.5F + 0.5F * (float) Math.sin(age * m.twinkleFreq + m.phase));
            float a = m.alpha * env * tw;
            float t = PrismaticFxHelper.clamp01(age / m.life);
            float size = m.size0 + (m.size1 - m.size0) * (1.0F - (1.0F - t) * (1.0F - t));
            int rgb = m.hueSpeed != 0.0F ? PrismaticFxHelper.rainbowRgb(m.huePhase + age * m.hueSpeed)
                    : m.rgb1 >= 0 ? lerpRgb(m.rgb0, m.rgb1, t) : m.rgb0;
            double x = m.px + (m.x - m.px) * pt - c.x;
            double y = m.py + (m.y - m.py) * pt - c.y;
            double z = m.pz + (m.z - m.pz) * pt - c.z;

            ps.pushPose();
            ps.translate(x, y, z);
            float sx = size, sy = size;
            if (m.facing == Facing.FLAT) {
                ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90.0F));
                ps.mulPose(com.mojang.math.Axis.ZP.rotation(m.spin));
            } else {
                ps.mulPose(camRot);
                float roll = m.spin;
                if (m.facing == Facing.STRETCH) {
                    tmp.set((float) m.vx, (float) m.vy, (float) m.vz);
                    invCam.transform(tmp);
                    if (tmp.x * tmp.x + tmp.y * tmp.y > 1e-6F) roll = (float) Math.atan2(tmp.y, tmp.x) - (float) (Math.PI / 2.0);
                    sy = size * m.stretch;
                }
                ps.mulPose(com.mojang.math.Axis.ZP.rotation(roll));
            }
            RenderType type = m.additive ? PrismaticRenderTypes.additiveGlow(m.texture) : PrismaticRenderTypes.translucentGlow(m.texture);
            quad(buffers.getBuffer(type), ps.last(), sx, sy, rgb, a);
            ps.popPose();
        }
        ps.popPose();
        buffers.endBatch();
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, float hx, float hy, int rgb, float alpha) {
        Matrix4f mat = pose.pose();
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int a = Math.max(0, Math.min(255, (int) (alpha * 255.0F)));
        vc.addVertex(mat, -hx, -hy, 0).setColor(r, g, b, a).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
        vc.addVertex(mat, hx, -hy, 0).setColor(r, g, b, a).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
        vc.addVertex(mat, hx, hy, 0).setColor(r, g, b, a).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
        vc.addVertex(mat, -hx, hy, 0).setColor(r, g, b, a).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    }

    public static int lerpRgb(int c0, int c1, float t) {
        int r = (int) (((c0 >> 16) & 0xFF) * (1 - t) + ((c1 >> 16) & 0xFF) * t);
        int g = (int) (((c0 >> 8) & 0xFF) * (1 - t) + ((c1 >> 8) & 0xFF) * t);
        int b = (int) ((c0 & 0xFF) * (1 - t) + (c1 & 0xFF) * t);
        return (r << 16) | (g << 8) | b;
    }

    private SpellFx() {}
}
