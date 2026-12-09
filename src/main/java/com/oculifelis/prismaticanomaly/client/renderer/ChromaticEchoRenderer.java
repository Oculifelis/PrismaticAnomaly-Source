package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.oculifelis.prismaticanomaly.entity.spell.ChromaticEchoEntity;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Draws a Chromatic Echo as a see-through copy of its owner: the owner's skin, armour and
 * held items, posed like the owner, with a rainbow hue that slides up the body over time.
 */
public class ChromaticEchoRenderer extends EntityRenderer<ChromaticEchoEntity> {
    private static final float ALPHA = 0.55F;
    private static final Pattern TEXTURE = Pattern.compile("texture_state\\[Optional\\[([^\\]]+)\\]");
    private static final Map<RenderType, RenderType> REMAP = new HashMap<>();

    private final Body wide;
    private final Body slim;

    public ChromaticEchoRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.wide = new Body(context, false);
        this.slim = new Body(context, true);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(ChromaticEchoEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Player owner = entity.getOwner();
        if (owner == null || owner.isRemoved()) {
            return;
        }
        boolean slimSkin = owner instanceof AbstractClientPlayer acp && acp.getSkin().model() == PlayerSkin.Model.SLIM;
        Body body = slimSkin ? slim : wide;

        // Sit exactly beside where the owner is drawn this frame, not where the echo last synced.
        float bodyYaw = Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot);
        Vec3 target = ChromaticEchoEntity.anchor(
                Mth.lerp(partialTick, owner.xo, owner.getX()),
                Mth.lerp(partialTick, owner.yo, owner.getY()),
                Mth.lerp(partialTick, owner.zo, owner.getZ()),
                entity.getSide(), bodyYaw);
        double cx = Mth.lerp(partialTick, entity.xo, entity.getX());
        double cy = Mth.lerp(partialTick, entity.yo, entity.getY());
        double cz = Mth.lerp(partialTick, entity.zo, entity.getZ());

        poseStack.pushPose();
        poseStack.translate(target.x - cx, target.y - cy + (owner.isCrouching() ? -0.125D : 0.0D), target.z - cz);
        Matrix4f pose = poseStack.last().pose();
        float originY = pose.m31();
        float time = (entity.tickCount + partialTick) * 0.025F;
        body.prepare(owner);
        body.render(entity, entityYaw, partialTick, poseStack, new TintedSource(buffer, originY, time), packedLight);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(ChromaticEchoEntity entity) {
        return skinOf(entity.getOwner());
    }

    private static ResourceLocation skinOf(Player owner) {
        if (owner instanceof AbstractClientPlayer acp) {
            return acp.getSkin().texture();
        }
        return DefaultPlayerSkin.getDefaultTexture();
    }

    private static HumanoidModel.ArmPose armPose(Player owner, InteractionHand hand) {
        ItemStack stack = owner.getItemInHand(hand);
        if (stack.isEmpty()) {
            return HumanoidModel.ArmPose.EMPTY;
        }
        if (owner.getUsedItemHand() == hand && owner.getUseItemRemainingTicks() > 0) {
            UseAnim anim = stack.getUseAnimation();
            switch (anim) {
                case BLOCK: return HumanoidModel.ArmPose.BLOCK;
                case BOW: return HumanoidModel.ArmPose.BOW_AND_ARROW;
                case SPEAR: return HumanoidModel.ArmPose.THROW_SPEAR;
                case CROSSBOW: return HumanoidModel.ArmPose.CROSSBOW_CHARGE;
                case SPYGLASS: return HumanoidModel.ArmPose.SPYGLASS;
                case TOOT_HORN: return HumanoidModel.ArmPose.TOOT_HORN;
                case BRUSH: return HumanoidModel.ArmPose.BRUSH;
                default: break;
            }
        } else if (!owner.swinging && stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack)) {
            return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
        return HumanoidModel.ArmPose.ITEM;
    }

