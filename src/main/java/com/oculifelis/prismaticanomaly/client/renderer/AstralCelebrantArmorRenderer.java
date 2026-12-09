package com.oculifelis.prismaticanomaly.client.renderer;

import com.oculifelis.prismaticanomaly.client.model.AstralCelebrantArmorModel;
import com.oculifelis.prismaticanomaly.item.AstralCelebrantArmorItem;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class AstralCelebrantArmorRenderer extends GeoArmorRenderer<AstralCelebrantArmorItem> {
    public AstralCelebrantArmorRenderer() {
        super(new AstralCelebrantArmorModel());
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
