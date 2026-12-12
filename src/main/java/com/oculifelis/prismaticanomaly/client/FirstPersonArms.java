package com.oculifelis.prismaticanomaly.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import com.oculifelis.prismaticanomaly.client.renderer.SpectrumLongbowRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * In first person the player's own arm holds every Prismatic weapon and held trinket, its palm on the weapon's grip.
 * The hand follows vanilla's held-item pose, swing and bow draw, and the grip point goes through the item model's own
 * first-person transform, so a model or display change keeps the hand on the handle.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, value = Dist.CLIENT)
public final class FirstPersonArms {
    /** The arm's yaw (inward), pitch (up) and roll at the grip, and its girth (slimmer than the player model's). */
    public static float yaw = 30.0F, pitch = 18.0F, roll = 0.0F, girth = 0.6F;

    /**
     * While another bow is drawn its arm runs from this fixed shoulder point (below and beside the camera, in hand space)
     * to the grip. x is for a right-handed bow and mirrors for the left.
     */
    private static final float[] SHOULDER_HOLD = {0.8F, -0.75F, 0.0F};
    /** How far the bow palm reaches past the grip, so the fist closes round the riser instead of touching it. */
    private static final float HOLD_REACH = 0.1F;
    /** How far the pulling palm reaches past the nock, so the fingers hook the string. */
    private static final float PULL_REACH = 0.02F;

    /*
     * Spectrum Longbow layout in hand space (camera at the origin looking down -z, x right, for a right-handed bow; x mirrors
     * for the left). The bow is placed by the point where the arrow crosses the riser.
     */
    /** Arrow crossing at the riser while drawn, and where the nock sits at full draw (just below and right of the eye). */
    private static final float[] DRAW_RISER = {0.0F, -0.08F, -1.05F};
    private static final float[] DRAW_NOCK = {0.16F, -0.24F, -0.60F};
    /** Bow cant while drawn: the top tip leans this many degrees toward the drawing side. */
    private static final float DRAW_CANT = 12.0F;
    /** At rest the bow hangs low in the far hand, pointing ahead and a little inward, its top leaning across. */
    private static final float[] REST_RISER = {-0.30F, -0.40F, -1.0F};
    private static final float[] REST_AIM = {0.25F, 0.10F, -1.0F};
    private static final float REST_CANT = 35.0F;
    /** The bow arm's shoulder (low on the far side) and the drawing arm's elbow (behind, out to the near side). */
    private static final float[] BOW_SHOULDER = {-0.34F, -0.45F, 0.05F};
    private static final float[] DRAW_ELBOW = {0.62F, -0.28F, 0.05F};
    /** Where the arrow crosses the riser, and the full-draw nock, in model pixels. */
    private static final float[] RISER_PX = {5.685F, 10.315F, 8.0F};
    private static final float[] FULL_NOCK_PX = {11.2408F, 4.7592F, 8.0F};

    /** Grip points in model pixels (the centre of each weapon's wrapped grip, or under a held orb). */
    private static Map<Item, float[]> grips;

    private static Map<Item, float[]> grips() {
        if (grips == null) {
            Map<Item, float[]> m = new IdentityHashMap<>();
            if (ModItems.REFRACTED_GREATSWORD.isBound()) m.put(ModItems.REFRACTED_GREATSWORD.get(), new float[]{8.0F, -7.5F, 8.0F});
            m.put(ModItems.PRISM_ROD.get(), new float[]{8.0F, -3.0F, 8.0F});
            m.put(ModItems.SCEPTER_OF_THE_REFRACTED_SKY.get(), new float[]{8.0F, -5.0F, 8.0F});
            if (ModItems.SPECTRUM_LONGBOW.isBound()) m.put(ModItems.SPECTRUM_LONGBOW.get(), new float[]{4.13F, 8.76F, 8.0F}); // below the arrow rest
            m.put(ModItems.FOLDED_CORE.get(), new float[]{8.0F, 0.5F, 8.0F});
            if (ModItems.TESSERACT_CATALYST.isBound()) m.put(ModItems.TESSERACT_CATALYST.get(), new float[]{8.0F, 0.5F, 8.0F});
            grips = m;
        }
        return grips;
    }

