package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.effect.HardlightSkinEffect;
import com.oculifelis.prismaticanomaly.registry.ModEffects;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Hardlight Skin: the wearer's own model drawn again a size up in scrolling spectrum hardlight while the effect is on.
 * Added to every player skin and every humanoid renderer, so the skin follows the pose, swimming and sleeping included.
 * When the pool breaks or the effect ends the film swells and fades out over a few ticks.
 */
@EventBusSubscriber(modid = PrismaticAnomalyMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class HardlightSkinLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation SWIRL = PrismaticAnomalyMod.id("textures/fx/holo_swirl.png");
    private static final float END_TICKS = 8.0F;
    /** Last frame time each wearer was seen with the skin on, for the fade-out when it ends. */
    private static final Map<LivingEntity, Float> LAST_ON = new WeakHashMap<>();

    public HardlightSkinLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) return;
        MobEffectInstance skin = entity.getEffect(ModEffects.HARDLIGHT_SKIN);
        // a broken skin draws nothing until its pool grows back
        if (skin != null && HardlightSkinEffect.BROKEN_CLIENT.contains(entity.getId())) skin = null;
        boolean ward = skin == null && entity.hasEffect(ModEffects.LAST_HUE);
        if (ward) skin = entity.getEffect(ModEffects.LAST_HUE);
        float alpha, swell = 0.0F;
        if (skin != null) {
            LAST_ON.put(entity, ageInTicks);
            float pulse = 0.75F + 0.25F * Mth.sin(ageInTicks * 0.15F);
            alpha = pulse * (ward ? 0.24F : 200.0F / 255.0F);
            // the last three seconds flicker so the wearer sees it is about to go
            if (!skin.isInfiniteDuration() && skin.getDuration() < 60 && (int) (ageInTicks * 0.5F) % 3 == 0) alpha *= 0.35F;
        } else {
            Float last = LAST_ON.get(entity);
            if (last == null) return;
            float t = (ageInTicks - last) / END_TICKS;
            if (t >= 1.0F || t < 0.0F) {
                LAST_ON.remove(entity);
                return;
            }
            swell = 0.18F * t;
            alpha = 1.0F - t * t;
        }

        ps.pushPose();
        ps.translate(0.0F, 0.75F, 0.0F);
        ps.scale(1.09F + swell, 1.05F + swell, 1.12F + swell);
        ps.translate(0.0F, -0.75F, 0.0F);
        float u = ageInTicks * 0.012F, v = ageInTicks * 0.007F;
        RenderType swirl = RenderType.energySwirl(SWIRL, u % 1.0F, v % 1.0F);
        int a = Mth.clamp((int) (alpha * 255.0F), 0, 255);
        getParentModel().renderToBuffer(ps, buf.getBuffer(swirl), light, OverlayTexture.NO_OVERLAY, (a << 24) | 0xC8C8C8);
        ps.popPose();
    }

    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model model : event.getSkins()) {
            EntityRenderer<? extends Player> renderer = event.getSkin(model);
            if (renderer instanceof LivingEntityRenderer<?, ?> living) addTo(living);
        }
        for (EntityType<?> type : event.getEntityTypes()) {
            EntityRenderer<?> renderer = getRenderer(event, type);
            if (renderer instanceof LivingEntityRenderer<?, ?> living && living.getModel() instanceof HumanoidModel<?>) addTo(living);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static EntityRenderer<?> getRenderer(EntityRenderersEvent.AddLayers event, EntityType type) {
        return (EntityRenderer<?>) event.getRenderer(type);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addTo(LivingEntityRenderer renderer) {
        renderer.addLayer(new HardlightSkinLayer(renderer));
    }
}
