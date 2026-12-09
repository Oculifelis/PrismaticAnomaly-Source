package com.oculifelis.prismaticanomaly.client.model;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.entity.mob.WardenBeastEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

/** One model class for the three warden beasts; files are named after the beast's id. The head turns to look. */
public class WardenBeastModel<T extends WardenBeastEntity> extends GeoModel<T> {
    @Override
    public ResourceLocation getModelResource(T beast) {
        return PrismaticAnomalyMod.id("geo/" + beast.beastId() + ".geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(T beast) {
        return PrismaticAnomalyMod.id("textures/entity/" + beast.beastId() + ".png");
    }

    @Override
    public ResourceLocation getAnimationResource(T beast) {
        return PrismaticAnomalyMod.id("animations/" + beast.beastId() + ".animation.json");
    }

    @Override
    public void setCustomAnimations(T beast, long instanceId, AnimationState<T> state) {
        super.setCustomAnimations(beast, instanceId, state);
        EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (data == null || beast.isActing()) return;
        float yaw = Mth.clamp(data.netHeadYaw(), -40.0F, 40.0F) * Mth.DEG_TO_RAD;
        float pitch = Mth.clamp(data.headPitch(), -25.0F, 25.0F) * Mth.DEG_TO_RAD;
        // A bone's own yaw turns about its parent's axis. The heads rest pitched on pitched necks, so the yaw goes on
        // whichever of neck or head has the most level parent; on a tilted parent it would roll the head sideways.
        GeoBone head = getBone("head").orElse(null);
        if (head == null) return;
        GeoBone turn = head;
        GeoBone neck = getBone("neck1").orElse(null);
        if (neck != null && Math.abs(parentTilt(neck)) < Math.abs(parentTilt(head))) turn = neck;
        turn.setRotY(turn.getRotY() + yaw);
        head.setRotX(head.getRotX() + pitch);
    }

    private static float parentTilt(GeoBone bone) {
        float tilt = 0.0F;
        for (GeoBone p = bone.getParent(); p != null; p = p.getParent()) tilt += p.getInitialSnapshot().getRotX();
        return tilt;
    }
}
