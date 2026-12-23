package com.oculifelis.prismaticanomaly.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A creature model read from {@code assets/prismatic_anomaly/kit_models/<name>.json}: a part tree in vanilla model
 * space (pixels, y down, ground at y = 24, angles in radians applied z then y then x) with box-uv cubes, plus baked
 * clips as linear keys added to the rest pose. Each cube is flagged when it has glowing texels ({@code g}) and when it
 * is one of the creature's lit pieces ({@code l}), so the glow passes only draw what can glow.
 *
 * <p>A model holds one live pose. The renderer resets it, applies clips and its own motion, then draws it; models are
 * shared, so pose and draw within one render call.
 */
public final class KitModel {
    public enum Layer { ALL, GLOWING, LIT }

    private static final Map<String, KitModel> CACHE = new ConcurrentHashMap<>();
    private static final java.util.Set<String> FAILED = ConcurrentHashMap.newKeySet();

    public final String name;
    public final int sheetW, sheetH;
    private final String[] names;
    private final int[] parent;
    private final int[][] children;
    private final int[] roots;
    private final float[] px, py, pz, rx, ry, rz;
    /**
     * Each part's faces baked once at load from the vanilla cube geometry: per quad the outward normal then four corners
     * (x, y, z, u, v), positions in blocks. Faces buried inside another cube of the same part are dropped, since every
     * texel is opaque and they can never be seen.
     */
    private final float[][] all, glowing, lit;
    private final boolean[] litBelow, glowBelow;
    private static final int QUAD = 3 + 4 * 5;
    private final Map<String, Integer> index = new HashMap<>();
    private final Map<String, Clip> clips = new HashMap<>();

    // live pose
    public final float[] x, y, z, xRot, yRot, zRot, sx, sy, sz;
    public final boolean[] visible;
    /** Offsets in root space (pixels, model axes), applied after the part's own pose; see {@link #displace}. */
    private final float[] ox, oy, oz;
    private final boolean[] displaced;
    private boolean anyDisplaced;

    /** Called per part (only those marked with {@link #markDisplaceable}) with its rest-root position, in pixels. */
    public interface Displacer {
        void offset(int part, float x, float y, float z, Vector3f out);
    }

    private Displacer displacer;
    private boolean[] displaceable;

    /** The model, read once per resource reload; null if the file is missing or broken. */
    public static KitModel get(String name) {
        KitModel m = CACHE.get(name);
        if (m != null) return m;
        // a missing or broken file is tried once per reload, not once per frame
        if (FAILED.contains(name)) return null;
        m = load(Minecraft.getInstance().getResourceManager(), name);
        if (m != null) CACHE.put(name, m);
        else FAILED.add(name);
        return m;
    }

    public static void clear(ResourceManager manager) {
        CACHE.clear();
        FAILED.clear();
    }

    private static KitModel load(ResourceManager manager, String name) {
        ResourceLocation at = PrismaticAnomalyMod.id("kit_models/" + name + ".json");
        Optional<Resource> res = manager.getResource(at);
        if (res.isEmpty()) {
            PrismaticAnomalyMod.LOGGER.error("Missing creature model {}", at);
            return null;
        }
        try (Reader r = res.get().openAsReader()) {
            return new KitModel(name, JsonParser.parseReader(r).getAsJsonObject());
        } catch (Exception e) {
            PrismaticAnomalyMod.LOGGER.error("Creature model {} failed to load", at, e);
            return null;
        }
    }

