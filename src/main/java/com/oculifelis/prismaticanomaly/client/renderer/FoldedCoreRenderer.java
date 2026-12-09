package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/**
 * The Folded Sphere: a lit heart inside two shells of astral plates. The shells turn in opposite directions round
 * the centre on tilted axes; the heart stays still and full-bright. The three parts are separate baked models
 * (models/item/folded_core_heart, _outer, _inner) built by tools/retexture/folded_core_c.py, whose sizes keep every
 * plate clear of the others at any turn. Periods and tilts match that script's preview.
 */
public class FoldedCoreRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ModelResourceLocation HEART = ModelResourceLocation.standalone(PrismaticAnomalyMod.id("item/folded_core_heart"));
    public static final ModelResourceLocation OUTER = ModelResourceLocation.standalone(PrismaticAnomalyMod.id("item/folded_core_outer"));
    public static final ModelResourceLocation INNER = ModelResourceLocation.standalone(PrismaticAnomalyMod.id("item/folded_core_inner"));

    private static final float OUTER_PERIOD = 9.0F, INNER_PERIOD = 7.0F;
    private static final float OUTER_TILT = 20.0F * Mth.DEG_TO_RAD, INNER_TILT = 24.0F * Mth.DEG_TO_RAD;

    public FoldedCoreRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        float t = (Util.getMillis() % 3_600_000L) / 1000F;
        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        part(stack, pose, vc, HEART, null, LightTexture.FULL_BRIGHT, overlay);
        // outer shell: axis tilted toward +x, turning one way
        part(stack, pose, vc, OUTER, new Quaternionf().rotateAxis(Mth.TWO_PI * t / OUTER_PERIOD,
                Mth.sin(OUTER_TILT), Mth.cos(OUTER_TILT), 0F), light, overlay);
        // inner shell: axis tilted toward +z, turning the other way
        part(stack, pose, vc, INNER, new Quaternionf().rotateAxis(-Mth.TWO_PI * t / INNER_PERIOD,
                0F, Mth.cos(INNER_TILT), Mth.sin(INNER_TILT)), light, overlay);
    }

    private static void part(ItemStack stack, PoseStack pose, VertexConsumer vc, ModelResourceLocation id, Quaternionf turn,
                             int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(id);
        ItemRenderer items = mc.getItemRenderer();
        pose.pushPose();
        if (turn != null) {
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(turn);
            pose.translate(-0.5F, -0.5F, -0.5F);
        }
        items.renderModelLists(model, stack, light, overlay, pose, vc);
        pose.popPose();
    }
}
