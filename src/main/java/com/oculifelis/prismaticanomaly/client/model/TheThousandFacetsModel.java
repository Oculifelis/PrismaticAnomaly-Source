package com.oculifelis.prismaticanomaly.client.model;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.client.renderer.PrismaticFxHelper;
import com.oculifelis.prismaticanomaly.entity.boss.PrismaticBossEntity;
import com.oculifelis.prismaticanomaly.entity.boss.TheThousandFacetsEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

/**
 * The Thousand Facets: the heart gem and the phase 3 giant. The swarm, fists, wave and rain shards are placed by the
 * renderer, not by this model. The heart sits at swarm height (1.5 blocks) in the model and is lifted into the giant's
 * chest in phase 3; the giant only shows in phase 3, growing in while it forms. The bones {@code giant} and
 * {@code heart_lift} are set here every frame and are never keyed in the animation file.
 */
public class TheThousandFacetsModel extends GeoModel<TheThousandFacetsEntity> {
    /** Model pixels from the swarm heart (1.5 blocks) up to the giant's heart (5 blocks). */
    public static final float HEART_LIFT_PX = 56.0F;

    @Override
    public ResourceLocation getModelResource(TheThousandFacetsEntity animatable) {
        return PrismaticAnomalyMod.id("geo/the_thousand_facets.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(TheThousandFacetsEntity animatable) {
        return PrismaticAnomalyMod.id("textures/entity/the_thousand_facets.png");
    }

    @Override
    public ResourceLocation getAnimationResource(TheThousandFacetsEntity animatable) {
        return PrismaticAnomalyMod.id("animations/the_thousand_facets.animation.json");
    }

    @Override
    public void setCustomAnimations(TheThousandFacetsEntity entity, long instanceId, AnimationState<TheThousandFacetsEntity> state) {
        super.setCustomAnimations(entity, instanceId, state);
        float pt = state.getPartialTick();
        boolean giant = entity.getPhase() >= 3;
        float form = giant ? PrismaticFxHelper.easeOutCubic(entity.reformProgress(pt)) : 0.0F;
        if (entity.isDeadOrDying()) {
            // the giant falls apart into glass rain at once; the renderer draws the falling pieces
            form = giant ? 1.0F - PrismaticFxHelper.clamp01((entity.deathTime + pt) / 4.0F) : 0.0F;
        }
        float shown = form;
        getBone("giant").ifPresent(bone -> {
            bone.setHidden(shown <= 0.02F);
            float s = Math.max(0.02F, shown);
            bone.setScaleX(s);
            bone.setScaleY(s);
            bone.setScaleZ(s);
        });
        float lift = giant ? (entity.isDeadOrDying() ? 1.0F : form) : 0.0F;
        boolean gone = entity.isDeadOrDying() && entity.deathTime > PrismaticBossEntity.whitePointTick();
        // heart_lift is never keyed by an animation, so the code owns its height; the gem inside it is animated
        getBone("heart_lift").ifPresent(bone -> {
            bone.setPosY(HEART_LIFT_PX * lift);
            bone.setHidden(gone);
        });
    }
}