    private KitModel(String name, JsonObject j) {
        this.name = name;
        JsonArray sheet = j.getAsJsonArray("sheet");
        sheetW = sheet.get(0).getAsInt();
        sheetH = sheet.get(1).getAsInt();
        JsonArray ps = j.getAsJsonArray("parts");
        int n = ps.size();
        names = new String[n];
        parent = new int[n];
        px = new float[n]; py = new float[n]; pz = new float[n];
        rx = new float[n]; ry = new float[n]; rz = new float[n];
        all = new float[n][];
        List<List<Integer>> kids = new ArrayList<>();
        List<Integer> rootList = new ArrayList<>();
        glowing = new float[n][];
        lit = new float[n][];
        EnumSet<Direction> faces = EnumSet.allOf(Direction.class);
        Recorder rec = new Recorder();
        PoseStack.Pose identity = new PoseStack().last();
        for (int i = 0; i < n; i++) {
            JsonObject p = ps.get(i).getAsJsonObject();
            names[i] = p.get("name").getAsString();
            index.put(names[i], i);
            kids.add(new ArrayList<>());
            float[] piv = floats(p.getAsJsonArray("pivot"));
            float[] rot = floats(p.getAsJsonArray("rot"));
            px[i] = piv[0]; py[i] = piv[1]; pz[i] = piv[2];
            rx[i] = rot[0]; ry[i] = rot[1]; rz[i] = rot[2];
            JsonArray cs = p.getAsJsonArray("cubes");
            int m = cs.size();
            float[][] quads = new float[m][];
            float[][] boxes = new float[m][];
            boolean[] isGlow = new boolean[m], isLit = new boolean[m];
            for (int k = 0; k < m; k++) {
                JsonObject c = cs.get(k).getAsJsonObject();
                float[] o = floats(c.getAsJsonArray("origin"));
                float[] sz = floats(c.getAsJsonArray("size"));
                float[] uv = floats(c.getAsJsonArray("uv"));
                float inf = c.has("inflate") ? c.get("inflate").getAsFloat() : 0;
                ModelPart.Cube cube = new ModelPart.Cube((int) uv[0], (int) uv[1], o[0], o[1], o[2], sz[0], sz[1], sz[2],
                        inf, inf, inf, false, sheetW, sheetH, faces);
                // the exact vanilla corners, uvs and normals, read back through a recording consumer
                rec.reset();
                cube.compile(identity, rec, 0, 0, -1);
                quads[k] = rec.quads();
                boxes[k] = new float[] {(o[0] - inf) / 16, (o[1] - inf) / 16, (o[2] - inf) / 16,
                        (o[0] + sz[0] + inf) / 16, (o[1] + sz[1] + inf) / 16, (o[2] + sz[2] + inf) / 16};
                isGlow[k] = !c.has("g") || c.get("g").getAsInt() != 0;
                isLit[k] = c.has("l") && c.get("l").getAsInt() != 0;
            }
            all[i] = bake(quads, boxes, null);
            glowing[i] = bake(quads, boxes, isGlow);
            lit[i] = bake(quads, boxes, isLit);
        }
        for (int i = 0; i < n; i++) {
            JsonElement pe = ps.get(i).getAsJsonObject().get("parent");
            Integer pi = pe == null || pe.isJsonNull() ? null : index.get(pe.getAsString());
            parent[i] = pi == null ? -1 : pi;
            if (pi == null) rootList.add(i);
            else kids.get(pi).add(i);
        }
        children = new int[n][];
        for (int i = 0; i < n; i++) children[i] = kids.get(i).stream().mapToInt(Integer::intValue).toArray();
        litBelow = new boolean[n];
        glowBelow = new boolean[n];
        for (int i = 0; i < n; i++) {
            for (int up = i; up >= 0; up = parent[up]) {
                if (lit[i].length > 0) litBelow[up] = true;
                if (glowing[i].length > 0) glowBelow[up] = true;
            }
        }
        roots = rootList.stream().mapToInt(Integer::intValue).toArray();
        x = new float[n]; y = new float[n]; z = new float[n];
        xRot = new float[n]; yRot = new float[n]; zRot = new float[n];
        sx = new float[n]; sy = new float[n]; sz = new float[n];
        visible = new boolean[n];
        ox = new float[n]; oy = new float[n]; oz = new float[n];
        displaced = new boolean[n];
        if (j.has("clips")) {
            for (Map.Entry<String, JsonElement> e : j.getAsJsonObject("clips").entrySet()) {
                clips.put(e.getKey(), new Clip(this, e.getValue().getAsJsonObject()));
            }
        }
        reset();
    }