    @SubscribeEvent
    public static void renderHand(RenderHandEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }
        float[] grip = grips().get(stack.getItem());
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        if (grip == null || player == null || player.isInvisible()) {
            return;
        }
        InteractionHand hand = event.getHand();
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean right = arm == HumanoidArm.RIGHT;
        float i = right ? 1.0F : -1.0F;
        float equip = event.getEquipProgress();
        float partial = event.getPartialTick();
        boolean using = player.isUsingItem() && player.getUsedItemHand() == hand && player.getUseItemRemainingTicks() > 0;
        UseAnim anim = stack.getUseAnimation();
        if (using && anim != UseAnim.BOW && anim != UseAnim.NONE) {
            return; // other use poses (block, spear, drink) move the item in ways this arm does not follow
        }

        // where the grip lands in hand space: the model's first-person transform, then the item origin's -0.5 offset
        BakedModel model = mc.getItemRenderer().getModel(stack, player.level(), player, player.getId());
        PoseStack probe = new PoseStack();
        model.applyTransform(right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, probe, !right);
        probe.translate(grip[0] / 16.0F - 0.5F, grip[1] / 16.0F - 0.5F, grip[2] / 16.0F - 0.5F);
        Matrix4f g = probe.last().pose();
        float px = g.m30(), py = g.m31(), pz = g.m32();

