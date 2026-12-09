package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.shader.PrismaticShaders;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * The Spectrum Longbow: its baked limb model for the current draw stage, then the string drawn in code as a thin
 * camera-facing ribbon with the prismatic_bow_string shader (a smooth core with soft edges and a slow spectrum drift),
 * so the string has no pixel texture. The string runs through the same points the limb models were built with
 * (tools/retexture/heldmodels.py longbow()), so it meets the nocks and the arrow at every stage.
 *
 * <p>The item model is the normal json bow with its pull overrides, wrapped by {@link Model} so it renders through
 * this class. The wrapper's overrides resolve the draw stage the vanilla way (they see the entity) and hand the stage
 * model to the renderer just before it draws.</p>
 */
public class SpectrumLongbowRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ModelResourceLocation MODEL = ModelResourceLocation.inventory(PrismaticAnomalyMod.id("spectrum_longbow"));

    /** String points in model pixels, upper tip first: at rest, then pulling_0, pulling_1, pulling_2. */
    private static final float[][][] STRING = {
            {{13.8F, 14.2F}, {1.8F, 2.2F}},
            {{13.7F, 13.825F}, {9.4929F, 6.5071F}, {2.175F, 2.3F}},
            {{13.63F, 13.5625F}, {10.3669F, 5.6332F}, {2.4375F, 2.37F}},
            {{13.56F, 13.3F}, {11.2408F, 4.7592F}, {2.7F, 2.44F}},
    };
    /** Full ribbon width (core plus glow) in model pixels; the shader keeps the bright core to a quarter of it. */
    private static final float WIDTH = 0.72F;
    private static final float Z = 8.0F;

    @Nullable private static BakedModel restBody;
    private static ItemStack lastStack = ItemStack.EMPTY;
    @Nullable private static BakedModel lastBody;
    private static int lastStage = -1;

    public SpectrumLongbowRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        BakedModel body = restBody;
        int stage = -1;
        if (stack == lastStack && lastBody != null) {
            body = lastBody;
            stage = lastStage;
        }
        if (body != null) {
            ItemRenderer items = Minecraft.getInstance().getItemRenderer();
            for (RenderType type : body.getRenderTypes(stack, true)) {
                items.renderModelLists(body, stack, light, overlay, pose, ItemRenderer.getFoilBuffer(buffers, type, true, stack.hasFoil()));
            }
        }
        renderString(pose, buffers, STRING[stage + 1]);
    }

    /** The draw stage the json overrides pick: -1 at rest, then 0, 1, 2 at pull 0, 0.65, 0.9. */
    private static int stage(ItemStack stack, @Nullable LivingEntity entity) {
        if (entity == null || !entity.isUsingItem() || entity.getUseItem() != stack) {
            return -1;
        }
        float pull = (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20.0F;
        return pull >= 0.9F ? 2 : pull >= 0.65F ? 1 : 0;
    }

    /**
     * Where the drawn string's middle (the nock) sits, in model pixels {x, y, z}, for this stack in this entity's hands,
     * or null while it is not being drawn. The pulling hand goes here, so it moves with the string at every stage.
     */
    @Nullable
    public static float[] nock(ItemStack stack, @Nullable LivingEntity entity) {
        int stage = stage(stack, entity);
        if (stage < 0) {
            return null;
        }
        float[] p = STRING[stage + 1][1];
        return new float[]{p[0], p[1], Z};
    }

    private static void renderString(PoseStack pose, MultiBufferSource buffers, float[][] pts) {
        PoseStack.Pose last = pose.last();
        Matrix4f mat = last.pose();
        // camera-facing: work out the ribbon's sideways direction in view space, then bring it back to model space
        Matrix4f toView = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(mat);
        Matrix3f lin = new Matrix3f();
        toView.get3x3(lin);
        float det = lin.determinant();
        if (!Float.isFinite(det) || Math.abs(det) < 1.0E-12F) {
            return;
        }
        Matrix3f inv = new Matrix3f(lin).invert();
        float unit = (float) Math.cbrt(Math.abs(det));
        boolean ortho = Math.abs(RenderSystem.getProjectionMatrix().m23()) < 1.0E-4F;
        float half = WIDTH / 32.0F * unit;

        int n = pts.length;
        Vector3f[] local = new Vector3f[n];
        Vector3f[] view = new Vector3f[n];
        float[] along = new float[n];
        float total = 0.0F;
        for (int i = 0; i < n; i++) {
            local[i] = new Vector3f(pts[i][0] / 16.0F, pts[i][1] / 16.0F, Z / 16.0F);
            view[i] = toView.transformPosition(local[i], new Vector3f());
            if (i > 0) {
                total += local[i].distance(local[i - 1]);
            }
            along[i] = total;
        }
        Vector3f[] segSide = new Vector3f[n - 1];
        for (int i = 0; i < n - 1; i++) {
            Vector3f d = new Vector3f(view[i + 1]).sub(view[i]);
            Vector3f eye = ortho ? new Vector3f(0.0F, 0.0F, 1.0F) : new Vector3f(view[i]).add(view[i + 1]).mul(0.5F);
            Vector3f s = d.cross(eye, new Vector3f());
            if (s.lengthSquared() < 1.0E-12F) {
                s.set(-d.y, d.x, 0.0F);
            }
            segSide[i] = s.lengthSquared() < 1.0E-12F ? new Vector3f(1.0F, 0.0F, 0.0F) : s.normalize();
        }
        Vector3f[] off = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            Vector3f s;
            float miter = 1.0F;
            if (i == 0) {
                s = new Vector3f(segSide[0]);
            } else if (i == n - 1) {
                s = new Vector3f(segSide[n - 2]);
            } else {
                s = new Vector3f(segSide[i - 1]).add(segSide[i]);
                s = s.lengthSquared() < 1.0E-8F ? new Vector3f(segSide[i]) : s.normalize();
                miter = 1.0F / Math.max(0.35F, s.dot(segSide[i]));
            }
            off[i] = inv.transform(s.mul(half * miter));
        }

        boolean custom = PrismaticShaders.shouldUseCustomBowStringShader();
        VertexConsumer vc = buffers.getBuffer(PrismaticShaders.getBowStringRenderType());
        float time = (Util.getMillis() % 3_600_000L) / 1000.0F;
        for (int i = 0; i < n - 1; i++) {
            float u0 = along[i] / total, u1 = along[i + 1] / total;
            Vector3f a = local[i], b = local[i + 1], oa = off[i], ob = off[i + 1];
            vertex(vc, last, mat, a.x - oa.x, a.y - oa.y, a.z - oa.z, u0, 0.0F, custom, time);
            vertex(vc, last, mat, a.x + oa.x, a.y + oa.y, a.z + oa.z, u0, 1.0F, custom, time);
            vertex(vc, last, mat, b.x + ob.x, b.y + ob.y, b.z + ob.z, u1, 1.0F, custom, time);
            vertex(vc, last, mat, b.x - ob.x, b.y - ob.y, b.z - ob.z, u1, 0.0F, custom, time);
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose last, Matrix4f mat, float x, float y, float z, float along,
                               float across, boolean custom, float time) {
        if (custom) {
            vc.addVertex(mat, x, y, z).setUv(along, across).setColor(255, 255, 255, 255);
        } else {
            // plain smooth line for shader packs: a soft profile texture across, tinted by the drifting spectrum
            int rgb = PrismaticFxHelper.rainbowRgb(along * 0.55F - time * 0.1F);
            vc.addVertex(mat, x, y, z).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255).setUv(across, 0.5F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0.0F, 0.0F, 1.0F);
        }
    }

    /** The baked bow, drawn through {@link SpectrumLongbowRenderer}; transforms and lighting stay the json model's. */
    public static final class Model extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides;

        public Model(BakedModel original) {
            super(original);
            this.overrides = new Overrides(this, original);
            restBody = original;
        }

        @Override
        public boolean isCustomRenderer() {
            return true;
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
            originalModel.applyTransform(context, pose, leftHand);
            return this;
        }
    }

    private static final class Overrides extends ItemOverrides {
        private final Model owner;
        private final BakedModel original;

        Overrides(Model owner, BakedModel original) {
            this.owner = owner;
            this.original = original;
        }

        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            BakedModel body = original.getOverrides().resolve(original, stack, level, entity, seed);
            lastStack = stack;
            lastBody = body == null ? original : body;
            lastStage = stage(stack, entity);
            return owner;
        }
    }
}