    /** The player-shaped body, one per skin shape. */
    private static final class Body extends LivingEntityRenderer<ChromaticEchoEntity, PlayerModel<ChromaticEchoEntity>> {
        Body(EntityRendererProvider.Context context, boolean slim) {
            super(context, new PlayerModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim), 0.0F);
            this.addLayer(new HumanoidArmorLayer<>(this,
                    new HumanoidArmorModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidArmorModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR)),
                    context.getModelManager()));
            this.addLayer(new OwnerItemLayer(this, context.getItemInHandRenderer()));
        }

        void prepare(Player owner) {
            PlayerModel<ChromaticEchoEntity> m = this.getModel();
            m.setAllVisible(true);
            m.hat.visible = owner.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.HAT);
            m.jacket.visible = owner.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.JACKET);
            m.leftPants.visible = owner.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.LEFT_PANTS_LEG);
            m.rightPants.visible = owner.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.RIGHT_PANTS_LEG);
            m.leftSleeve.visible = owner.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.LEFT_SLEEVE);
            m.rightSleeve.visible = owner.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.RIGHT_SLEEVE);
            m.crouching = owner.isCrouching();
            HumanoidModel.ArmPose main = armPose(owner, InteractionHand.MAIN_HAND);
            HumanoidModel.ArmPose off = armPose(owner, InteractionHand.OFF_HAND);
            if (main.isTwoHanded()) {
                off = owner.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
            }
            if (owner.getMainArm() == HumanoidArm.RIGHT) {
                m.rightArmPose = main;
                m.leftArmPose = off;
            } else {
                m.rightArmPose = off;
                m.leftArmPose = main;
            }
        }

        @Override
        public ResourceLocation getTextureLocation(ChromaticEchoEntity entity) {
            return skinOf(entity.getOwner());
        }

        @Override
        protected void scale(ChromaticEchoEntity entity, PoseStack poseStack, float partialTick) {
            poseStack.scale(0.9375F, 0.9375F, 0.9375F);
        }

        @Override
        protected RenderType getRenderType(ChromaticEchoEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
            return RenderType.entityTranslucent(getTextureLocation(entity));
        }

        @Override
        protected boolean shouldShowName(ChromaticEchoEntity entity) {
            return false;
        }
    }

    /** Held items drawn as if the owner held them, so bow pull and crossbow load show too. */
    private static final class OwnerItemLayer extends ItemInHandLayer<ChromaticEchoEntity, PlayerModel<ChromaticEchoEntity>> {
        private final ItemInHandRenderer items;

        OwnerItemLayer(RenderLayerParent<ChromaticEchoEntity, PlayerModel<ChromaticEchoEntity>> parent, ItemInHandRenderer items) {
            super(parent, items);
            this.items = items;
        }

        @Override
        protected void renderArmWithItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context, HumanoidArm arm,
                                         PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            if (stack.isEmpty()) {
                return;
            }
            LivingEntity holder = entity instanceof ChromaticEchoEntity echo && echo.getOwner() != null ? echo.getOwner() : entity;
            poseStack.pushPose();
            this.getParentModel().translateToHand(arm, poseStack);
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            boolean left = arm == HumanoidArm.LEFT;
            poseStack.translate((left ? -1 : 1) / 16.0F, 0.125F, -0.625F);
            this.items.renderItem(holder, stack, context, left, poseStack, buffer, packedLight);
            poseStack.popPose();
        }
    }

    /** Swaps every textured layer to a see-through one and tints it with the sliding rainbow. */
    private record TintedSource(MultiBufferSource inner, float originY, float time) implements MultiBufferSource {
        @Override
        public VertexConsumer getBuffer(RenderType type) {
            RenderType see = REMAP.computeIfAbsent(type, ChromaticEchoRenderer::translucentOf);
            if (see == null || see == type && !type.toString().startsWith("RenderType[entity_translucent")) {
                return inner.getBuffer(type);
            }
            return new Tint(inner.getBuffer(see), originY, time);
        }
    }

    private static RenderType translucentOf(RenderType type) {
        String text = type.toString();
        if (text.contains("glint")) {
            return type;
        }
        Matcher matcher = TEXTURE.matcher(text);
        if (!matcher.find()) {
            return type;
        }
        ResourceLocation texture = ResourceLocation.tryParse(matcher.group(1));
        return texture == null ? type : RenderType.entityTranslucent(texture);
    }

    private static final class Tint implements VertexConsumer {
        private final VertexConsumer out;
        private final float originY;
        private final float time;
        private float lastY;

        Tint(VertexConsumer out, float originY, float time) {
            this.out = out;
            this.originY = originY;
            this.time = time;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.lastY = y;
            out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            float hue = time + (lastY - originY) * 0.45F;
            hue -= Mth.floor(hue);
            int rgb = Mth.hsvToRgb(hue, 0.6F, 1.0F);
            float tr = ((rgb >> 16) & 0xFF) / 255.0F;
            float tg = ((rgb >> 8) & 0xFF) / 255.0F;
            float tb = (rgb & 0xFF) / 255.0F;
            // Keep most of the real colours so the copy still reads as the caster.
            int nr = (int) (r * (0.45F + 0.55F * tr));
            int ng = (int) (g * (0.45F + 0.55F * tg));
            int nb = (int) (b * (0.45F + 0.55F * tb));
            out.setColor(nr, ng, nb, (int) (a * ALPHA));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
        }
    }
}