    private static float[] floats(JsonArray a) {
        float[] out = new float[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsFloat();
        return out;
    }

    // ---------------------------------------------------------------- lookup

    public int size() { return names.length; }
    public String partName(int i) { return names[i]; }
    public int parentOf(int i) { return parent[i]; }

    /** Index of a part, or -1. */
    public int part(String name) {
        Integer i = index.get(name);
        return i == null ? -1 : i;
    }

    /** All parts whose name starts with the prefix. */
    public int[] parts(String prefix) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < names.length; i++) if (names[i].startsWith(prefix)) out.add(i);
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    public boolean hasClip(String clip) {
        return clips.containsKey(clip);
    }

    public float clipLength(String clip) {
        Clip c = clips.get(clip);
        return c == null ? 0 : c.length;
    }

    /** Rest pivot of a part relative to its parent, pixels. */
    public float restX(int i) { return px[i]; }
    public float restY(int i) { return py[i]; }
    public float restZ(int i) { return pz[i]; }

    // ---------------------------------------------------------------- posing

    public void reset() {
        System.arraycopy(px, 0, x, 0, px.length);
        System.arraycopy(py, 0, y, 0, py.length);
        System.arraycopy(pz, 0, z, 0, pz.length);
        System.arraycopy(rx, 0, xRot, 0, rx.length);
        System.arraycopy(ry, 0, yRot, 0, ry.length);
        System.arraycopy(rz, 0, zRot, 0, rz.length);
        java.util.Arrays.fill(sx, 1);
        java.util.Arrays.fill(sy, 1);
        java.util.Arrays.fill(sz, 1);
        java.util.Arrays.fill(visible, true);
        displacer = null;
    }

    /** Adds a clip at the given time (seconds) with a weight; loops wrap, one-shots hold their last frame. */
    public void apply(String clip, float seconds, float weight) {
        Clip c = clips.get(clip);
        if (c != null && weight > 0.001F) c.apply(this, seconds, weight);
    }

    /** Faces this part draws (after the buried ones were dropped). */
    public int cubeCount(int i) {
        return all[i].length / QUAD;
    }

    public boolean displaceMarked() {
        return displaceable != null;
    }

    /** Which parts the displacer may move; call once after loading. */
    public void markDisplaceable(boolean[] mask) {
        this.displaceable = mask;
    }

    /** Use this displacer for the next draw (reset clears it). */
    public void displace(Displacer d) {
        this.displacer = d;
    }

    // ---------------------------------------------------------------- drawing

    private final Matrix4f rootMat = new Matrix4f();
    private final Matrix4f rootInv = new Matrix4f();
    private final Matrix4f rel = new Matrix4f();
    private final Matrix4f held = new Matrix4f();
    private final Vector3f tmp = new Vector3f();
    private final Quaternionf q = new Quaternionf();

    public void render(PoseStack pose, VertexConsumer out, int light, int overlay, int argb, Layer layer) {
        rootMat.set(pose.last().pose());
        rootMat.invert(rootInv);
        anyDisplaced = displacer != null && displaceable != null;
        for (int r : roots) draw(r, pose, out, light, overlay, argb, layer);
    }