        PoseStack pose = event.getPoseStack();
        PlayerRenderer renderer = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
        if (ModItems.SPECTRUM_LONGBOW.isBound() && stack.is(ModItems.SPECTRUM_LONGBOW.get())) {
            renderBothArms(event, renderer, player, stack, grip, right, i, equip, using);
            return;
        }
        if (using && anim == UseAnim.BOW) {
            renderDrawnBow(event, renderer, player, stack, model, grip, right, i, equip, partial);
            return;
        }
        pose.pushPose();
        float swing = event.getSwingProgress();
        float sq = Mth.sqrt(swing);
        pose.translate(i * -0.4F * Mth.sin(sq * Mth.PI), 0.2F * Mth.sin(sq * Mth.PI * 2.0F), -0.2F * Mth.sin(swing * Mth.PI));
        armTransform(pose, i, equip);
        float f = Mth.sin(swing * swing * Mth.PI);
        pose.mulPose(Axis.YP.rotationDegrees(i * (45.0F + f * -20.0F)));
        float f1 = Mth.sin(sq * Mth.PI);
        pose.mulPose(Axis.ZP.rotationDegrees(i * f1 * -20.0F));
        pose.mulPose(Axis.XP.rotationDegrees(f1 * -80.0F));
        pose.mulPose(Axis.YP.rotationDegrees(i * -45.0F));
        pose.translate(px, py, pz);
        pose.mulPose(Axis.YP.rotationDegrees(i * yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-90.0F + pitch));
        pose.mulPose(Axis.YP.rotationDegrees(i * roll));
        pose.scale(girth, 1.0F, girth);
        // put the palm (the bottom of the arm cube) at the grip
        pose.translate(i * 6.0F / 16.0F, -12.0F / 16.0F, 0.0F);
        renderArm(event, renderer, player, pose, right);
        pose.popPose();
    }

    /**
     * A drawn bow other than the longbow: the bow hand on the grip, its arm aimed from the shoulder point, following
     * vanilla's draw motion (the pull-back, the stretch and the shake).
     */
    private static void renderDrawnBow(RenderHandEvent event, PlayerRenderer renderer, AbstractClientPlayer player,
                                       ItemStack stack, BakedModel model, float[] grip, boolean right, float i,
                                       float equip, float partial) {
        PoseStack item = new PoseStack();
        bowTransform(item, player, stack, i, equip, partial);
        model.applyTransform(right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, item, !right);
        Matrix4f m = item.last().pose();
        Vector3f gripAt = m.transformPosition(grip[0] / 16.0F - 0.5F, grip[1] / 16.0F - 0.5F, grip[2] / 16.0F - 0.5F, new Vector3f());
        Vector3f holdShoulder = new Vector3f(i * SHOULDER_HOLD[0], SHOULDER_HOLD[1], SHOULDER_HOLD[2]);

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        aimArm(pose, gripAt, holdShoulder, i, HOLD_REACH);
        renderArm(event, renderer, player, pose, right);
        pose.popPose();

    }

    /**
     * The Spectrum Longbow placed by this class instead of vanilla's held pose. Drawn, the far arm holds the grip
     * nearly straight from the lower corner and the near hand sits on the nock, its forearm running back past the
     * cheek, so the hand moves straight back along the arrow as the string's draw stage changes. At rest the far hand
     * holds the bow low and the near hand is off screen.
     */
    private static void renderBothArms(RenderHandEvent event, PlayerRenderer renderer, AbstractClientPlayer player,
                                       ItemStack stack, float[] grip, boolean right, float i, float equip, boolean using) {
        event.setCanceled(true);
        Vector3f riser, aim;
        float cant;
        if (using) {
            riser = new Vector3f(i * DRAW_RISER[0], DRAW_RISER[1], DRAW_RISER[2]);
            aim = new Vector3f(i * (DRAW_RISER[0] - DRAW_NOCK[0]), DRAW_RISER[1] - DRAW_NOCK[1], DRAW_RISER[2] - DRAW_NOCK[2]);
            cant = DRAW_CANT;
        } else {
            riser = new Vector3f(i * REST_RISER[0], REST_RISER[1], REST_RISER[2]);
            aim = new Vector3f(i * REST_AIM[0], REST_AIM[1], REST_AIM[2]);
            cant = REST_CANT;
        }
        // scale so the full-draw nock lands on DRAW_NOCK
        float drawLen = new Vector3f(DRAW_RISER[0] - DRAW_NOCK[0], DRAW_RISER[1] - DRAW_NOCK[1], DRAW_RISER[2] - DRAW_NOCK[2]).length();
        float modelLen = new Vector3f(FULL_NOCK_PX[0] - RISER_PX[0], FULL_NOCK_PX[1] - RISER_PX[1], 0.0F).length() / 16.0F;
        Matrix4f bow = bowMatrix(riser, aim, i * cant, drawLen / modelLen);

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0.0F, equip * -0.6F, 0.0F);

        pose.pushPose();
        pose.mulPose(bow);
        IClientItemExtensions.of(stack).getCustomRenderer().renderByItem(stack,
                right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                pose, event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        pose.popPose();

        Vector3f gripAt = bow.transformPosition(grip[0] / 16.0F, grip[1] / 16.0F, grip[2] / 16.0F, new Vector3f());
        pose.pushPose();
        aimArm(pose, gripAt, new Vector3f(i * BOW_SHOULDER[0], BOW_SHOULDER[1], BOW_SHOULDER[2]), -i, HOLD_REACH);
        renderArm(event, renderer, player, pose, !right);
        pose.popPose();

        float[] nock = SpectrumLongbowRenderer.nock(stack, player);
        if (nock != null) {
            Vector3f nockAt = bow.transformPosition(nock[0] / 16.0F, nock[1] / 16.0F, nock[2] / 16.0F, new Vector3f());
            pose.pushPose();
            aimArm(pose, nockAt, new Vector3f(i * DRAW_ELBOW[0], DRAW_ELBOW[1], DRAW_ELBOW[2]), i, PULL_REACH);
            renderArm(event, renderer, player, pose, right);
            pose.popPose();
        }
        pose.popPose();
    }

    /**
     * Model space (item units, 0 to 1) to hand space for a bow whose arrow crosses the riser at {@code riser} and points
     * along {@code aim}, its limbs upright but leaning {@code cant} degrees toward +x.
     */
    private static Matrix4f bowMatrix(Vector3f riser, Vector3f aim, float cant, float scale) {
        Vector3f a = new Vector3f(aim).normalize();
        float c = cant * Mth.DEG_TO_RAD;
        Vector3f up = new Vector3f(Mth.sin(c), Mth.cos(c), 0.0F);
        Vector3f l = new Vector3f(up).sub(new Vector3f(a).mul(up.dot(a))).normalize();
        Vector3f n = new Vector3f(l).cross(a);
        float h = Mth.SQRT_OF_TWO / 2.0F;
        // model axes (arrow from nock to riser, upper limb, model +z) to their hand-space directions
        Matrix3f model = new Matrix3f(new Vector3f(-h, h, 0.0F), new Vector3f(h, h, 0.0F), new Vector3f(0.0F, 0.0F, 1.0F));
        Matrix3f view = new Matrix3f(a, l, n);
        Matrix3f rot = view.mul(model.transpose(new Matrix3f()), new Matrix3f());
        return new Matrix4f().translation(riser).mul(new Matrix4f().set(rot)).scale(scale)
                .translate(-RISER_PX[0] / 16.0F, -RISER_PX[1] / 16.0F, -RISER_PX[2] / 16.0F);
    }

    /**
     * Puts an arm's hand on {@code target}, its length running back to {@code shoulder}, the palm {@code reach} past the
     * target. {@code i} is 1 for a right arm.
     */
    private static void aimArm(PoseStack pose, Vector3f target, Vector3f shoulder, float i, float reach) {
        Vector3f dir = new Vector3f(shoulder).sub(target).normalize();
        pose.translate(target.x - dir.x * reach, target.y - dir.y * reach, target.z - dir.z * reach);
        pose.mulPose(new Quaternionf().rotationTo(0.0F, -1.0F, 0.0F, dir.x, dir.y, dir.z));
        pose.scale(girth, 1.0F, girth);
        // the palm (the bottom of the arm cube) to the origin
        pose.translate(i * 6.0F / 16.0F, -12.0F / 16.0F, 0.0F);
    }

    private static void renderArm(RenderHandEvent event, PlayerRenderer renderer, AbstractClientPlayer player, PoseStack pose, boolean right) {
        if (right) {
            renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        } else {
            renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        }
    }

    /** Vanilla's ItemInHandRenderer.applyItemArmTransform. */
    private static void armTransform(PoseStack pose, float i, float equip) {
        pose.translate(i * 0.56F, -0.52F + equip * -0.6F, -0.72F);
    }

    /** Vanilla's first-person bow draw pose. */
    private static void bowTransform(PoseStack pose, AbstractClientPlayer player, ItemStack stack, float i, float equip, float partial) {
        armTransform(pose, i, equip);
        pose.translate(i * -0.2785682F, 0.18344387F, 0.15731531F);
        pose.mulPose(Axis.XP.rotationDegrees(-13.935F));
        pose.mulPose(Axis.YP.rotationDegrees(i * 35.3F));
        pose.mulPose(Axis.ZP.rotationDegrees(i * -9.785F));
        float t = (float) stack.getUseDuration(player) - ((float) player.getUseItemRemainingTicks() - partial + 1.0F);
        float d = t / 20.0F;
        d = Math.min(1.0F, (d * d + d * 2.0F) / 3.0F);
        if (d > 0.1F) {
            float shake = Mth.sin((t - 0.1F) * 1.3F) * (d - 0.1F);
            pose.translate(0.0F, shake * 0.004F, 0.0F);
        }
        pose.translate(0.0F, 0.0F, d * 0.04F);
        pose.scale(1.0F, 1.0F, 1.0F + d * 0.2F);
        pose.mulPose(Axis.YP.rotationDegrees(i * -45.0F));
    }

    private FirstPersonArms() {}
}
