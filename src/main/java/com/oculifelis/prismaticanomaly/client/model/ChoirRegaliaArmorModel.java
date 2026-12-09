package com.oculifelis.prismaticanomaly.client.model;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.item.ChoirRegaliaArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ChoirRegaliaArmorModel extends GeoModel<ChoirRegaliaArmorItem> {
    @Override
    public ResourceLocation getModelResource(ChoirRegaliaArmorItem animatable) {
        return PrismaticAnomalyMod.id("geo/choir_regalia_armor.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(ChoirRegaliaArmorItem animatable) {
        return PrismaticAnomalyMod.id("textures/armor/choir_regalia.png");
    }

    @Override
    public ResourceLocation getAnimationResource(ChoirRegaliaArmorItem animatable) {
        return PrismaticAnomalyMod.id("animations/choir_regalia_armor.animation.json");
    }
}