    private void draw(int i, PoseStack pose, VertexConsumer out, int light, int overlay, int argb, Layer layer) {
        if (!visible[i]) return;
        // nothing of this layer anywhere below: skip the whole branch
        if (layer == Layer.LIT && !litBelow[i] || layer == Layer.GLOWING && !glowBelow[i]) return;
        pose.pushPose();
        pose.translate(x[i] / 16.0F, y[i] / 16.0F, z[i] / 16.0F);
        if (xRot[i] != 0 || yRot[i] != 0 || zRot[i] != 0) pose.mulPose(q.rotationZYX(zRot[i], yRot[i], xRot[i]));
        if (sx[i] != 1 || sy[i] != 1 || sz[i] != 1) pose.scale(sx[i], sy[i], sz[i]);
        float[] cubes = layer == Layer.ALL ? all[i] : layer == Layer.GLOWING ? glowing[i] : lit[i];
        boolean moved = false;
        if (anyDisplaced && displaceable[i] && cubes.length > 0) {
            // the part's place in root space, then the displacer's root-space offset in front of it; only this part's
            // own cubes move, its children get their own offsets
            rel.set(rootInv).mul(pose.last().pose());
            rel.getTranslation(tmp);
            float bx = tmp.x * 16, by = tmp.y * 16, bz = tmp.z * 16;
            tmp.zero();
            displacer.offset(i, bx, by, bz, tmp);
            if (tmp.x != 0 || tmp.y != 0 || tmp.z != 0) {
                held.set(pose.last().pose());
                pose.last().pose().set(rootMat).translate(tmp.x / 16, tmp.y / 16, tmp.z / 16).mul(rel);
                moved = true;
            }
        }
        if (cubes.length > 0) emit(pose.last(), cubes, out, light, overlay, argb);
        if (moved) pose.last().pose().set(held);
        for (int c : children[i]) draw(c, pose, out, light, overlay, argb, layer);
        pose.popPose();
    }

    private final Vector3f nrm = new Vector3f();
    private final float[] axisN = new float[18];

    /**
     * Writes a part's baked faces. Faces turned away from the camera are skipped: the boxes are closed and fully opaque,
     * so a back face is always hidden behind the box's own front, and the picture is the same with half the vertices.
     * Render poses are camera-relative, so the camera sits at the origin.
     */
    private void emit(PoseStack.Pose last, float[] q, VertexConsumer out, int light, int overlay, int argb) {
        Matrix4f m = last.pose();
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m10 = m.m10(), m11 = m.m11(), m12 = m.m12(),
                m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m30 = m.m30(), m31 = m.m31(), m32 = m.m32();
        // cube faces are axis-aligned in the part's space: turn the six axes once per part, not once per face
        float[] an = axisN;
        for (int k = 0; k < 6; k++) {
            last.transformNormal(k == 0 ? 1 : k == 1 ? -1 : 0, k == 2 ? 1 : k == 3 ? -1 : 0, k == 4 ? 1 : k == 5 ? -1 : 0, nrm);
            an[k * 3] = nrm.x;
            an[k * 3 + 1] = nrm.y;
            an[k * 3 + 2] = nrm.z;
        }
        for (int b = 0; b < q.length; b += QUAD) {
            float qx = q[b], qy = q[b + 1], qz = q[b + 2];
            int axis = qx > 0.5F ? 0 : qx < -0.5F ? 1 : qy > 0.5F ? 2 : qy < -0.5F ? 3 : qz > 0.5F ? 4 : 5;
            float nx = an[axis * 3], ny = an[axis * 3 + 1], nz = an[axis * 3 + 2];
            float x0 = q[b + 3], y0 = q[b + 4], z0 = q[b + 5];
            float wx = m00 * x0 + m10 * y0 + m20 * z0 + m30;
            float wy = m01 * x0 + m11 * y0 + m21 * z0 + m31;
            float wz = m02 * x0 + m12 * y0 + m22 * z0 + m32;
            if (nx * wx + ny * wy + nz * wz > 0) continue;
            for (int v = 0; v < 4; v++) {
                int a = b + 3 + v * 5;
                float x = q[a], y = q[a + 1], z = q[a + 2];
                out.addVertex(m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31,
                        m02 * x + m12 * y + m22 * z + m32, argb, q[a + 3], q[a + 4], overlay, light, nx, ny, nz);
            }
        }
    }

