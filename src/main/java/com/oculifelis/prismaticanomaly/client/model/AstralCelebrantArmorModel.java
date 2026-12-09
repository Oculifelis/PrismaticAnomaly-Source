package com.oculifelis.prismaticanomaly.client.model;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.item.AstralCelebrantArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AstralCelebrantArmorModel extends GeoModel<AstralCelebrantArmorItem> {
    @Override
    public ResourceLocation getModelResource(AstralCelebrantArmorItem animatable) {
        return PrismaticAnomalyMod.id("geo/astral_celebrant_armor.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(AstralCelebrantArmorItem animatable) {
        return PrismaticAnomalyMod.id("textures/armor/astral_celebrant.png");
    }

    @Override
    public ResourceLocation getAnimationResource(AstralCelebrantArmorItem animatable) {
        return PrismaticAnomalyMod.id("animations/astral_celebrant_armor.animation.json");
    }
}
