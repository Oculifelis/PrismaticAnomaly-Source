package com.oculifelis.prismaticanomaly.client.model;

import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import com.oculifelis.prismaticanomaly.item.PrismweaverArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class PrismweaverArmorModel extends GeoModel<PrismweaverArmorItem> {
    @Override
    public ResourceLocation getModelResource(PrismweaverArmorItem animatable) {
        return PrismaticAnomalyMod.id("geo/prismweaver_armor.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(PrismweaverArmorItem animatable) {
        return PrismaticAnomalyMod.id("textures/armor/prismweaver.png");
    }

    @Override
    public ResourceLocation getAnimationResource(PrismweaverArmorItem animatable) {
        return PrismaticAnomalyMod.id("animations/prismweaver_armor.animation.json");
    }
}