    /** The kept faces of the chosen cubes (all when {@code pick} is null) as one flat array. */
    private static float[] bake(float[][] quads, float[][] boxes, boolean[] pick) {
        int count = 0;
        float[][] keep = new float[quads.length][];
        for (int k = 0; k < quads.length; k++) {
            if (pick != null && !pick[k]) continue;
            float[] q = quads[k];
            float[] kept = new float[q.length];
            int len = 0;
            for (int b = 0; b < q.length; b += QUAD) {
                if (buried(q, b, boxes, k)) continue;
                System.arraycopy(q, b, kept, len, QUAD);
                len += QUAD;
            }
            keep[k] = java.util.Arrays.copyOf(kept, len);
            count += len;
        }
        float[] outArr = new float[count];
        int at = 0;
        for (float[] k : keep) {
            if (k == null) continue;
            System.arraycopy(k, 0, outArr, at, k.length);
            at += k.length;
        }
        return outArr;
    }

    /** True when all four corners of the face lie inside one other box of the same part (with a hair of margin). */
    private static boolean buried(float[] q, int b, float[][] boxes, int self) {
        final float e = 1.0E-4F;
        outer:
        for (int k = 0; k < boxes.length; k++) {
            if (k == self) continue;
            float[] bx = boxes[k];
            for (int v = 0; v < 4; v++) {
                int a = b + 3 + v * 5;
                float x = q[a], y = q[a + 1], z = q[a + 2];
                if (x <= bx[0] + e || x >= bx[3] - e || y <= bx[1] + e || y >= bx[4] - e || z <= bx[2] + e || z >= bx[5] - e) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }

    /** Catches what a vanilla cube writes: per quad the normal and four corners with their uvs. */
    private static final class Recorder implements VertexConsumer {
        private float[] data = new float[6 * QUAD];
        private int quad = -1, corner = 4;

        void reset() {
            quad = -1;
            corner = 4;
        }

        float[] quads() {
            return java.util.Arrays.copyOf(data, (quad + 1) * QUAD);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (corner == 4) {
                quad++;
                corner = 0;
                if ((quad + 1) * QUAD > data.length) data = java.util.Arrays.copyOf(data, data.length * 2);
            }
            int a = quad * QUAD + 3 + corner * 5;
            data[a] = x;
            data[a + 1] = y;
            data[a + 2] = z;
            corner++;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            int a = quad * QUAD + 3 + (corner - 1) * 5;
            data[a + 3] = u;
            data[a + 4] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            int a = quad * QUAD;
            data[a] = x;
            data[a + 1] = y;
            data[a + 2] = z;
            return this;
        }
    }

    /** World-ish position (blocks, root space with y down from the model origin) of a part in the current pose. */
    public Vector3f locate(int part, Vector3f out) {
        // walk the chain from the root
        int[] chain = new int[64];
        int n = 0;
        for (int i = part; i >= 0 && n < chain.length; i = parent[i]) chain[n++] = i;
        Matrix4f m = new Matrix4f();
        for (int k = n - 1; k >= 0; k--) {
            int i = chain[k];
            m.translate(x[i] / 16.0F, y[i] / 16.0F, z[i] / 16.0F);
            if (xRot[i] != 0 || yRot[i] != 0 || zRot[i] != 0) m.rotate(q.rotationZYX(zRot[i], yRot[i], xRot[i]));
            m.scale(sx[i], sy[i], sz[i]);
        }
        return m.getTranslation(out);
    }

    // ---------------------------------------------------------------- clips

    private static final class Clip {
        final float length;
        final boolean loop;
        final int[] bones;
        final float[][] rotT, rotV, moveT, moveV, scaleT, scaleV;

        Clip(KitModel m, JsonObject j) {
            length = j.get("length").getAsFloat();
            loop = j.get("loop").getAsBoolean();
            JsonObject b = j.getAsJsonObject("bones");
            List<Integer> ids = new ArrayList<>();
            List<float[][]> rot = new ArrayList<>(), move = new ArrayList<>(), scale = new ArrayList<>();
            for (Map.Entry<String, JsonElement> e : b.entrySet()) {
                int i = m.part(e.getKey());
                if (i < 0) continue;
                ids.add(i);
                JsonObject ch = e.getValue().getAsJsonObject();
                rot.add(keys(ch, "rot"));
                move.add(keys(ch, "move"));
                scale.add(keys(ch, "scale"));
            }
            bones = ids.stream().mapToInt(Integer::intValue).toArray();
            int n = bones.length;
            rotT = new float[n][]; rotV = new float[n][];
            moveT = new float[n][]; moveV = new float[n][];
            scaleT = new float[n][]; scaleV = new float[n][];
            for (int k = 0; k < n; k++) {
                rotT[k] = rot.get(k)[0]; rotV[k] = rot.get(k)[1];
                moveT[k] = move.get(k)[0]; moveV[k] = move.get(k)[1];
                scaleT[k] = scale.get(k)[0]; scaleV[k] = scale.get(k)[1];
            }
        }

        private static float[][] keys(JsonObject ch, String key) {
            if (!ch.has(key)) return new float[][] {null, null};
            JsonArray a = ch.getAsJsonArray(key);
            float[] t = new float[a.size()];
            float[] v = new float[a.size() * 3];
            for (int i = 0; i < a.size(); i++) {
                JsonArray k = a.get(i).getAsJsonArray();
                t[i] = k.get(0).getAsFloat();
                v[i * 3] = k.get(1).getAsFloat();
                v[i * 3 + 1] = k.get(2).getAsFloat();
                v[i * 3 + 2] = k.get(3).getAsFloat();
            }
            return new float[][] {t, v};
        }

        void apply(KitModel m, float seconds, float w) {
            float t = loop ? (length > 0 ? seconds % length : 0) : Math.min(seconds, length);
            if (t < 0) t += length;
            float[] v = new float[3];
            for (int k = 0; k < bones.length; k++) {
                int i = bones[k];
                if (sample(rotT[k], rotV[k], t, v)) {
                    m.xRot[i] += v[0] * w * ((float) Math.PI / 180F);
                    m.yRot[i] += v[1] * w * ((float) Math.PI / 180F);
                    m.zRot[i] += v[2] * w * ((float) Math.PI / 180F);
                }
                if (sample(moveT[k], moveV[k], t, v)) {
                    m.x[i] += v[0] * w;
                    m.y[i] += v[1] * w;
                    m.z[i] += v[2] * w;
                }
                if (sample(scaleT[k], scaleV[k], t, v)) {
                    m.sx[i] *= 1 + (v[0] - 1) * w;
                    m.sy[i] *= 1 + (v[1] - 1) * w;
                    m.sz[i] *= 1 + (v[2] - 1) * w;
                }
            }
        }

        private static boolean sample(float[] t, float[] v, float at, float[] out) {
            if (t == null || t.length == 0) return false;
            if (t.length == 1 || at <= t[0]) {
                out[0] = v[0]; out[1] = v[1]; out[2] = v[2];
                return true;
            }
            int n = t.length;
            if (at >= t[n - 1]) {
                out[0] = v[(n - 1) * 3]; out[1] = v[(n - 1) * 3 + 1]; out[2] = v[(n - 1) * 3 + 2];
                return true;
            }
            int lo = 0, hi = n - 1;
            while (hi - lo > 1) {
                int mid = (lo + hi) >>> 1;
                if (t[mid] <= at) lo = mid; else hi = mid;
            }
            float f = (at - t[lo]) / Math.max(1.0E-6F, t[hi] - t[lo]);
            for (int c = 0; c < 3; c++) out[c] = v[lo * 3 + c] + (v[hi * 3 + c] - v[lo * 3 + c]) * f;
            return true;
        }
    }
}
